package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.data.backup.BackupManager
import com.example.data.device.DeviceAnalysisReport
import com.example.data.device.DeviceAnalyzer
import com.example.data.local.AspectRatioMode
import com.example.data.local.BufferPreset
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelSortOrder
import com.example.data.local.DecoderPriority
import com.example.data.local.DeviceScreenMode
import com.example.data.local.DpiPreset
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PerformanceMode
import com.example.data.local.PlayerEngineType
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSourceType
import com.example.data.local.ReceiverSettings
import com.example.data.local.ReceiverThemeStyle
import com.example.data.local.RemoteAction
import com.example.data.local.RemoteKeySlot
import com.example.data.local.SatBoxDatabase
import com.example.data.local.SettingsStore
import com.example.data.local.ThemePaletteId
import com.example.data.local.XtreamStreamFormat
import com.example.data.remote.DemoPlaylistPreset
import com.example.data.repository.IptvRepository
import com.example.player.PlayerTelemetry
import com.example.player.ReceiverPlayerController
import com.example.player.TrackOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReceiverScreen {
    HUB_HOME,
    LIVE_TV,
    MOVIES,
    SOURCES,
    SETTINGS,
    ABOUT
}

const val GROUP_ALL = "All"
const val GROUP_FAVORITES = "Favorites"
const val GROUP_RECENT = "Recent"

