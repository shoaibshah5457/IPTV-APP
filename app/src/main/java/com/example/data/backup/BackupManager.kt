package com.example.data.backup

import com.example.data.local.AspectRatioMode
import com.example.data.local.BufferPreset
import com.example.data.local.ChannelSortOrder
import com.example.data.local.DecoderPriority
import com.example.data.local.PerformanceMode
import com.example.data.local.PlayerEngineType
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSourceType
import com.example.data.local.ReceiverSettings
import com.example.data.local.ReceiverThemeStyle
import com.example.data.local.RemoteAction
import com.example.data.local.RemoteKeySlot
import com.example.data.local.ThemePaletteId
import com.example.data.local.XtreamStreamFormat
import com.example.data.remote.UrlValidator
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val includesCredentials: Boolean = false,
    val settings: BackupSettingsDto,
    val playlists: List<BackupPlaylistDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupPlaylistDto(
    val name: String,
    val sourceType: String,
    val m3uUrl: String = "",
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val epgUrl: String = "",
    val isActive: Boolean = false
)

@JsonClass(generateAdapter = true)
data class BackupSettingsDto(
    val themeStyle: String,
    val themePalette: String,
    val uiScalePercent: Int,
    val fontScalePercent: Int,
    val tvOverscanMarginDp: Int,
    val keepScreenOn: Boolean,
    val clock24Hour: Boolean,
    val showSignalTelemetry: Boolean,
    val performanceMode: String,
    val reduceAnimations: Boolean,
    val imageCacheLimitMb: Int,
    val optimizeLogosLowRam: Boolean,
    val playerEngine: String,
    val bufferPreset: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val playbackStartBufferMs: Int,
    val rebufferMs: Int,
    val prioritizeTimeOverSize: Boolean,
    val decoderPriority: String,
    val audioOffloadEnabled: Boolean,
    val dropLateFrames: Boolean,
    val autoReconnectLive: Boolean,
    val autoReconnectRetries: Int,
    val networkTimeoutSeconds: Int,
    val subtitleTextScalePercent: Int,
    val xtreamStreamFormat: String,
    val customUserAgent: String,
    val epgEnabled: Boolean,
    val showChannelLogos: Boolean,
    val showChannelNumbers: Boolean,
    val showGroupCounts: Boolean,
    val compactChannelRows: Boolean,
    val channelSortOrder: String,
    val autoPlayLastChannel: Boolean,
    val rememberLastGroup: Boolean,
    val osdTimeoutSeconds: Int,
    val numericDialTimeoutMs: Int,
    val aspectRatio: String,
    val remoteKeyMap: Map<String, String> = emptyMap()
)

data class ParsedBackupResult(
    val settings: ReceiverSettings,
    val playlists: List<PlaylistEntity>,
    val skippedInvalidPlaylists: Int
)

