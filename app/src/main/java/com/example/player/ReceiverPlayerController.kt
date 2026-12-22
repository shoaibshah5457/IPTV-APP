package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.SurfaceHolder
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.data.local.DecoderPriority
import com.example.data.local.PlayerEngineType
import com.example.data.local.ReceiverSettings
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.Locale

data class TrackOption(
    val id: String,
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean
)

data class PlayerTelemetry(
    val activeEngine: PlayerEngineType = PlayerEngineType.MEDIA3_HARDWARE,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasActiveMedia: Boolean = false,
    val awaitingExternalLaunch: Boolean = false,
    val errorMessage: String? = null,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val frameRate: Float = 0f,
    val audioChannels: Int = 0,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isLiveStream: Boolean = true,
    val isMuted: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList()
) {
    val qualityBadge: String
        get() = when {
            videoHeight >= 2160 -> "4K UHD"
            videoHeight >= 1440 -> "1440p"
            videoHeight >= 1080 -> "1080p HD"
            videoHeight >= 720 -> "720p HD"
            videoHeight > 0 -> "${videoHeight}p SD"
            else -> ""
        }

    val engineShortTag: String
        get() = when (activeEngine) {
            PlayerEngineType.MEDIA3_HARDWARE -> "EXO HW"
            PlayerEngineType.MEDIA3_COMPATIBILITY -> "EXO COMPAT"
            PlayerEngineType.NATIVE_MEDIA_PLAYER -> "NATIVE"
            PlayerEngineType.EXTERNAL_PLAYER -> "EXTERNAL"
        }

    val signalSummary: String
        get() {
            val parts = mutableListOf<String>()
            if (qualityBadge.isNotEmpty()) parts.add(qualityBadge)
            if (frameRate > 1f) parts.add("${frameRate.toInt()}fps")
            if (audioChannels >= 6) parts.add("5.1")
            else if (audioChannels == 2) parts.add("Stereo")
            parts.add(engineShortTag)
            return parts.joinToString(" • ")
        }
}