data class NowNextEpg(
    val now: EpgProgramEntity?,
    val next: EpgProgramEntity?
) {
    fun progressFraction(nowMs: Long = System.currentTimeMillis()): Float {
        val current = now ?: return 0f
        val span = (current.endTimeMs - current.startTimeMs).coerceAtLeast(1L)
        return ((nowMs - current.startTimeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

data class SatBoxUiState(
    val currentScreen: ReceiverScreen = ReceiverScreen.LIVE_TV,
    val playlists: List<PlaylistEntity> = emptyList(),
    val activePlaylist: PlaylistEntity? = null,
    val liveChannels: List<ChannelEntity> = emptyList(),
    val movies: List<ChannelEntity> = emptyList(),
    val currentChannel: ChannelEntity? = null,
    val selectedLiveGroup: String = GROUP_ALL,
    val liveSearchQuery: String = "",
    val selectedMovieGroup: String = GROUP_ALL,
    val movieSearchQuery: String = "",
    val isChannelListOpen: Boolean = false,
    val isInfoBannerVisible: Boolean = true,
    val isControlsLocked: Boolean = false,
    val isTrackSheetOpen: Boolean = false,
    val isDesignPickerOpen: Boolean = false,
    val selectedMovieForDetails: ChannelEntity? = null,
    val numericDialBuffer: String = "",
    val settings: ReceiverSettings = ReceiverSettings(),
    val epgMap: Map<String, NowNextEpg> = emptyMap(),
    val isSyncing: Boolean = false,
    val syncStatusText: String? = null,
    val toastMessage: String? = null,
    val errorMessage: String? = null,
    val sleepTimerMinutesLeft: Int? = null,
    val deviceReport: DeviceAnalysisReport? = null,
    val previousChannelId: Long = -1L
) {
    val hasPlaylists: Boolean get() = playlists.isNotEmpty()

    val liveGroups: List<String>
        get() {
            val base = mutableListOf(GROUP_ALL, GROUP_FAVORITES, GROUP_RECENT)
            val dynamic = liveChannels.map { it.groupTitle }.distinct()
            base.addAll(dynamic)
            return base
        }

    val liveGroupCounts: Map<String, Int>
        get() {
            val map = HashMap<String, Int>()
            map[GROUP_ALL] = liveChannels.size
            map[GROUP_FAVORITES] = liveChannels.count { it.isFavorite }
            map[GROUP_RECENT] = liveChannels.count { it.lastWatchedAt > 0L }.coerceAtMost(40)
            liveChannels.forEach { ch ->
                map[ch.groupTitle] = (map[ch.groupTitle] ?: 0) + 1
            }
            return map
        }

    val filteredLiveChannels: List<ChannelEntity>
        get() {
            val groupFiltered = when (selectedLiveGroup) {
                GROUP_ALL -> liveChannels
                GROUP_FAVORITES -> liveChannels.filter { it.isFavorite }
                GROUP_RECENT -> liveChannels
                    .filter { it.lastWatchedAt > 0L }
                    .sortedByDescending { it.lastWatchedAt }
                    .take(40)
                else -> liveChannels.filter { it.groupTitle == selectedLiveGroup }
            }
            val q = liveSearchQuery.trim()
            val searched = if (q.isEmpty()) {
                groupFiltered
            } else {
                groupFiltered.filter {
                    it.name.contains(q, ignoreCase = true) ||
                        it.channelNumber.toString() == q ||
                        it.groupTitle.contains(q, ignoreCase = true)
                }
            }
            return when (settings.channelSortOrder) {
                ChannelSortOrder.PLAYLIST -> searched
                ChannelSortOrder.NAME_ASC -> searched.sortedBy { it.name.lowercase() }
                ChannelSortOrder.NAME_DESC -> searched.sortedByDescending { it.name.lowercase() }
                ChannelSortOrder.GROUP_NAME -> searched.sortedWith(
                    compareBy({ it.groupTitle.lowercase() }, { it.name.lowercase() })
                )
                ChannelSortOrder.MOST_WATCHED -> searched.sortedWith(
                    compareByDescending<ChannelEntity> { it.lastWatchedAt }.thenBy { it.channelNumber }
                )
            }
        }

    val movieGroups: List<String>
        get() {
            val base = mutableListOf(GROUP_ALL, GROUP_FAVORITES)
            val dynamic = movies.map { it.groupTitle }.distinct()
            base.addAll(dynamic)
            return base
        }

    val filteredMovies: List<ChannelEntity>
        get() {
            val groupFiltered = when (selectedMovieGroup) {
                GROUP_ALL -> movies
                GROUP_FAVORITES -> movies.filter { it.isFavorite }
                else -> movies.filter { it.groupTitle == selectedMovieGroup }
            }
            val q = movieSearchQuery.trim()
            if (q.isEmpty()) return groupFiltered
            return groupFiltered.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.groupTitle.contains(q, ignoreCase = true)
            }
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SatBoxViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SatBoxDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application)
    private val repository = IptvRepository(database.iptvDao(), settingsStore)

    val playerController = ReceiverPlayerController(
        context = application,
        httpClient = repository.httpClient,
        scope = viewModelScope,
        onProgressPersist = { posMs, durMs ->
            val current = _uiState.value.currentChannel
            if (current != null && current.isMovie) {
                viewModelScope.launch {
                    repository.saveMovieProgress(current.id, posMs, durMs)
                }
            }
        }
    )

    val playerTelemetry: StateFlow<PlayerTelemetry> = playerController.telemetry

    private val _uiState = MutableStateFlow(SatBoxUiState())
    val uiState: StateFlow<SatBoxUiState> = _uiState.asStateFlow()

    private var infoBannerAutoHideJob: Job? = null
    private var dialConfirmJob: Job? = null
    private var toastAutoClearJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var autoTunedPlaylistId: Long = -1L
    private var didRunStartupCheck: Boolean = false

    init {
        observeDataSources()
        runStartupDeviceAnalysisIfNeeded()
    }

    private fun runStartupDeviceAnalysisIfNeeded() {
        viewModelScope.launch {
            val report = withContext(Dispatchers.Default) {
                DeviceAnalyzer.analyze(getApplication())
            }
            _uiState.update { it.copy(deviceReport = report) }
            val currentSettings = settingsStore.settingsFlow.first()
            if (!currentSettings.hasRunDeviceAnalysis && !didRunStartupCheck) {
                didRunStartupCheck = true
                settingsStore.applyDeviceOptimization(
                    tierLabel = report.tier.label,
                    summary = report.summaryLine,
                    performanceMode = report.recommendedPerformanceMode,
                    reduceAnimations = report.recommendedReduceAnimations,
                    imageCacheMb = report.recommendedImageCacheMb,
                    optimizeLogos = report.recommendedOptimizeLogos,
                    bufferPreset = report.recommendedBufferPreset,
                    decoderPriority = report.recommendedDecoderPriority,
                    prioritizeTime = report.recommendedPrioritizeTime,
                    dropLateFrames = report.recommendedDropLateFrames,
                    compactRows = report.recommendedCompactRows,
                    uiScalePercent = report.recommendedUiScalePercent,
                    tvOverscanDp = report.recommendedOverscanDp,
                    recommendedPalette = report.recommendedPalette
                )
            }
        }
    }

    private fun observeDataSources() {
        val activeChannelsFlow = repository.activePlaylistFlow.flatMapLatest { playlist ->
            if (playlist == null) flowOf(emptyList()) else repository.observeLiveChannels(playlist.id)
        }
        val activeMoviesFlow = repository.activePlaylistFlow.flatMapLatest { playlist ->
            if (playlist == null) flowOf(emptyList()) else repository.observeMovies(playlist.id)
        }
        val activeEpgFlow = combine(
            repository.activePlaylistFlow,
            settingsStore.settingsFlow
        ) { playlist, settings ->
            if (playlist != null && settings.epgEnabled) playlist.id else -1L
        }.flatMapLatest { playlistId ->
            if (playlistId <= 0L) flowOf(emptyList()) else repository.observeUpcomingEpg(playlistId)
        }

        viewModelScope.launch {
            settingsStore.settingsFlow.collect { settings ->
                playerController.applyTuning(settings)
                playerController.setPlayerEngine(settings.playerEngine)
                _uiState.update { state ->
                    val resolvedGroup = if (!didRunStartupCheck && settings.rememberLastGroup && settings.lastSelectedGroup.isNotBlank()) {
                        settings.lastSelectedGroup
                    } else {
                        state.selectedLiveGroup
                    }
                    state.copy(
                        settings = settings,
                        previousChannelId = if (state.previousChannelId <= 0L) settings.previousChannelId else state.previousChannelId,
                        selectedLiveGroup = resolvedGroup
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                repository.playlistsFlow,
                repository.activePlaylistFlow,
                activeChannelsFlow,
                activeMoviesFlow,
                activeEpgFlow
            ) { playlists, active, liveChannels, movies, epgList ->
                DataSnapshot(playlists, active, liveChannels, movies, epgList)
            }.collect { snap ->
                val epgLookup = buildNowNextMap(snap.epgList)
                val prevCurrent = _uiState.value.currentChannel
                val updatedCurrent = prevCurrent?.let { curr ->
                    (snap.liveChannels + snap.movies).firstOrNull { it.id == curr.id }
                }

                _uiState.update { state ->
                    val validGroup = if (state.selectedLiveGroup in listOf(GROUP_ALL, GROUP_FAVORITES, GROUP_RECENT) ||
                        snap.liveChannels.any { it.groupTitle == state.selectedLiveGroup }
                    ) {
                        state.selectedLiveGroup
                    } else {
                        GROUP_ALL
                    }
                    state.copy(
                        playlists = snap.playlists,
                        activePlaylist = snap.active,
                        liveChannels = snap.liveChannels,
                        movies = snap.movies,
                        currentChannel = updatedCurrent,
                        selectedLiveGroup = validGroup,
                        epgMap = epgLookup
                    )
                }

                // Classic satellite receiver behavior: auto-tune last watched or Channel 001 on startup
                val activeId = snap.active?.id ?: -1L
                if (activeId > 0L && activeId != autoTunedPlaylistId && snap.liveChannels.isNotEmpty()) {
                    autoTunedPlaylistId = activeId
                    val settings = _uiState.value.settings
                    val preferred = snap.liveChannels.firstOrNull { it.id == settings.lastChannelId }
                        ?: snap.liveChannels.first()
                    if (settings.autoPlayLastChannel) {
                        tuneChannel(preferred, closeChannelList = true)
                    } else {
                        _uiState.update { it.copy(currentChannel = preferred, isChannelListOpen = true) }
                    }
                }
            }
        }
    }

    private fun buildNowNextMap(programs: List<EpgProgramEntity>): Map<String, NowNextEpg> {
        if (programs.isEmpty()) return emptyMap()
        val nowMs = System.currentTimeMillis()
        val grouped = programs.groupBy { it.tvgId.lowercase() }
        val result = HashMap<String, NowNextEpg>(grouped.size)
        for ((tvgId, list) in grouped) {
            val current = list.firstOrNull { it.startTimeMs <= nowMs && it.endTimeMs > nowMs }
            val next = list.firstOrNull { it.startTimeMs >= (current?.endTimeMs ?: nowMs) }
            if (current != null || next != null) {
                result[tvgId] = NowNextEpg(now = current, next = next)
            }
        }
        return result
    }

    fun navigateTo(screen: ReceiverScreen) {
        _uiState.update {
            it.copy(
                currentScreen = screen,
                isChannelListOpen = false,
                isTrackSheetOpen = false,
                isDesignPickerOpen = false,
                selectedMovieForDetails = null
            )
        }
        if (screen == ReceiverScreen.LIVE_TV) {
            showInfoBannerTemporarily()
        }
    }

    fun toggleDesignPicker(open: Boolean? = null) {
        _uiState.update {
            it.copy(
                isDesignPickerOpen = open ?: !it.isDesignPickerOpen,
                isChannelListOpen = false,
                isTrackSheetOpen = false
            )
        }
    }

    fun toggleChannelList(forceOpen: Boolean? = null) {
        _uiState.update { state ->
            val nextOpen = forceOpen ?: !state.isChannelListOpen
            state.copy(
                currentScreen = ReceiverScreen.LIVE_TV,
                isChannelListOpen = nextOpen,
                isTrackSheetOpen = false,
                isInfoBannerVisible = if (nextOpen) false else true
            )
        }
        if (!_uiState.value.isChannelListOpen) {
            showInfoBannerTemporarily()
        }
    }

    fun showInfoBannerTemporarily() {
        _uiState.update { it.copy(isInfoBannerVisible = true) }
        infoBannerAutoHideJob?.cancel()
        val timeoutSec = _uiState.value.settings.osdTimeoutSeconds
        infoBannerAutoHideJob = viewModelScope.launch {
            delay(timeoutSec * 1_000L)
            if (!_uiState.value.isChannelListOpen && !_uiState.value.isTrackSheetOpen) {
                _uiState.update { it.copy(isInfoBannerVisible = false) }
            }
        }
    }

    fun toggleInfoBanner() {
        if (_uiState.value.isControlsLocked) return
        if (_uiState.value.isInfoBannerVisible) {
            infoBannerAutoHideJob?.cancel()
            _uiState.update { it.copy(isInfoBannerVisible = false) }
        } else {
            showInfoBannerTemporarily()
        }
    }

    fun toggleControlsLock() {
        _uiState.update {
            it.copy(
                isControlsLocked = !it.isControlsLocked,
                isChannelListOpen = false,
                isTrackSheetOpen = false
            )
        }
    }

    fun toggleTrackSheet(open: Boolean? = null) {
        _uiState.update {
            it.copy(
                isTrackSheetOpen = open ?: !it.isTrackSheetOpen,
                isChannelListOpen = false
            )
        }
    }

    fun selectLiveGroup(group: String) {
        _uiState.update { it.copy(selectedLiveGroup = group) }
        if (_uiState.value.settings.rememberLastGroup) {
            viewModelScope.launch { settingsStore.setLastSelectedGroup(group) }
        }
    }

    fun cycleLiveGroup(delta: Int) {
        val groups = _uiState.value.liveGroups
        if (groups.isEmpty()) return
        val currentIdx = groups.indexOf(_uiState.value.selectedLiveGroup).coerceAtLeast(0)
        val nextIdx = (currentIdx + delta + groups.size) % groups.size
        selectLiveGroup(groups[nextIdx])
    }

    fun updateLiveSearch(query: String) {
        _uiState.update { it.copy(liveSearchQuery = query) }
    }

    fun selectMovieGroup(group: String) {
        _uiState.update { it.copy(selectedMovieGroup = group) }
    }

    fun updateMovieSearch(query: String) {
        _uiState.update { it.copy(movieSearchQuery = query) }
    }

    fun openMovieDetails(movie: ChannelEntity?) {
        _uiState.update { it.copy(selectedMovieForDetails = movie) }
    }

    fun tuneChannel(
        channel: ChannelEntity,
        closeChannelList: Boolean = true,
        stayOnCurrentScreen: Boolean = false
    ) {
        val prevId = _uiState.value.currentChannel?.id?.takeIf { it > 0L && it != channel.id }
            ?: _uiState.value.previousChannelId
        _uiState.update {
            it.copy(
                currentScreen = if (stayOnCurrentScreen) it.currentScreen else ReceiverScreen.LIVE_TV,
                currentChannel = channel,
                previousChannelId = prevId,
                isChannelListOpen = if (closeChannelList) false else it.isChannelListOpen,
                selectedMovieForDetails = null,
                numericDialBuffer = ""
            )
        }
        playerController.playStream(
            url = channel.streamUrl,
            title = channel.name,
            startPositionMs = 0L,
            isMovie = false
        )
        viewModelScope.launch {
            repository.markWatched(channel.id)
            settingsStore.setLastChannelIds(channel.id, prevId)
        }
        showInfoBannerTemporarily()
    }

    fun recallPreviousChannel() {
        val state = _uiState.value
        val prevId = state.previousChannelId
        if (prevId <= 0L || prevId == state.currentChannel?.id) {
            showToast("No previous channel yet")
            return
        }
        val prev = state.liveChannels.firstOrNull { it.id == prevId }
            ?: state.movies.firstOrNull { it.id == prevId }
        if (prev != null) {
            tuneChannel(prev, closeChannelList = true)
            showToast("Recalled ${prev.name}")
        } else {
            showToast("Previous channel unavailable")
        }
    }

    fun playMovie(movie: ChannelEntity, resumeFromSaved: Boolean) {
        val startPos = if (resumeFromSaved && movie.resumePositionMs > 5_000L) {
            movie.resumePositionMs
        } else {
            0L
        }
        _uiState.update {
            it.copy(
                currentScreen = ReceiverScreen.LIVE_TV,
                currentChannel = movie,
                isChannelListOpen = false,
                selectedMovieForDetails = null
            )
        }
        playerController.playStream(
            url = movie.streamUrl,
            title = movie.name,
            startPositionMs = startPos,
            isMovie = true
        )
        viewModelScope.launch {
            repository.markWatched(movie.id)
        }
        showInfoBannerTemporarily()
    }

    fun zapChannel(delta: Int) {
        val state = _uiState.value
        val list = state.filteredLiveChannels.ifEmpty { state.liveChannels }
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == state.currentChannel?.id }
        val nextIdx = if (currentIdx < 0) {
            0
        } else {
            (currentIdx + delta + list.size) % list.size
        }
        tuneChannel(list[nextIdx], closeChannelList = true)
    }

    fun onRemoteDigitPressed(digit: Int) {
        if (digit !in 0..9) return
        val current = _uiState.value.numericDialBuffer
        val updated = (current + digit.toString()).takeLast(4)
        _uiState.update { it.copy(numericDialBuffer = updated) }
        dialConfirmJob?.cancel()
        val timeoutMs = _uiState.value.settings.numericDialTimeoutMs.toLong()
        dialConfirmJob = viewModelScope.launch {
            delay(timeoutMs)
            commitNumericDial()
        }
    }

    fun dispatchRemoteAction(slot: RemoteKeySlot): Boolean {
        val action = _uiState.value.settings.remoteActionFor(slot)
        if (action == RemoteAction.NONE) return false
        when (action) {
            RemoteAction.CHANNEL_LIST -> toggleChannelList(true)
            RemoteAction.INFO_BAR -> toggleInfoBanner()
            RemoteAction.ZAP_NEXT -> zapChannel(1)
            RemoteAction.ZAP_PREV -> zapChannel(-1)
            RemoteAction.RECALL_LAST -> recallPreviousChannel()
            RemoteAction.TOGGLE_FAVORITE -> _uiState.value.currentChannel?.let(::toggleFavorite)
            RemoteAction.SEEK_BACK_10 -> {
                playerController.seekBy(-10_000L)
                showInfoBannerTemporarily()
            }
            RemoteAction.SEEK_FWD_10 -> {
                playerController.seekBy(10_000L)
                showInfoBannerTemporarily()
            }
            RemoteAction.ASPECT_RATIO -> cycleAspectRatio()
            RemoteAction.TRACK_OPTIONS -> toggleTrackSheet(true)
            RemoteAction.MUTE_TOGGLE -> {
                val muted = playerController.toggleMute()
                showToast(if (muted) "Muted" else "Unmuted")
            }
            RemoteAction.NONE -> Unit
        }
        return true
    }

    fun commitNumericDial() {
        dialConfirmJob?.cancel()
        val buffer = _uiState.value.numericDialBuffer
        if (buffer.isBlank()) return
        val targetNumber = buffer.toIntOrNull()
        _uiState.update { it.copy(numericDialBuffer = "") }
        if (targetNumber == null) return
        val match = _uiState.value.liveChannels.firstOrNull { it.channelNumber == targetNumber }
        if (match != null) {
            tuneChannel(match, closeChannelList = true)
        } else {
            showToast("Channel ${targetNumber.toString().padStart(3, '0')} not found")
        }
    }

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(channel)
            val msg = if (channel.isFavorite) {
                "Removed ${channel.name} from Favorites"
            } else {
                "Added ${channel.name} to Favorites"
            }
            showToast(msg)
        }
    }

    private fun primaryHomeScreen(): ReceiverScreen =
        if (_uiState.value.settings.themeStyle.isPersistentDashboard) {
            ReceiverScreen.HUB_HOME
        } else {
            ReceiverScreen.LIVE_TV
        }

    fun loadDemoPlaylist(preset: DemoPlaylistPreset) {
        val existing = _uiState.value.playlists.firstOrNull {
            it.m3uUrl.equals(preset.url, ignoreCase = true)
        }
        if (existing != null) {
            switchPlaylist(existing.id)
            showToast("Switched to ${preset.name}")
        } else {
            addM3uUrl(name = preset.name, url = preset.url, epgUrl = "")
        }
    }

    fun addM3uUrl(name: String, url: String, epgUrl: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSyncing = true, syncStatusText = "Loading M3U playlist…", errorMessage = null)
            }
            runCatching {
                repository.addM3uUrlPlaylist(name, url, epgUrl)
            }.onSuccess { saved ->
                autoTunedPlaylistId = -1L
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = null,
                        currentScreen = primaryHomeScreen()
                    )
                }
                showToast("Loaded ${saved.channelCount} channels & ${saved.movieCount} movies")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = null,
                        errorMessage = err.message ?: "Failed to load M3U playlist."
                    )
                }
            }
        }
    }

    fun importLocalM3u(uri: Uri, displayName: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSyncing = true, syncStatusText = "Importing local M3U file…", errorMessage = null)
            }
            runCatching {
                val resolver = getApplication<Application>().contentResolver
                val stream = resolver.openInputStream(uri)
                    ?: throw IllegalStateException("Could not open selected M3U file.")
                stream.use { input ->
                    repository.importLocalM3uPlaylist(displayName, input)
                }
            }.onSuccess { saved ->
                autoTunedPlaylistId = -1L
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = null,
                        currentScreen = primaryHomeScreen()
                    )
                }
                showToast("Imported ${saved.channelCount} channels & ${saved.movieCount} movies")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = null,
                        errorMessage = err.message ?: "Failed to import M3U file."
                    )
                }
            }
        }
    }

    fun addXtreamAccount(
        name: String,
        serverUrl: String,
        username: String,
        password: String,
        customEpgUrl: String
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSyncing = true, syncStatusText = "Connecting to Xtream server…", errorMessage = null)
            }
            runCatching {
                repository.addXtreamPlaylist(name, serverUrl, username, password, customEpgUrl)
            }.onSuccess { saved ->
                autoTunedPlaylistId = -1L
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = null,
                        currentScreen = primaryHomeScreen()
                    )
                }
                showToast("Connected: ${saved.channelCount} Live TV, ${saved.movieCount} Movies")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = null,
                        errorMessage = err.message ?: "Xtream Codes login failed."
                    )
                }
            }
        }
    }

    fun refreshPlaylist(playlistId: Long) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSyncing = true, syncStatusText = "Refreshing playlist…", errorMessage = null)
            }
            runCatching {
                repository.refreshPlaylist(playlistId)
            }.onSuccess { updated ->
                _uiState.update { it.copy(isSyncing = false, syncStatusText = null) }
                showToast("Synced ${updated.channelCount} channels & ${updated.movieCount} movies")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = null,
                        errorMessage = err.message ?: "Refresh failed."
                    )
                }
            }
        }
    }

    fun switchPlaylist(playlistId: Long) {
        viewModelScope.launch {
            autoTunedPlaylistId = -1L
            repository.switchActivePlaylist(playlistId)
            _uiState.update {
                it.copy(
                    currentScreen = primaryHomeScreen(),
                    selectedLiveGroup = GROUP_ALL,
                    selectedMovieGroup = GROUP_ALL
                )
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            val wasActive = _uiState.value.activePlaylist?.id == playlistId
            repository.deletePlaylist(playlistId)
            if (wasActive) {
                autoTunedPlaylistId = -1L
                playerController.stopPlayback()
                _uiState.update { it.copy(currentChannel = null) }
            }
            showToast("Playlist removed")
        }
    }

    fun setEpgEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setEpgEnabled(enabled)
            val active = _uiState.value.activePlaylist
            if (enabled && active != null && active.epgUrl.isNotBlank()) {
                syncActiveEpg()
            } else if (!enabled && active != null) {
                repository.clearEpgForPlaylist(active.id)
                showToast("EPG disabled — clean receiver mode")
            }
        }
    }

    fun updateActivePlaylistEpgUrlAndSync(epgUrl: String) {
        val active = _uiState.value.activePlaylist ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSyncing = true, syncStatusText = "Updating XMLTV EPG…", errorMessage = null)
            }
            runCatching {
                repository.updatePlaylistEpgUrl(active.id, epgUrl)
                settingsStore.setEpgEnabled(true)
                val updated = active.copy(epgUrl = epgUrl.trim())
                if (updated.epgUrl.isNotBlank()) {
                    repository.syncEpgForPlaylist(updated)
                } else {
                    0
                }
            }.onSuccess { count ->
                _uiState.update { it.copy(isSyncing = false, syncStatusText = null) }
                showToast("EPG synced ($count upcoming programs)")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = null,
                        errorMessage = err.message ?: "EPG sync failed."
                    )
                }
            }
        }
    }

    fun syncActiveEpg() {
        val active = _uiState.value.activePlaylist ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSyncing = true, syncStatusText = "Syncing EPG guide…", errorMessage = null)
            }
            runCatching {
                repository.syncEpgForPlaylist(active)
            }.onSuccess { count ->
                _uiState.update { it.copy(isSyncing = false, syncStatusText = null) }
                showToast("EPG updated ($count programs)")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = null,
                        errorMessage = err.message ?: "Failed to sync EPG."
                    )
                }
            }
        }
    }

    fun cycleAspectRatio() {
        viewModelScope.launch {
            val next = _uiState.value.settings.aspectRatio.next()
            settingsStore.setAspectRatio(next)
            showToast("Aspect Ratio: ${next.label}")
        }
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        viewModelScope.launch {
            settingsStore.setAspectRatio(mode)
        }
    }

    fun setThemeStyle(style: ReceiverThemeStyle, applyDefaultPalette: Boolean = true) {
        viewModelScope.launch {
            settingsStore.setThemeStyle(style, applyDefaultPalette)
            val state = _uiState.value
            if (state.hasPlaylists) {
                if (style.isPersistentDashboard && state.currentScreen == ReceiverScreen.LIVE_TV) {
                    _uiState.update { it.copy(currentScreen = ReceiverScreen.HUB_HOME, isChannelListOpen = false) }
                } else if (!style.isPersistentDashboard && state.currentScreen == ReceiverScreen.HUB_HOME) {
                    _uiState.update { it.copy(currentScreen = ReceiverScreen.LIVE_TV) }
                }
            }
            showToast("Layout: ${style.displayName}")
        }
    }

    fun setThemePalette(palette: ThemePaletteId) {
        viewModelScope.launch {
            settingsStore.setThemePalette(palette)
            showToast("Theme: ${palette.displayName}")
        }
    }

    fun setDeviceScreenMode(mode: DeviceScreenMode) {
        viewModelScope.launch {
            settingsStore.setDeviceScreenMode(mode, applyRecommendedScaling = true)
            showToast("Screen layout: ${mode.label}")
        }
    }

    fun setUiScalePercent(percent: Int) {
        viewModelScope.launch { settingsStore.setUiScalePercent(percent) }
    }

    fun applyDpiPreset(preset: DpiPreset) {
        viewModelScope.launch {
            settingsStore.setUiScalePercent(preset.uiScalePercent)
            settingsStore.setFontScalePercent(preset.fontScalePercent)
            showToast("Display: ${preset.label}")
        }
    }

    fun setFontScalePercent(percent: Int) {
        viewModelScope.launch { settingsStore.setFontScalePercent(percent) }
    }

    fun setTvOverscanMarginDp(dp: Int) {
        viewModelScope.launch { settingsStore.setTvOverscanMarginDp(dp) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setKeepScreenOn(enabled) }
    }

    fun setClock24Hour(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setClock24Hour(enabled) }
    }

    fun setShowSignalTelemetry(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setShowSignalTelemetry(enabled) }
    }

    fun runDeviceAnalysisAndOptimize() {
        viewModelScope.launch {
            val report = withContext(Dispatchers.Default) {
                DeviceAnalyzer.analyze(getApplication())
            }
            _uiState.update { it.copy(deviceReport = report) }
            settingsStore.applyDeviceOptimization(
                tierLabel = report.tier.label,
                summary = report.summaryLine,
                performanceMode = report.recommendedPerformanceMode,
                reduceAnimations = report.recommendedReduceAnimations,
                imageCacheMb = report.recommendedImageCacheMb,
                optimizeLogos = report.recommendedOptimizeLogos,
                bufferPreset = report.recommendedBufferPreset,
                decoderPriority = report.recommendedDecoderPriority,
                prioritizeTime = report.recommendedPrioritizeTime,
                dropLateFrames = report.recommendedDropLateFrames,
                compactRows = report.recommendedCompactRows,
                uiScalePercent = report.recommendedUiScalePercent,
                tvOverscanDp = report.recommendedOverscanDp,
                recommendedPalette = report.recommendedPalette
            )
            showToast("Optimized for ${report.tier.label}")
        }
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        viewModelScope.launch {
            settingsStore.setPerformanceMode(mode)
            showToast("Performance: ${mode.displayName}")
        }
    }

    fun setReduceAnimations(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setReduceAnimations(enabled) }
    }

    fun setImageCacheLimitMb(mb: Int) {
        viewModelScope.launch { settingsStore.setImageCacheLimitMb(mb) }
    }

    fun setOptimizeLogosLowRam(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setOptimizeLogosLowRam(enabled) }
    }

    fun setPlayerEngine(engine: PlayerEngineType) {
        viewModelScope.launch {
            settingsStore.setPlayerEngine(engine)
            showToast("Player: ${engine.displayName}")
        }
    }

    fun setBufferPreset(preset: BufferPreset) {
        viewModelScope.launch {
            settingsStore.setBufferPreset(preset)
            showToast("Buffer: ${preset.displayName}")
        }
    }

    fun setCustomBuffers(minMs: Int, maxMs: Int, startMs: Int, rebufferMs: Int) {
        viewModelScope.launch {
            settingsStore.setCustomBuffers(minMs, maxMs, startMs, rebufferMs)
        }
    }

    fun setPrioritizeTimeOverSize(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setPrioritizeTimeOverSize(enabled) }
    }

    fun setDecoderPriority(priority: DecoderPriority) {
        viewModelScope.launch {
            settingsStore.setDecoderPriority(priority)
            showToast("Decoder: ${priority.displayName}")
        }
    }

    fun setAudioOffloadEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAudioOffloadEnabled(enabled) }
    }

    fun setDropLateFrames(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDropLateFrames(enabled) }
    }

    fun setAutoReconnectRetries(retries: Int) {
        viewModelScope.launch { settingsStore.setAutoReconnectRetries(retries) }
    }

    fun setNetworkTimeoutSeconds(seconds: Int) {
        viewModelScope.launch { settingsStore.setNetworkTimeoutSeconds(seconds) }
    }

    fun setSubtitleTextScalePercent(percent: Int) {
        viewModelScope.launch { settingsStore.setSubtitleTextScalePercent(percent) }
    }

    fun setShowChannelLogos(show: Boolean) {
        viewModelScope.launch { settingsStore.setShowChannelLogos(show) }
    }

    fun setShowChannelNumbers(show: Boolean) {
        viewModelScope.launch { settingsStore.setShowChannelNumbers(show) }
    }

    fun setShowGroupCounts(show: Boolean) {
        viewModelScope.launch { settingsStore.setShowGroupCounts(show) }
    }

    fun setCompactChannelRows(compact: Boolean) {
        viewModelScope.launch { settingsStore.setCompactChannelRows(compact) }
    }

    fun setChannelSortOrder(order: ChannelSortOrder) {
        viewModelScope.launch {
            settingsStore.setChannelSortOrder(order)
            showToast("Sort: ${order.label}")
        }
    }

    fun cycleChannelSortOrder() {
        val entries = ChannelSortOrder.entries
        val currentIdx = entries.indexOf(_uiState.value.settings.channelSortOrder).coerceAtLeast(0)
        val next = entries[(currentIdx + 1) % entries.size]
        setChannelSortOrder(next)
    }

    fun setAutoPlayLastChannel(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoPlayLastChannel(enabled) }
    }

    fun setRememberLastGroup(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setRememberLastGroup(enabled) }
    }

    fun setAutoReconnectLive(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoReconnectLive(enabled) }
    }

    fun setOsdTimeoutSeconds(seconds: Int) {
        viewModelScope.launch { settingsStore.setOsdTimeoutSeconds(seconds) }
    }

    fun setNumericDialTimeoutMs(ms: Int) {
        viewModelScope.launch { settingsStore.setNumericDialTimeoutMs(ms) }
    }

    fun setRemoteKeyAction(slot: RemoteKeySlot, action: RemoteAction) {
        viewModelScope.launch {
            settingsStore.setRemoteKeyAction(slot, action)
            showToast("${slot.label} → ${action.label}")
        }
    }

    fun resetRemoteKeyMappings() {
        viewModelScope.launch {
            settingsStore.resetRemoteKeyMappings()
            showToast("Remote keys reset to defaults")
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearImageAndEpgCache() {
        viewModelScope.launch {
            val ctx: Context = getApplication()
            runCatching {
                val loader = Coil.imageLoader(ctx)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
                repository.clearAllEpg()
            }
            showToast("Image & EPG cache cleared")
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearAllWatchHistory()
            _uiState.update { it.copy(previousChannelId = -1L) }
            showToast("Watch history cleared")
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            settingsStore.resetAllSettings()
            didRunStartupCheck = false
            runStartupDeviceAnalysisIfNeeded()
            showToast("Settings reset & re-optimized")
        }
    }

    fun exportBackupToUri(uri: Uri, includeCredentials: Boolean) {
        viewModelScope.launch {
            runCatching {
                val playlists = repository.getAllPlaylistsOnce()
                val json = BackupManager.encode(
                    settings = _uiState.value.settings,
                    playlists = playlists,
                    includeCredentials = includeCredentials
                )
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Could not open backup destination.")
                }
            }.onSuccess {
                showToast(
                    if (includeCredentials) "Full backup exported"
                    else "Backup exported (passwords omitted)"
                )
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = "Backup failed: ${err.message}") }
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncStatusText = "Restoring backup…", errorMessage = null) }
            runCatching {
                val json = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalStateException("Could not read selected backup file.")
                }
                val parsed = BackupManager.decode(json)
                settingsStore.applyFullSettings(parsed.settings)
                var restoredCount = 0
                for (pl in parsed.playlists) {
                    runCatching {
                        when (pl.sourceType) {
                            PlaylistSourceType.M3U_URL.name ->
                                repository.addM3uUrlPlaylist(pl.name, pl.m3uUrl, pl.epgUrl)
                            PlaylistSourceType.XTREAM.name ->
                                repository.addXtreamPlaylist(
                                    name = pl.name,
                                    rawServerUrl = pl.serverUrl,
                                    username = pl.username,
                                    password = pl.password,
                                    customEpgUrl = pl.epgUrl
                                )
                            else -> null
                        }
                    }.onSuccess { if (it != null) restoredCount++ }
                }
                Triple(restoredCount, parsed.skippedInvalidPlaylists, parsed.settings.themeStyle)
            }.onSuccess { (count, skipped, _) ->
                _uiState.update { it.copy(isSyncing = false, syncStatusText = null) }
                val note = if (skipped > 0) " ($skipped skipped — missing creds/URL)" else ""
                showToast("Restored settings & $count playlist(s)$note")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = null,
                        errorMessage = "Restore failed: ${err.message}"
                    )
                }
            }
        }
    }

    fun toggleMute() {
        val muted = playerController.toggleMute()
        showToast(if (muted) "Muted" else "Unmuted")
    }

    fun setXtreamStreamFormat(format: XtreamStreamFormat) {
        viewModelScope.launch {
            settingsStore.setXtreamStreamFormat(format)
            _uiState.value.activePlaylist?.let { active ->
                repository.rebuildXtreamUrlsForFormat(active.id, format)
            }
            showToast("Xtream format set to ${format.label}")
        }
    }

    fun setCustomUserAgent(userAgent: String) {
        viewModelScope.launch {
            settingsStore.setCustomUserAgent(userAgent)
            showToast("User-Agent updated")
        }
    }

    fun selectAudioTrack(option: TrackOption) {
        playerController.selectAudioTrack(option)
        showToast("Audio: ${option.label}")
    }

    fun selectSubtitleTrack(option: TrackOption?) {
        playerController.selectSubtitleTrack(option)
        showToast("Subtitles: ${option?.label ?: "Off"}")
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _uiState.update { it.copy(sleepTimerMinutesLeft = null) }
            showToast("Sleep timer off")
            return
        }
        _uiState.update { it.copy(sleepTimerMinutesLeft = minutes) }
        showToast("Sleep timer set for $minutes min")
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining--
                _uiState.update { it.copy(sleepTimerMinutesLeft = remaining.takeIf { r -> r > 0 }) }
            }
            playerController.pauseForBackground()
            showToast("Sleep timer ended — playback paused")
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
        toastAutoClearJob?.cancel()
        toastAutoClearJob = viewModelScope.launch {
            delay(3_200L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        playerController.release()
    }

    private data class DataSnapshot(
        val playlists: List<PlaylistEntity>,
        val active: PlaylistEntity?,
        val liveChannels: List<ChannelEntity>,
        val movies: List<ChannelEntity>,
        val epgList: List<EpgProgramEntity>
    )
}