object BackupManager {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    fun encode(
        settings: ReceiverSettings,
        playlists: List<PlaylistEntity>,
        includeCredentials: Boolean
    ): String {
        val dtoSettings = BackupSettingsDto(
            themeStyle = settings.themeStyle.name,
            themePalette = settings.themePalette.name,
            uiScalePercent = settings.uiScalePercent,
            fontScalePercent = settings.fontScalePercent,
            tvOverscanMarginDp = settings.tvOverscanMarginDp,
            keepScreenOn = settings.keepScreenOn,
            clock24Hour = settings.clock24Hour,
            showSignalTelemetry = settings.showSignalTelemetry,
            performanceMode = settings.performanceMode.name,
            reduceAnimations = settings.reduceAnimations,
            imageCacheLimitMb = settings.imageCacheLimitMb,
            optimizeLogosLowRam = settings.optimizeLogosLowRam,
            playerEngine = settings.playerEngine.name,
            bufferPreset = settings.bufferPreset.name,
            minBufferMs = settings.minBufferMs,
            maxBufferMs = settings.maxBufferMs,
            playbackStartBufferMs = settings.playbackStartBufferMs,
            rebufferMs = settings.rebufferMs,
            prioritizeTimeOverSize = settings.prioritizeTimeOverSize,
            decoderPriority = settings.decoderPriority.name,
            audioOffloadEnabled = settings.audioOffloadEnabled,
            dropLateFrames = settings.dropLateFrames,
            autoReconnectLive = settings.autoReconnectLive,
            autoReconnectRetries = settings.autoReconnectRetries,
            networkTimeoutSeconds = settings.networkTimeoutSeconds,
            subtitleTextScalePercent = settings.subtitleTextScalePercent,
            xtreamStreamFormat = settings.xtreamStreamFormat.name,
            customUserAgent = settings.customUserAgent,
            epgEnabled = settings.epgEnabled,
            showChannelLogos = settings.showChannelLogos,
            showChannelNumbers = settings.showChannelNumbers,
            showGroupCounts = settings.showGroupCounts,
            compactChannelRows = settings.compactChannelRows,
            channelSortOrder = settings.channelSortOrder.name,
            autoPlayLastChannel = settings.autoPlayLastChannel,
            rememberLastGroup = settings.rememberLastGroup,
            osdTimeoutSeconds = settings.osdTimeoutSeconds,
            numericDialTimeoutMs = settings.numericDialTimeoutMs,
            aspectRatio = settings.aspectRatio.name,
            remoteKeyMap = settings.remoteKeyMap.mapKeys { it.key.name }.mapValues { it.value.name }
        )

        val dtoPlaylists = playlists
            .filter { it.sourceType != PlaylistSourceType.M3U_LOCAL.name }
            .map { p ->
                BackupPlaylistDto(
                    name = p.name,
                    sourceType = p.sourceType,
                    m3uUrl = p.m3uUrl,
                    serverUrl = p.serverUrl,
                    username = if (includeCredentials) p.username else "",
                    password = if (includeCredentials) p.password else "",
                    epgUrl = p.epgUrl,
                    isActive = p.isActive
                )
            }

        return adapter.toJson(
            BackupPayload(
                version = 1,
                exportedAt = System.currentTimeMillis(),
                includesCredentials = includeCredentials,
                settings = dtoSettings,
                playlists = dtoPlaylists
            )
        )
    }

