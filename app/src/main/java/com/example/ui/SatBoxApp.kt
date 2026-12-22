package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.R
import com.example.data.local.ReceiverThemeStyle
import com.example.ui.components.DesignPickerOverlay
import com.example.ui.components.ReceiverFocusableCard
import com.example.ui.components.ReceiverInfoBannerOverlay
import com.example.ui.components.ReceiverVideoSurface
import com.example.ui.components.SiptvChannelListOverlay
import com.example.ui.components.TrackAndDisplayOverlay
import com.example.ui.screens.AboutAndSupportScreen
import com.example.ui.screens.MagTvBoxScreen
import com.example.ui.screens.MoviesScreen
import com.example.ui.screens.MyTvOnline3Screen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SourcesAndSetupScreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReceiverVisualSpec
import com.example.ui.theme.SatBoxTheme

@Composable
fun SatBoxApp(
    viewModel: SatBoxViewModel,
    isInPictureInPictureMode: Boolean = false
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val telemetry by viewModel.playerTelemetry.collectAsStateWithLifecycle()
    val exoPlayer by viewModel.playerController.exoPlayerFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current

    // Respect Keep Screen On preference
    DisposableEffect(view, state.settings.keepScreenOn) {
        view.keepScreenOn = state.settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    // Dynamically tune Coil memory & disk cache for slower / low-RAM devices
    LaunchedEffect(state.settings.imageCacheLimitMb, state.settings.optimizeLogosLowRam) {
        val cacheBytes = state.settings.imageCacheLimitMb.coerceIn(16, 256).toLong() * 1024L * 1024L
        val loader = ImageLoader.Builder(context.applicationContext)
            .memoryCache {
                MemoryCache.Builder(context.applicationContext)
                    .maxSizePercent(if (state.settings.optimizeLogosLowRam) 0.12 else 0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.applicationContext.cacheDir.resolve("satbox_image_cache"))
                    .maxSizeBytes(cacheBytes)
                    .build()
            }
            .allowRgb565(state.settings.optimizeLogosLowRam)
            .crossfade(!state.settings.isLiteVisualsActive)
            .build()
        Coil.setImageLoader(loader)
    }

    SatBoxTheme(
        themeStyle = state.settings.themeStyle,
        themePalette = state.settings.themePalette,
        deviceScreenMode = state.settings.deviceScreenMode,
        uiScalePercent = state.settings.uiScalePercent,
        fontScalePercent = state.settings.fontScalePercent,
        isLiteVisuals = state.settings.isLiteVisualsActive
    ) {
        val visualSpec = LocalReceiverVisualSpec.current
        val overscanDp = state.settings.tvOverscanMarginDp.dp
        val fastMode = state.settings.isLiteVisualsActive
        val primaryHomeScreen = if (state.settings.themeStyle.isPersistentDashboard) {
            ReceiverScreen.HUB_HOME
        } else {
            ReceiverScreen.LIVE_TV
        }

        // Proper BackHandler stack for all overlays and sub-screens
        BackHandler(enabled = state.isDesignPickerOpen) {
            viewModel.toggleDesignPicker(false)
        }
        BackHandler(enabled = state.isTrackSheetOpen && !state.isDesignPickerOpen) {
            viewModel.toggleTrackSheet(false)
        }
        BackHandler(enabled = state.isChannelListOpen && !state.isTrackSheetOpen && !state.isDesignPickerOpen) {
            viewModel.toggleChannelList(false)
        }
        BackHandler(enabled = state.selectedMovieForDetails != null && !state.isDesignPickerOpen) {
            viewModel.openMovieDetails(null)
        }
        BackHandler(
            enabled = state.currentScreen != primaryHomeScreen &&
                state.selectedMovieForDetails == null &&
                !state.isTrackSheetOpen &&
                !state.isChannelListOpen &&
                !state.isDesignPickerOpen &&
                (state.hasPlaylists || state.currentScreen == ReceiverScreen.SETTINGS || state.currentScreen == ReceiverScreen.ABOUT)
        ) {
            viewModel.navigateTo(if (state.hasPlaylists) primaryHomeScreen else ReceiverScreen.SOURCES)
        }

        val overlayFadeIn: EnterTransition = if (fastMode) EnterTransition.None else fadeIn()
        val overlayFadeOut: ExitTransition = if (fastMode) ExitTransition.None else fadeOut()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val contentModifier = if (state.currentScreen == ReceiverScreen.LIVE_TV) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(overscanDp)
            }

            Box(modifier = contentModifier) {
                if (!state.hasPlaylists && state.currentScreen != ReceiverScreen.SETTINGS && state.currentScreen != ReceiverScreen.ABOUT) {
                    SourcesAndSetupScreen(
                        playlists = state.playlists,
                        currentThemeStyle = state.settings.themeStyle,
                        currentScreenMode = state.settings.deviceScreenMode,
                        isSyncing = state.isSyncing,
                        syncStatusText = state.syncStatusText,
                        canNavigateBack = false,
                        onBack = {},
                        onOpenDesignPicker = { viewModel.toggleDesignPicker(true) },
                        onOpenSettings = { viewModel.navigateTo(ReceiverScreen.SETTINGS) },
                        onOpenAbout = { viewModel.navigateTo(ReceiverScreen.ABOUT) },
                        onSelectScreenMode = viewModel::setDeviceScreenMode,
                        onLoadDemoPlaylist = viewModel::loadDemoPlaylist,
                        onAddM3uUrl = viewModel::addM3uUrl,
                        onAddXtream = viewModel::addXtreamAccount,
                        onImportLocalM3u = viewModel::importLocalM3u,
                        onSelectPlaylist = viewModel::switchPlaylist,
                        onRefreshPlaylist = viewModel::refreshPlaylist,
                        onDeletePlaylist = viewModel::deletePlaylist
                    )
                } else {
                    when (state.currentScreen) {
                        ReceiverScreen.HUB_HOME -> {
                            if (state.settings.themeStyle == ReceiverThemeStyle.MAG_TV_BOX) {
                                MagTvBoxScreen(
                                    state = state,
                                    exoPlayer = exoPlayer,
                                    telemetry = telemetry,
                                    onAttachNativeSurface = { viewModel.playerController.attachNativeSurface(it) },
                                    onRelaunchExternal = { viewModel.playerController.relaunchExternalPlayer() },
                                    onRetryStream = { viewModel.playerController.retry() },
                                    onSelectGroup = viewModel::selectLiveGroup,
                                    onSearchChange = viewModel::updateLiveSearch,
                                    onTuneChannelPreview = { channel ->
                                        viewModel.tuneChannel(
                                            channel = channel,
                                            closeChannelList = true,
                                            stayOnCurrentScreen = true
                                        )
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onCycleSort = viewModel::cycleChannelSortOrder,
                                    onEnterFullscreenLive = { viewModel.navigateTo(ReceiverScreen.LIVE_TV) },
                                    onNavigate = viewModel::navigateTo,
                                    onOpenDesignPicker = { viewModel.toggleDesignPicker(true) },
                                    onOpenTrackSheet = { viewModel.toggleTrackSheet(true) }
                                )
                            } else {
                                MyTvOnline3Screen(
                                    state = state,
                                    exoPlayer = exoPlayer,
                                    telemetry = telemetry,
                                    onAttachNativeSurface = { viewModel.playerController.attachNativeSurface(it) },
                                    onRelaunchExternal = { viewModel.playerController.relaunchExternalPlayer() },
                                    onRetryStream = { viewModel.playerController.retry() },
                                    onSelectGroup = viewModel::selectLiveGroup,
                                    onSearchChange = viewModel::updateLiveSearch,
                                    onTuneChannelPreview = { channel ->
                                        viewModel.tuneChannel(
                                            channel = channel,
                                            closeChannelList = true,
                                            stayOnCurrentScreen = true
                                        )
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onEnterFullscreenLive = { viewModel.navigateTo(ReceiverScreen.LIVE_TV) },
                                    onNavigate = viewModel::navigateTo,
                                    onOpenDesignPicker = { viewModel.toggleDesignPicker(true) },
                                    onOpenTrackSheet = { viewModel.toggleTrackSheet(true) }
                                )
                            }
                        }

                        ReceiverScreen.LIVE_TV -> {
                            LiveTvReceiverStage(
                                state = state,
                                exoPlayer = exoPlayer,
                                telemetry = telemetry,
                                viewModel = viewModel,
                                isInPictureInPictureMode = isInPictureInPictureMode
                            )
                        }

                        ReceiverScreen.MOVIES -> {
                            MoviesScreen(
                                groups = state.movieGroups,
                                selectedGroup = state.selectedMovieGroup,
                                movies = state.filteredMovies,
                                searchQuery = state.movieSearchQuery,
                                selectedMovieForDetails = state.selectedMovieForDetails,
                                onSelectGroup = viewModel::selectMovieGroup,
                                onSearchChange = viewModel::updateMovieSearch,
                                onMovieClick = viewModel::openMovieDetails,
                                onPlayMovie = viewModel::playMovie,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDismissDetails = { viewModel.openMovieDetails(null) },
                                onBackToLive = { viewModel.navigateTo(primaryHomeScreen) }
                            )
                        }

                        ReceiverScreen.SOURCES -> {
                            SourcesAndSetupScreen(
                                playlists = state.playlists,
                                currentThemeStyle = state.settings.themeStyle,
                                currentScreenMode = state.settings.deviceScreenMode,
                                isSyncing = state.isSyncing,
                                syncStatusText = state.syncStatusText,
                                canNavigateBack = state.hasPlaylists,
                                onBack = { viewModel.navigateTo(primaryHomeScreen) },
                                onOpenDesignPicker = { viewModel.toggleDesignPicker(true) },
                                onOpenSettings = { viewModel.navigateTo(ReceiverScreen.SETTINGS) },
                                onOpenAbout = { viewModel.navigateTo(ReceiverScreen.ABOUT) },
                                onSelectScreenMode = viewModel::setDeviceScreenMode,
                                onLoadDemoPlaylist = viewModel::loadDemoPlaylist,
                                onAddM3uUrl = viewModel::addM3uUrl,
                                onAddXtream = viewModel::addXtreamAccount,
                                onImportLocalM3u = viewModel::importLocalM3u,
                                onSelectPlaylist = viewModel::switchPlaylist,
                                onRefreshPlaylist = viewModel::refreshPlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist
                            )
                        }

                        ReceiverScreen.SETTINGS -> {
                            SettingsScreen(
                                settings = state.settings,
                                activePlaylist = state.activePlaylist,
                                deviceReport = state.deviceReport,
                                isSyncing = state.isSyncing,
                                onSetThemeStyle = viewModel::setThemeStyle,
                                onSetThemePalette = viewModel::setThemePalette,
                                onSetDeviceScreenMode = viewModel::setDeviceScreenMode,
                                onApplyDpiPreset = viewModel::applyDpiPreset,
                                onSetUiScalePercent = viewModel::setUiScalePercent,
                                onSetFontScalePercent = viewModel::setFontScalePercent,
                                onSetTvOverscanDp = viewModel::setTvOverscanMarginDp,
                                onSetKeepScreenOn = viewModel::setKeepScreenOn,
                                onSetClock24Hour = viewModel::setClock24Hour,
                                onSetShowSignalTelemetry = viewModel::setShowSignalTelemetry,
                                onReAnalyzeAndOptimize = viewModel::runDeviceAnalysisAndOptimize,
                                onSetPerformanceMode = viewModel::setPerformanceMode,
                                onSetReduceAnimations = viewModel::setReduceAnimations,
                                onSetImageCacheLimitMb = viewModel::setImageCacheLimitMb,
                                onSetOptimizeLogosLowRam = viewModel::setOptimizeLogosLowRam,
                                onSetPlayerEngine = viewModel::setPlayerEngine,
                                onSetBufferPreset = viewModel::setBufferPreset,
                                onSetCustomBuffers = viewModel::setCustomBuffers,
                                onSetPrioritizeTime = viewModel::setPrioritizeTimeOverSize,
                                onSetDecoderPriority = viewModel::setDecoderPriority,
                                onSetAudioOffload = viewModel::setAudioOffloadEnabled,
                                onSetDropLateFrames = viewModel::setDropLateFrames,
                                onSetAutoReconnect = viewModel::setAutoReconnectLive,
                                onSetAutoReconnectRetries = viewModel::setAutoReconnectRetries,
                                onSetNetworkTimeout = viewModel::setNetworkTimeoutSeconds,
                                onSetSubtitleScale = viewModel::setSubtitleTextScalePercent,
                                onSetEpgEnabled = viewModel::setEpgEnabled,
                                onSaveAndSyncEpgUrl = viewModel::updateActivePlaylistEpgUrlAndSync,
                                onSyncEpgNow = viewModel::syncActiveEpg,
                                onSetChannelSortOrder = viewModel::setChannelSortOrder,
                                onSetShowLogos = viewModel::setShowChannelLogos,
                                onSetShowNumbers = viewModel::setShowChannelNumbers,
                                onSetShowGroupCounts = viewModel::setShowGroupCounts,
                                onSetCompactRows = viewModel::setCompactChannelRows,
                                onSetAutoPlayLast = viewModel::setAutoPlayLastChannel,
                                onSetRememberLastGroup = viewModel::setRememberLastGroup,
                                onSetOsdTimeout = viewModel::setOsdTimeoutSeconds,
                                onSetDialTimeoutMs = viewModel::setNumericDialTimeoutMs,
                                onSetAspectRatio = viewModel::setAspectRatio,
                                onSetXtreamFormat = viewModel::setXtreamStreamFormat,
                                onSaveUserAgent = viewModel::setCustomUserAgent,
                                onSetRemoteKeyAction = viewModel::setRemoteKeyAction,
                                onResetRemoteKeys = viewModel::resetRemoteKeyMappings,
                                onExportBackupToUri = viewModel::exportBackupToUri,
                                onImportBackupFromUri = viewModel::importBackupFromUri,
                                onClearCache = viewModel::clearImageAndEpgCache,
                                onClearWatchHistory = viewModel::clearWatchHistory,
                                onResetAllSettings = viewModel::resetAllSettings,
                                onOpenAbout = { viewModel.navigateTo(ReceiverScreen.ABOUT) },
                                onBack = {
                                    viewModel.navigateTo(
                                        if (state.hasPlaylists) primaryHomeScreen else ReceiverScreen.SOURCES
                                    )
                                }
                            )
                        }

                        ReceiverScreen.ABOUT -> {
                            AboutAndSupportScreen(
                                activePlaylist = state.activePlaylist,
                                settings = state.settings,
                                deviceReport = state.deviceReport,
                                onBack = {
                                    viewModel.navigateTo(
                                        if (state.hasPlaylists) primaryHomeScreen else ReceiverScreen.SOURCES
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Player Engine, Receiver Design, Audio, Subtitles, Aspect Ratio & Sleep Timer Modal
            AnimatedVisibility(
                visible = state.isTrackSheetOpen && !isInPictureInPictureMode,
                enter = overlayFadeIn,
                exit = overlayFadeOut
            ) {
                TrackAndDisplayOverlay(
                    telemetry = telemetry,
                    currentThemeStyle = state.settings.themeStyle,
                    currentPlayerEngine = state.settings.playerEngine,
                    currentAspectRatio = state.settings.aspectRatio,
                    isMovie = state.currentChannel?.isMovie == true,
                    sleepTimerMinutesLeft = state.sleepTimerMinutesLeft,
                    onSelectThemeStyle = viewModel::setThemeStyle,
                    onSelectPlayerEngine = viewModel::setPlayerEngine,
                    onSelectAudio = viewModel::selectAudioTrack,
                    onSelectSubtitle = viewModel::selectSubtitleTrack,
                    onSelectAspectRatio = viewModel::setAspectRatio,
                    onSelectSpeed = { viewModel.playerController.setPlaybackSpeed(it) },
                    onSelectSleepTimer = viewModel::setSleepTimer,
                    onClose = { viewModel.toggleTrackSheet(false) }
                )
            }

            // Design Studio (5 Clean Layouts + 8 Curated Themes)
            AnimatedVisibility(
                visible = state.isDesignPickerOpen && !isInPictureInPictureMode,
                enter = overlayFadeIn,
                exit = overlayFadeOut
            ) {
                DesignPickerOverlay(
                    currentStyle = state.settings.themeStyle,
                    currentPalette = state.settings.themePalette,
                    onSelectStyle = { viewModel.setThemeStyle(it, applyDefaultPalette = true) },
                    onSelectPalette = viewModel::setThemePalette,
                    onClose = { viewModel.toggleDesignPicker(false) }
                )
            }

            // Numeric LED Dial Indicator
            if (state.numericDialBuffer.isNotEmpty() && !isInPictureInPictureMode) {
                val dialShape = RoundedCornerShape(visualSpec.panelCornerRadius)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(20.dp + overscanDp)
                        .clip(dialShape)
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
                        .border(2.dp, MaterialTheme.colorScheme.primary, dialShape)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .testTag("numeric_dial_badge")
                ) {
                    val prefix = if (visualSpec.channelPrefix.isNotEmpty()) visualSpec.channelPrefix else "CH "
                    Text(
                        text = "$prefix${state.numericDialBuffer.padStart(3, '-')}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Transient Receiver Status Toast
            AnimatedVisibility(
                visible = state.toastMessage != null && !isInPictureInPictureMode,
                enter = overlayFadeIn,
                exit = overlayFadeOut,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp)
            ) {
                state.toastMessage?.let { msg ->
                    val toastShape = RoundedCornerShape(visualSpec.rowCornerRadius)
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(toastShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                            .border(
                                visualSpec.osdBorderWidth,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                toastShape
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // Global Error Banner
            AnimatedVisibility(
                visible = state.errorMessage != null && !isInPictureInPictureMode,
                enter = overlayFadeIn,
                exit = overlayFadeOut,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp)
            ) {
                state.errorMessage?.let { err ->
                    val errShape = RoundedCornerShape(visualSpec.panelCornerRadius)
                    Row(
                        modifier = Modifier
                            .clip(errShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.error, errShape)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IconButton(onClick = viewModel::dismissError) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTvReceiverStage(
    state: SatBoxUiState,
    exoPlayer: androidx.media3.exoplayer.ExoPlayer,
    telemetry: com.example.player.PlayerTelemetry,
    viewModel: SatBoxViewModel,
    isInPictureInPictureMode: Boolean
) {
    val tapInteraction = remember { MutableInteractionSource() }
    val useFadeOverlay = state.settings.themeStyle == ReceiverThemeStyle.CLASSIC_FLOATING_OSD ||
        state.settings.themeStyle == ReceiverThemeStyle.HORIZON_GUIDE
    val fastMode = state.settings.isLiteVisualsActive
    val overscanDp = state.settings.tvOverscanMarginDp.dp

    Box(modifier = Modifier.fillMaxSize()) {
        ReceiverVideoSurface(
            exoPlayer = exoPlayer,
            telemetry = telemetry,
            aspectRatioMode = state.settings.aspectRatio,
            channelName = state.currentChannel?.name,
            onAttachNativeSurface = { viewModel.playerController.attachNativeSurface(it) },
            onRelaunchExternal = { viewModel.playerController.relaunchExternalPlayer() },
            onRetry = { viewModel.playerController.retry() },
            onOpenChannelList = { viewModel.toggleChannelList(true) },
            onSwitchPlayerEngine = { viewModel.toggleTrackSheet(true) },
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = tapInteraction,
                    indication = null,
                    onClick = {
                        if (!state.isControlsLocked && !state.isChannelListOpen && !state.isTrackSheetOpen && !state.isDesignPickerOpen) {
                            viewModel.toggleInfoBanner()
                        }
                    }
                )
        )

        if (isInPictureInPictureMode) return

        Box(modifier = Modifier.fillMaxSize().padding(overscanDp)) {
            if (state.isControlsLocked) {
                ReceiverFocusableCard(
                    onClick = viewModel::toggleControlsLock,
                    shape = RoundedCornerShape(LocalReceiverVisualSpec.current.rowCornerRadius),
                    unfocusedBackground = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp)
                        .testTag("unlock_controls_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = "Unlock controls",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Unlock",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = state.isInfoBannerVisible &&
                    !state.isChannelListOpen &&
                    !state.isTrackSheetOpen &&
                    !state.isDesignPickerOpen &&
                    !state.isControlsLocked,
                enter = if (fastMode) EnterTransition.None else fadeIn(),
                exit = if (fastMode) ExitTransition.None else fadeOut()
            ) {
                val current = state.currentChannel
                val nowNext = if (state.settings.epgEnabled && current != null && current.tvgId.isNotBlank()) {
                    state.epgMap[current.tvgId.lowercase()]
                } else {
                    null
                }
                ReceiverInfoBannerOverlay(
                    channel = current,
                    playlistName = state.activePlaylist?.name.orEmpty(),
                    telemetry = telemetry,
                    settings = state.settings,
                    nowNextEpg = nowNext,
                    sleepTimerMinutesLeft = state.sleepTimerMinutesLeft,
                    onOpenChannelList = { viewModel.toggleChannelList(true) },
                    onZapPrevious = { viewModel.zapChannel(-1) },
                    onZapNext = { viewModel.zapChannel(1) },
                    onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                    onSeekTo = { viewModel.playerController.seekTo(it) },
                    onSeekBy = { viewModel.playerController.seekBy(it) },
                    onToggleFavorite = { current?.let(viewModel::toggleFavorite) },
                    onOpenTracks = { viewModel.toggleTrackSheet(true) },
                    onCycleAspectRatio = viewModel::cycleAspectRatio,
                    onLockControls = viewModel::toggleControlsLock,
                    onOpenDesignPicker = { viewModel.toggleDesignPicker(true) },
                    onNavigate = viewModel::navigateTo
                )
            }

            AnimatedVisibility(
                visible = state.isChannelListOpen && !state.isControlsLocked,
                enter = when {
                    fastMode -> EnterTransition.None
                    useFadeOverlay -> fadeIn()
                    else -> slideInHorizontally(initialOffsetX = { -it / 2 }) + fadeIn()
                },
                exit = when {
                    fastMode -> ExitTransition.None
                    useFadeOverlay -> fadeOut()
                    else -> slideOutHorizontally(targetOffsetX = { -it / 2 }) + fadeOut()
                }
            ) {
                SiptvChannelListOverlay(
                    groups = state.liveGroups,
                    selectedGroup = state.selectedLiveGroup,
                    channels = state.filteredLiveChannels,
                    currentChannel = state.currentChannel,
                    searchQuery = state.liveSearchQuery,
                    settings = state.settings,
                    epgMap = state.epgMap,
                    onSelectGroup = viewModel::selectLiveGroup,
                    onCycleGroup = viewModel::cycleLiveGroup,
                    onSearchChange = viewModel::updateLiveSearch,
                    onChannelClick = { clicked ->
                        if (clicked.id == state.currentChannel?.id) {
                            viewModel.toggleChannelList(false)
                        } else {
                            viewModel.tuneChannel(clicked, closeChannelList = true)
                        }
                    },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onToggleEpg = { viewModel.setEpgEnabled(!state.settings.epgEnabled) },
                    onCycleSort = viewModel::cycleChannelSortOrder,
                    onOpenInfo = {
                        viewModel.toggleChannelList(false)
                        viewModel.showInfoBannerTemporarily()
                    },
                    onOpenHubHome = {
                        viewModel.toggleChannelList(false)
                        viewModel.navigateTo(ReceiverScreen.HUB_HOME)
                    },
                    onClose = { viewModel.toggleChannelList(false) },
                    groupCounts = state.liveGroupCounts
                )
            }
        }
    }
}