@OptIn(UnstableApi::class)
class ReceiverPlayerController(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val scope: CoroutineScope,
    private val onProgressPersist: (positionMs: Long, durationMs: Long) -> Unit
) {
    private val appContext = context.applicationContext
    private var currentUserAgent: String = "SatBoxTV/1.0"
    private var activeEngine: PlayerEngineType = PlayerEngineType.MEDIA3_HARDWARE
    private var currentTuning = ExoTuningConfig()
    private var isMuted: Boolean = false

    private data class ExoTuningConfig(
        val minBufferMs: Int = 10_000,
        val maxBufferMs: Int = 45_000,
        val playbackStartMs: Int = 1_500,
        val rebufferMs: Int = 3_000,
        val prioritizeTimeOverSize: Boolean = true,
        val decoderPriority: DecoderPriority = DecoderPriority.HARDWARE_FALLBACK,
        val audioOffloadEnabled: Boolean = false,
        val networkTimeoutSeconds: Int = 15,
        val userAgent: String = "SatBoxTV/1.0"
    )

    private val _exoPlayerFlow = MutableStateFlow(buildExoPlayer(compatibilityMode = false, config = currentTuning))
    val exoPlayerFlow: StateFlow<ExoPlayer> = _exoPlayerFlow.asStateFlow()

    val exoPlayer: ExoPlayer get() = _exoPlayerFlow.value

    private var nativeMediaPlayer: MediaPlayer? = null
    private var nativeSurfaceHolder: SurfaceHolder? = null
    private var nativePrepared: Boolean = false
    private var pendingNativeStartPosMs: Long = 0L

    private val _telemetry = MutableStateFlow(PlayerTelemetry())
    val telemetry: StateFlow<PlayerTelemetry> = _telemetry.asStateFlow()

    private var currentStreamUrl: String = ""
    private var currentStreamTitle: String = ""
    private var currentIsMovie: Boolean = false
    private var autoReconnectEnabled: Boolean = true
    private var maxReconnectRetries: Int = 3
    private var reconnectAttempts: Int = 0
    private var reconnectJob: Job? = null
    private var tickerJob: Job? = null

    private val exoListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (!isExoEngine()) return
            val player = exoPlayer
            val isBuffering = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_READY) {
                reconnectAttempts = 0
                reconnectJob?.cancel()
            }
            _telemetry.update {
                it.copy(
                    isBuffering = isBuffering,
                    isPlaying = player.isPlaying,
                    durationMs = player.duration.coerceAtLeast(0L),
                    isLiveStream = !currentIsMovie && (player.isCurrentMediaItemLive || player.duration <= 0L),
                    errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage
                )
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isExoEngine()) return
            _telemetry.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (!isExoEngine()) return
            val format = exoPlayer.videoFormat
            _telemetry.update {
                it.copy(
                    videoWidth = videoSize.width,
                    videoHeight = videoSize.height,
                    frameRate = format?.frameRate?.takeIf { fps -> fps > 0f } ?: it.frameRate
                )
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            if (!isExoEngine()) return
            val audioOptions = mutableListOf<TrackOption>()
            val subtitleOptions = mutableListOf<TrackOption>()
            var activeAudioChannels = 0

            tracks.groups.forEachIndexed { groupIndex, group ->
                when (group.type) {
                    C.TRACK_TYPE_AUDIO -> {
                        for (trackIndex in 0 until group.length) {
                            if (!group.isTrackSupported(trackIndex)) continue
                            val fmt = group.getTrackFormat(trackIndex)
                            val isSelected = group.isTrackSelected(trackIndex)
                            if (isSelected && fmt.channelCount > 0) {
                                activeAudioChannels = fmt.channelCount
                            }
                            val lang = fmt.language?.let { code ->
                                Locale.forLanguageTag(code).displayLanguage.ifBlank { code }
                            }.orEmpty()
                            val baseLabel = fmt.label?.takeIf { it.isNotBlank() }
                                ?: lang.ifBlank { "Audio ${audioOptions.size + 1}" }
                            val chLabel = when {
                                fmt.channelCount >= 6 -> " (5.1)"
                                fmt.channelCount == 2 -> " (Stereo)"
                                else -> ""
                            }
                            audioOptions.add(
                                TrackOption(
                                    id = "a_${groupIndex}_$trackIndex",
                                    label = "$baseLabel$chLabel",
                                    groupIndex = groupIndex,
                                    trackIndex = trackIndex,
                                    isSelected = isSelected
                                )
                            )
                        }
                    }

                    C.TRACK_TYPE_TEXT -> {
                        for (trackIndex in 0 until group.length) {
                            if (!group.isTrackSupported(trackIndex)) continue
                            val fmt = group.getTrackFormat(trackIndex)
                            val lang = fmt.language?.let { code ->
                                Locale.forLanguageTag(code).displayLanguage.ifBlank { code }
                            }.orEmpty()
                            val label = fmt.label?.takeIf { it.isNotBlank() }
                                ?: lang.ifBlank { "Subtitle ${subtitleOptions.size + 1}" }
                            subtitleOptions.add(
                                TrackOption(
                                    id = "s_${groupIndex}_$trackIndex",
                                    label = label,
                                    groupIndex = groupIndex,
                                    trackIndex = trackIndex,
                                    isSelected = group.isTrackSelected(trackIndex)
                                )
                            )
                        }
                    }
                }
            }

            _telemetry.update {
                it.copy(
                    audioChannels = activeAudioChannels,
                    audioTracks = audioOptions,
                    subtitleTracks = subtitleOptions
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (!isExoEngine()) return
            val friendly = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                    "No signal — stream server unreachable."
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                    "Stream unavailable (server rejected request)."
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
                    "Unsupported stream format — try switching Player Engine."
                else -> "Signal interrupted — try Reconnect or another Player Engine."
            }
            _telemetry.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = friendly
                )
            }
            if (!currentIsMovie && autoReconnectEnabled && reconnectAttempts < maxReconnectRetries && currentStreamUrl.isNotBlank()) {
                scheduleAutoReconnect()
            }
        }
    }

    init {
        exoPlayer.addListener(exoListener)
        startProgressTicker()
    }

    private fun buildExoPlayer(compatibilityMode: Boolean, config: ExoTuningConfig): ExoPlayer {
        val tunedClient = httpClient.newBuilder()
            .connectTimeout(config.networkTimeoutSeconds.toLong(), TimeUnit.SECONDS)
            .readTimeout((config.networkTimeoutSeconds * 2L).coerceAtMost(60L), TimeUnit.SECONDS)
            .build()
        val dataSourceFactory = OkHttpDataSource.Factory(tunedClient)
            .setUserAgent(config.userAgent)

        val extensionMode = when {
            compatibilityMode || config.decoderPriority == DecoderPriority.SOFTWARE_PREFER ->
                DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
            config.decoderPriority == DecoderPriority.HARDWARE_ONLY ->
                DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
            else -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
        }

        val renderersFactory = DefaultRenderersFactory(appContext).apply {
            setEnableDecoderFallback(config.decoderPriority != DecoderPriority.HARDWARE_ONLY)
            setExtensionRendererMode(extensionMode)
        }

        val minBuf = if (compatibilityMode) config.minBufferMs.coerceAtLeast(18_000) else config.minBufferMs
        val maxBuf = if (compatibilityMode) config.maxBufferMs.coerceAtLeast(65_000) else config.maxBufferMs
        val startBuf = if (compatibilityMode) config.playbackStartMs.coerceAtLeast(3_000) else config.playbackStartMs
        val rebuf = if (compatibilityMode) config.rebufferMs.coerceAtLeast(5_000) else config.rebufferMs

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                minBuf.coerceIn(2_000, 60_000),
                maxBuf.coerceIn((minBuf + 2_000).coerceAtLeast(8_000), 120_000),
                startBuf.coerceIn(500, minBuf.coerceAtMost(10_000)),
                rebuf.coerceIn(1_000, minBuf.coerceAtMost(15_000))
            )
            .setPrioritizeTimeOverSizeThresholds(config.prioritizeTimeOverSize)
            .build()

        return ExoPlayer.Builder(appContext, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .build()
            .apply {
                volume = if (isMuted) 0f else 1f
                if (config.audioOffloadEnabled) {
                    val offloadPrefs = TrackSelectionParameters.AudioOffloadPreferences.Builder()
                        .setAudioOffloadMode(TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED)
                        .build()
                    trackSelectionParameters = trackSelectionParameters.buildUpon()
                        .setAudioOffloadPreferences(offloadPrefs)
                        .build()
                }
            }
    }

    private fun isExoEngine(): Boolean =
        activeEngine == PlayerEngineType.MEDIA3_HARDWARE ||
            activeEngine == PlayerEngineType.MEDIA3_COMPATIBILITY

    fun applyTuning(settings: ReceiverSettings) {
        autoReconnectEnabled = settings.autoReconnectLive
        maxReconnectRetries = settings.autoReconnectRetries.coerceIn(1, 10)
        val cleanedUa = settings.customUserAgent.ifBlank { "SatBoxTV/1.0" }
        currentUserAgent = cleanedUa

        val nextConfig = ExoTuningConfig(
            minBufferMs = settings.effectiveMinBufferMs,
            maxBufferMs = settings.effectiveMaxBufferMs,
            playbackStartMs = settings.effectivePlaybackStartMs,
            rebufferMs = settings.effectiveRebufferMs,
            prioritizeTimeOverSize = settings.prioritizeTimeOverSize,
            decoderPriority = settings.decoderPriority,
            audioOffloadEnabled = settings.audioOffloadEnabled,
            networkTimeoutSeconds = settings.networkTimeoutSeconds,
            userAgent = cleanedUa
        )
        if (nextConfig != currentTuning) {
            currentTuning = nextConfig
            if (isExoEngine()) {
                val resumePos = if (currentIsMovie) currentPositionSafe() else 0L
                val wasActive = currentStreamUrl.isNotBlank()
                val oldExo = exoPlayer
                oldExo.removeListener(exoListener)
                oldExo.release()
                val fresh = buildExoPlayer(
                    compatibilityMode = activeEngine == PlayerEngineType.MEDIA3_COMPATIBILITY,
                    config = currentTuning
                )
                fresh.addListener(exoListener)
                _exoPlayerFlow.value = fresh
                if (wasActive) {
                    playStream(currentStreamUrl, currentStreamTitle, resumePos, currentIsMovie)
                }
            }
        }
    }

    fun toggleMute(): Boolean {
        isMuted = !isMuted
        exoPlayer.volume = if (isMuted) 0f else 1f
        runCatching {
            val vol = if (isMuted) 0f else 1f
            nativeMediaPlayer?.setVolume(vol, vol)
        }
        _telemetry.update { it.copy(isMuted = isMuted) }
        return isMuted
    }

    fun setPlayerEngine(engine: PlayerEngineType) {
        if (activeEngine == engine) return
        val resumePos = if (currentIsMovie) currentPositionSafe() else 0L
        val wasActive = currentStreamUrl.isNotBlank()

        reconnectJob?.cancel()
        stopNativeMediaPlayer()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()

        val previousExoCompat = activeEngine == PlayerEngineType.MEDIA3_COMPATIBILITY
        val nextExoCompat = engine == PlayerEngineType.MEDIA3_COMPATIBILITY
        activeEngine = engine

        if (isExoEngine() && previousExoCompat != nextExoCompat) {
            val oldExo = exoPlayer
            oldExo.removeListener(exoListener)
            oldExo.release()
            val fresh = buildExoPlayer(compatibilityMode = nextExoCompat, config = currentTuning)
            fresh.addListener(exoListener)
            _exoPlayerFlow.value = fresh
        }

        _telemetry.update { it.copy(activeEngine = engine, errorMessage = null) }

        if (wasActive) {
            playStream(
                url = currentStreamUrl,
                title = currentStreamTitle,
                startPositionMs = resumePos,
                isMovie = currentIsMovie
            )
        }
    }

    fun updateUserAgent(userAgent: String) {
        val cleaned = userAgent.ifBlank { "SatBoxTV/1.0" }
        if (cleaned == currentUserAgent) return
        currentUserAgent = cleaned
        currentTuning = currentTuning.copy(userAgent = cleaned)
        if (isExoEngine()) {
            val oldExo = exoPlayer
            oldExo.removeListener(exoListener)
            oldExo.release()
            val fresh = buildExoPlayer(
                compatibilityMode = activeEngine == PlayerEngineType.MEDIA3_COMPATIBILITY,
                config = currentTuning
            )
            fresh.addListener(exoListener)
            _exoPlayerFlow.value = fresh
        }
    }

    fun updateAutoReconnect(enabled: Boolean) {
        autoReconnectEnabled = enabled
    }

    fun attachNativeSurface(holder: SurfaceHolder?) {
        nativeSurfaceHolder = holder
        val mp = nativeMediaPlayer
        if (mp != null) {
            runCatching { mp.setDisplay(holder) }
        }
        if (holder != null && activeEngine == PlayerEngineType.NATIVE_MEDIA_PLAYER &&
            currentStreamUrl.isNotBlank() && nativeMediaPlayer == null
        ) {
            startNativeMediaPlayer(currentStreamUrl, pendingNativeStartPosMs)
        }
    }

    fun playStream(
        url: String,
        title: String = "",
        startPositionMs: Long = 0L,
        isMovie: Boolean = false
    ) {
        reconnectJob?.cancel()
        reconnectAttempts = 0
        currentStreamUrl = url
        currentStreamTitle = title
        currentIsMovie = isMovie

        when (activeEngine) {
            PlayerEngineType.MEDIA3_HARDWARE,
            PlayerEngineType.MEDIA3_COMPATIBILITY -> {
                stopNativeMediaPlayer()
                _telemetry.value = PlayerTelemetry(
                    activeEngine = activeEngine,
                    isBuffering = true,
                    hasActiveMedia = true,
                    isLiveStream = !isMovie,
                    playbackSpeed = 1.0f
                )
                val mediaItem = MediaItem.Builder().setUri(Uri.parse(url)).build()
                exoPlayer.setPlaybackParameters(PlaybackParameters(1.0f))
                exoPlayer.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
            }

            PlayerEngineType.NATIVE_MEDIA_PLAYER -> {
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                pendingNativeStartPosMs = startPositionMs.coerceAtLeast(0L)
                _telemetry.value = PlayerTelemetry(
                    activeEngine = activeEngine,
                    isBuffering = true,
                    hasActiveMedia = true,
                    isLiveStream = !isMovie,
                    playbackSpeed = 1.0f
                )
                startNativeMediaPlayer(url, pendingNativeStartPosMs)
            }

            PlayerEngineType.EXTERNAL_PLAYER -> {
                stopNativeMediaPlayer()
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                _telemetry.value = PlayerTelemetry(
                    activeEngine = activeEngine,
                    isPlaying = false,
                    isBuffering = false,
                    hasActiveMedia = true,
                    awaitingExternalLaunch = true,
                    isLiveStream = !isMovie
                )
                ExternalPlayerLauncher.launch(appContext, url, title.ifBlank { "LumaTV Stream" })
                    .onFailure { err ->
                        _telemetry.update {
                            it.copy(
                                errorMessage = "No external video player found (${err.message ?: "install VLC or MX Player"})."
                            )
                        }
                    }
            }
        }
    }

    fun relaunchExternalPlayer() {
        if (currentStreamUrl.isBlank()) return
        ExternalPlayerLauncher.launch(
            appContext,
            currentStreamUrl,
            currentStreamTitle.ifBlank { "LumaTV Stream" }
        ).onFailure {
            _telemetry.update {
                it.copy(errorMessage = "No compatible external player app installed on this device.")
            }
        }
    }

    private fun startNativeMediaPlayer(url: String, startPosMs: Long) {
        stopNativeMediaPlayer()
        val mp = MediaPlayer()
        nativeMediaPlayer = mp
        nativePrepared = false

        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            nativeSurfaceHolder?.let { mp.setDisplay(it) }
            mp.setScreenOnWhilePlaying(true)

            mp.setOnPreparedListener { player ->
                nativePrepared = true
                reconnectAttempts = 0
                if (startPosMs > 0L && currentIsMovie) {
                    runCatching { player.seekTo(startPosMs.toInt()) }
                }
                player.start()
                val dur = player.duration.takeIf { it > 0 }?.toLong() ?: 0L
                _telemetry.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = true,
                        durationMs = dur,
                        isLiveStream = !currentIsMovie && dur <= 0L,
                        videoWidth = player.videoWidth,
                        videoHeight = player.videoHeight,
                        errorMessage = null
                    )
                }
            }

            mp.setOnVideoSizeChangedListener { _, width, height ->
                _telemetry.update { it.copy(videoWidth = width, videoHeight = height) }
            }

            mp.setOnInfoListener { _, what, _ ->
                when (what) {
                    MediaPlayer.MEDIA_INFO_BUFFERING_START ->
                        _telemetry.update { it.copy(isBuffering = true) }
                    MediaPlayer.MEDIA_INFO_BUFFERING_END,
                    MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START ->
                        _telemetry.update { it.copy(isBuffering = false, errorMessage = null) }
                }
                false
            }

            mp.setOnErrorListener { _, _, _ ->
                nativePrepared = false
                _telemetry.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "Classic Native Player couldn't decode this stream — try ExoPlayer."
                    )
                }
                true
            }

            val headers = mapOf("User-Agent" to currentUserAgent)
            mp.setDataSource(appContext, Uri.parse(url), headers)
            mp.prepareAsync()
        }.onFailure {
            _telemetry.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Classic Native Player failed to open stream — try ExoPlayer."
                )
            }
        }
    }

    private fun stopNativeMediaPlayer() {
        nativePrepared = false
        nativeMediaPlayer?.let { mp ->
            runCatching { mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        nativeMediaPlayer = null
    }

    fun retry() {
        if (currentStreamUrl.isBlank()) return
        val resumePos = if (currentIsMovie) currentPositionSafe() else 0L
        playStream(currentStreamUrl, currentStreamTitle, startPositionMs = resumePos, isMovie = currentIsMovie)
    }

    fun togglePlayPause() {
        when (activeEngine) {
            PlayerEngineType.MEDIA3_HARDWARE,
            PlayerEngineType.MEDIA3_COMPATIBILITY -> {
                if (exoPlayer.isPlaying) {
                    exoPlayer.pause()
                } else {
                    if (exoPlayer.playbackState == Player.STATE_IDLE && currentStreamUrl.isNotBlank()) {
                        retry()
                    } else {
                        exoPlayer.play()
                    }
                }
            }

            PlayerEngineType.NATIVE_MEDIA_PLAYER -> {
                val mp = nativeMediaPlayer
                if (mp != null && nativePrepared) {
                    if (mp.isPlaying) {
                        mp.pause()
                        _telemetry.update { it.copy(isPlaying = false) }
                    } else {
                        mp.start()
                        _telemetry.update { it.copy(isPlaying = true) }
                    }
                } else if (currentStreamUrl.isNotBlank()) {
                    retry()
                }
            }

            PlayerEngineType.EXTERNAL_PLAYER -> relaunchExternalPlayer()
        }
    }

    fun seekTo(positionMs: Long) {
        when (activeEngine) {
            PlayerEngineType.MEDIA3_HARDWARE,
            PlayerEngineType.MEDIA3_COMPATIBILITY -> {
                if (!currentIsMovie && exoPlayer.duration <= 0L) return
                val clamped = positionMs.coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
                exoPlayer.seekTo(clamped)
                _telemetry.update { it.copy(positionMs = clamped) }
            }

            PlayerEngineType.NATIVE_MEDIA_PLAYER -> {
                val mp = nativeMediaPlayer ?: return
                if (!nativePrepared) return
                val dur = mp.duration.takeIf { it > 0 }?.toLong() ?: return
                val clamped = positionMs.coerceIn(0L, dur)
                runCatching { mp.seekTo(clamped.toInt()) }
                _telemetry.update { it.copy(positionMs = clamped) }
            }

            PlayerEngineType.EXTERNAL_PLAYER -> Unit
        }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(currentPositionSafe() + deltaMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        if (isExoEngine()) {
            exoPlayer.setPlaybackParameters(PlaybackParameters(clamped))
        }
        _telemetry.update { it.copy(playbackSpeed = clamped) }
    }

    fun selectAudioTrack(option: TrackOption) {
        if (!isExoEngine()) return
        val groups = exoPlayer.currentTracks.groups
        val group = groups.getOrNull(option.groupIndex) ?: return
        val params = exoPlayer.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            .build()
        exoPlayer.trackSelectionParameters = params
    }

    fun selectSubtitleTrack(option: TrackOption?) {
        if (!isExoEngine()) return
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        if (option == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
        } else {
            val group = exoPlayer.currentTracks.groups.getOrNull(option.groupIndex) ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
        }
        exoPlayer.trackSelectionParameters = builder.build()
    }

    fun pauseForBackground() {
        val dur = currentDurationSafe()
        if (currentIsMovie && dur > 0L) {
            onProgressPersist(currentPositionSafe(), dur)
        }
        if (isExoEngine()) {
            exoPlayer.pause()
        } else if (activeEngine == PlayerEngineType.NATIVE_MEDIA_PLAYER) {
            val mp = nativeMediaPlayer
            if (mp != null && nativePrepared && mp.isPlaying) {
                runCatching { mp.pause() }
                _telemetry.update { it.copy(isPlaying = false) }
            }
        }
    }

    fun stopPlayback() {
        reconnectJob?.cancel()
        val dur = currentDurationSafe()
        if (currentIsMovie && dur > 0L) {
            onProgressPersist(currentPositionSafe(), dur)
        }
        stopNativeMediaPlayer()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        currentStreamUrl = ""
        currentStreamTitle = ""
        _telemetry.value = PlayerTelemetry(activeEngine = activeEngine)
    }

    fun release() {
        tickerJob?.cancel()
        reconnectJob?.cancel()
        stopNativeMediaPlayer()
        exoPlayer.removeListener(exoListener)
        exoPlayer.release()
    }

    private fun currentPositionSafe(): Long = when (activeEngine) {
        PlayerEngineType.MEDIA3_HARDWARE,
        PlayerEngineType.MEDIA3_COMPATIBILITY -> exoPlayer.currentPosition.coerceAtLeast(0L)
        PlayerEngineType.NATIVE_MEDIA_PLAYER ->
            if (nativePrepared) runCatching { nativeMediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L) else 0L
        PlayerEngineType.EXTERNAL_PLAYER -> 0L
    }

    private fun currentDurationSafe(): Long = when (activeEngine) {
        PlayerEngineType.MEDIA3_HARDWARE,
        PlayerEngineType.MEDIA3_COMPATIBILITY -> exoPlayer.duration.coerceAtLeast(0L)
        PlayerEngineType.NATIVE_MEDIA_PLAYER ->
            if (nativePrepared) runCatching { nativeMediaPlayer?.duration?.toLong()?.coerceAtLeast(0L) ?: 0L }.getOrDefault(0L) else 0L
        PlayerEngineType.EXTERNAL_PLAYER -> 0L
    }

    private fun scheduleAutoReconnect() {
        reconnectJob?.cancel()
        reconnectAttempts++
        val attempt = reconnectAttempts
        reconnectJob = scope.launch {
            _telemetry.update {
                it.copy(
                    isBuffering = true,
                    errorMessage = "Signal interrupted — reconnecting ($attempt/$maxReconnectRetries)…"
                )
            }
            delay(2_500L)
            if (currentStreamUrl.isNotBlank() && isExoEngine()) {
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
            }
        }
    }

    private fun startProgressTicker() {
        tickerJob = scope.launch {
            var persistTicks = 0
            while (isActive) {
                when (activeEngine) {
                    PlayerEngineType.MEDIA3_HARDWARE,
                    PlayerEngineType.MEDIA3_COMPATIBILITY -> {
                        if (exoPlayer.playbackState == Player.STATE_READY) {
                            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                            val dur = exoPlayer.duration.coerceAtLeast(0L)
                            _telemetry.update { it.copy(positionMs = pos, durationMs = dur) }
                            if (currentIsMovie && dur > 0L && exoPlayer.isPlaying) {
                                persistTicks++
                                if (persistTicks >= 8) {
                                    persistTicks = 0
                                    onProgressPersist(pos, dur)
                                }
                            }
                        }
                    }

                    PlayerEngineType.NATIVE_MEDIA_PLAYER -> {
                        val mp = nativeMediaPlayer
                        if (mp != null && nativePrepared) {
                            val pos = runCatching { mp.currentPosition.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
                            val dur = runCatching { mp.duration.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
                            val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                            _telemetry.update { it.copy(positionMs = pos, durationMs = dur, isPlaying = playing) }
                            if (currentIsMovie && dur > 0L && playing) {
                                persistTicks++
                                if (persistTicks >= 8) {
                                    persistTicks = 0
                                    onProgressPersist(pos, dur)
                                }
                            }
                        }
                    }

                    PlayerEngineType.EXTERNAL_PLAYER -> Unit
                }
                delay(1_000L)
            }
        }
    }
}