    fun decode(json: String): ParsedBackupResult {
        require(json.length <= 2_000_000) { "Backup file is unexpectedly large." }
        val payload = adapter.fromJson(json)
            ?: throw IllegalArgumentException("Invalid backup JSON format.")
        require(payload.version in 1..2) { "Unsupported backup file version (${payload.version})." }

        val s = payload.settings
        val style = ReceiverThemeStyle.fromStored(s.themeStyle)
        val palette = ThemePaletteId.fromStored(s.themePalette, style.defaultPalette)
        val keyMap = RemoteKeySlot.entries.associateWith { slot ->
            RemoteAction.fromStored(s.remoteKeyMap[slot.name], slot.defaultAction)
        }
        val restoredSettings = ReceiverSettings(
            themeStyle = style,
            themePalette = palette,
            uiScalePercent = s.uiScalePercent.coerceIn(70, 150),
            fontScalePercent = s.fontScalePercent.coerceIn(85, 135),
            tvOverscanMarginDp = s.tvOverscanMarginDp.coerceIn(0, 32),
            keepScreenOn = s.keepScreenOn,
            clock24Hour = s.clock24Hour,
            showSignalTelemetry = s.showSignalTelemetry,
            performanceMode = PerformanceMode.fromStored(s.performanceMode),
            reduceAnimations = s.reduceAnimations,
            imageCacheLimitMb = s.imageCacheLimitMb.coerceIn(16, 256),
            optimizeLogosLowRam = s.optimizeLogosLowRam,
            playerEngine = PlayerEngineType.entries.firstOrNull { it.name == s.playerEngine }
                ?: PlayerEngineType.MEDIA3_HARDWARE,
            bufferPreset = BufferPreset.fromStored(s.bufferPreset),
            minBufferMs = s.minBufferMs.coerceIn(2_000, 60_000),
            maxBufferMs = s.maxBufferMs.coerceIn(8_000, 120_000),
            playbackStartBufferMs = s.playbackStartBufferMs.coerceIn(500, 10_000),
            rebufferMs = s.rebufferMs.coerceIn(1_000, 15_000),
            prioritizeTimeOverSize = s.prioritizeTimeOverSize,
            decoderPriority = DecoderPriority.fromStored(s.decoderPriority),
            audioOffloadEnabled = s.audioOffloadEnabled,
            dropLateFrames = s.dropLateFrames,
            autoReconnectLive = s.autoReconnectLive,
            autoReconnectRetries = s.autoReconnectRetries.coerceIn(1, 10),
            networkTimeoutSeconds = s.networkTimeoutSeconds.coerceIn(5, 45),
            subtitleTextScalePercent = s.subtitleTextScalePercent.coerceIn(75, 150),
            xtreamStreamFormat = XtreamStreamFormat.entries.firstOrNull { it.name == s.xtreamStreamFormat }
                ?: XtreamStreamFormat.MPEG_TS,
            customUserAgent = s.customUserAgent.trim().ifBlank { "SatBoxTV/1.0" },
            epgEnabled = s.epgEnabled,
            showChannelLogos = s.showChannelLogos,
            showChannelNumbers = s.showChannelNumbers,
            showGroupCounts = s.showGroupCounts,
            compactChannelRows = s.compactChannelRows,
            channelSortOrder = ChannelSortOrder.fromStored(s.channelSortOrder),
            autoPlayLastChannel = s.autoPlayLastChannel,
            rememberLastGroup = s.rememberLastGroup,
            osdTimeoutSeconds = s.osdTimeoutSeconds.coerceIn(3, 15),
            numericDialTimeoutMs = s.numericDialTimeoutMs.coerceIn(800, 3_500),
            aspectRatio = AspectRatioMode.entries.firstOrNull { it.name == s.aspectRatio }
                ?: AspectRatioMode.FIT,
            remoteKeyMap = keyMap
        )

        var skipped = 0
        val validPlaylists = mutableListOf<PlaylistEntity>()
        for (item in payload.playlists) {
            val safeName = item.name.trim().take(80).ifBlank { "Restored Playlist" }
            val safeEpg = item.epgUrl.trim().takeIf {
                it.isNotBlank() && UrlValidator.normalizeHttpUrl(it) != null
            }.orEmpty()

            when (item.sourceType) {
                PlaylistSourceType.M3U_URL.name -> {
                    val safeUrl = UrlValidator.normalizeHttpUrl(item.m3uUrl)?.toString()
                    if (safeUrl == null) {
                        skipped++
                    } else {
                        validPlaylists.add(
                            PlaylistEntity(
                                name = safeName,
                                sourceType = PlaylistSourceType.M3U_URL.name,
                                m3uUrl = safeUrl,
                                epgUrl = safeEpg,
                                isActive = item.isActive
                            )
                        )
                    }
                }

                PlaylistSourceType.XTREAM.name -> {
                    val safeServer = UrlValidator.normalizeHttpUrl(item.serverUrl)?.toString()
                    if (safeServer == null || item.username.isBlank() || item.password.isBlank()) {
                        skipped++
                    } else {
                        validPlaylists.add(
                            PlaylistEntity(
                                name = safeName,
                                sourceType = PlaylistSourceType.XTREAM.name,
                                serverUrl = safeServer,
                                username = item.username.trim(),
                                password = item.password.trim(),
                                epgUrl = safeEpg,
                                isActive = item.isActive
                            )
                        )
                    }
                }

                else -> skipped++
            }
        }

        return ParsedBackupResult(
            settings = restoredSettings,
            playlists = validPlaylists,
            skippedInvalidPlaylists = skipped
        )
    }
}
