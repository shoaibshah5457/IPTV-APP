package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.device.DeviceAnalysisReport
import com.example.data.local.AspectRatioMode
import com.example.data.local.BufferPreset
import com.example.data.local.ChannelSortOrder
import com.example.data.local.DecoderPriority
import com.example.data.local.DeviceScreenMode
import com.example.data.local.DpiPreset
import com.example.data.local.LayoutCategory
import com.example.data.local.PerformanceMode
import com.example.data.local.PlayerEngineType
import com.example.data.local.PlaylistEntity
import com.example.data.local.ReceiverSettings
import com.example.data.local.ReceiverThemeStyle
import com.example.data.local.RemoteAction
import com.example.data.local.RemoteKeySlot
import com.example.data.local.ThemeCategory
import com.example.data.local.ThemePaletteId
import com.example.data.local.XtreamStreamFormat
import com.example.ui.components.DesignLayoutPreviewCard
import com.example.ui.components.ReceiverFocusableCard
import com.example.ui.components.ThemePaletteSwatchCard

private enum class SettingsTab(val label: String) {
    ALL("All"),
    SPEED("Analyzer & Speed"),
    APPEARANCE("5 Layouts & 8 Themes"),
    DPI("DPI & Display"),
    PLAYER("Player & Buffers"),
    CHANNELS("Channels & Remote"),
    EPG("EPG"),
    BACKUP("Backup & Storage")
}

@Composable
fun SettingsScreen(
    settings: ReceiverSettings,
    activePlaylist: PlaylistEntity?,
    deviceReport: DeviceAnalysisReport?,
    isSyncing: Boolean,
    onSetThemeStyle: (ReceiverThemeStyle) -> Unit,
    onSetThemePalette: (ThemePaletteId) -> Unit,
    onSetDeviceScreenMode: (DeviceScreenMode) -> Unit,
    onApplyDpiPreset: (DpiPreset) -> Unit,
    onSetUiScalePercent: (Int) -> Unit,
    onSetFontScalePercent: (Int) -> Unit,
    onSetTvOverscanDp: (Int) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetClock24Hour: (Boolean) -> Unit,
    onSetShowSignalTelemetry: (Boolean) -> Unit,
    onReAnalyzeAndOptimize: () -> Unit,
    onSetPerformanceMode: (PerformanceMode) -> Unit,
    onSetReduceAnimations: (Boolean) -> Unit,
    onSetImageCacheLimitMb: (Int) -> Unit,
    onSetOptimizeLogosLowRam: (Boolean) -> Unit,
    onSetPlayerEngine: (PlayerEngineType) -> Unit,
    onSetBufferPreset: (BufferPreset) -> Unit,
    onSetCustomBuffers: (minMs: Int, maxMs: Int, startMs: Int, rebufferMs: Int) -> Unit,
    onSetPrioritizeTime: (Boolean) -> Unit,
    onSetDecoderPriority: (DecoderPriority) -> Unit,
    onSetAudioOffload: (Boolean) -> Unit,
    onSetDropLateFrames: (Boolean) -> Unit,
    onSetAutoReconnect: (Boolean) -> Unit,
    onSetAutoReconnectRetries: (Int) -> Unit,
    onSetNetworkTimeout: (Int) -> Unit,
    onSetSubtitleScale: (Int) -> Unit,
    onSetEpgEnabled: (Boolean) -> Unit,
    onSaveAndSyncEpgUrl: (String) -> Unit,
    onSyncEpgNow: () -> Unit,
    onSetChannelSortOrder: (ChannelSortOrder) -> Unit,
    onSetShowLogos: (Boolean) -> Unit,
    onSetShowNumbers: (Boolean) -> Unit,
    onSetShowGroupCounts: (Boolean) -> Unit,
    onSetCompactRows: (Boolean) -> Unit,
    onSetAutoPlayLast: (Boolean) -> Unit,
    onSetRememberLastGroup: (Boolean) -> Unit,
    onSetOsdTimeout: (Int) -> Unit,
    onSetDialTimeoutMs: (Int) -> Unit,
    onSetAspectRatio: (AspectRatioMode) -> Unit,
    onSetXtreamFormat: (XtreamStreamFormat) -> Unit,
    onSaveUserAgent: (String) -> Unit,
    onSetRemoteKeyAction: (RemoteKeySlot, RemoteAction) -> Unit,
    onResetRemoteKeys: () -> Unit,
    onExportBackupToUri: (Uri, Boolean) -> Unit,
    onImportBackupFromUri: (Uri) -> Unit,
    onClearCache: () -> Unit,
    onClearWatchHistory: () -> Unit,
    onResetAllSettings: () -> Unit,
    onOpenAbout: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(SettingsTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var layoutFilter by remember { mutableStateOf(LayoutCategory.ALL) }
    var themeFilter by remember { mutableStateOf(ThemeCategory.ALL) }
    var pendingIncludeCredentials by remember { mutableStateOf(false) }

    var epgUrlDraft by remember(activePlaylist?.id, activePlaylist?.epgUrl) {
        mutableStateOf(activePlaylist?.epgUrl.orEmpty())
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackupToUri(uri, pendingIncludeCredentials)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackupFromUri(uri)
        }
    }

    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean =
        q.isEmpty() || keywords.any { it.lowercase().contains(q) }

    val showSpeed = (activeTab == SettingsTab.ALL || activeTab == SettingsTab.SPEED) &&
        matches("device", "analyzer", "ram", "cpu", "speed", "lite", "performance", "animation", "cache", "logo", "slow")
    val showAppearance = (activeTab == SettingsTab.ALL || activeTab == SettingsTab.APPEARANCE) &&
        matches("theme", "design", "layout", "osd", "floating", "mytvonline", "mol3", "mag", "velvet", "horizon", "oled", "light", "color")
    val showDpi = (activeTab == SettingsTab.ALL || activeTab == SettingsTab.DPI) &&
        matches("dpi", "scale", "font", "size", "tv", "tablet", "phone", "screen", "overscan", "clock", "telemetry", "display", "margin")
    val showPlayer = (activeTab == SettingsTab.ALL || activeTab == SettingsTab.PLAYER) &&
        matches("player", "exo", "vlc", "mx", "buffer", "decoder", "hardware", "software", "audio", "offload", "frame", "reconnect", "timeout", "subtitle", "xtream", "aspect", "user agent")
    val showChannels = (activeTab == SettingsTab.ALL || activeTab == SettingsTab.CHANNELS) &&
        matches("channel", "sort", "order", "number", "logo", "group", "compact", "auto", "osd", "dial", "remote", "key", "remap", "dpad", "recall")
    val showEpg = (activeTab == SettingsTab.ALL || activeTab == SettingsTab.EPG) &&
        matches("epg", "guide", "xmltv", "program")
    val showBackup = (activeTab == SettingsTab.ALL || activeTab == SettingsTab.BACKUP) &&
        matches("backup", "restore", "export", "import", "json", "cache", "history", "reset", "storage", "password")

    val filteredLayouts = remember(layoutFilter, q) {
        ReceiverThemeStyle.entries.filter { s ->
            (layoutFilter == LayoutCategory.ALL || s.category == layoutFilter) &&
                (q.isEmpty() || s.displayName.lowercase().contains(q) || s.subtitle.lowercase().contains(q) || s.badge.lowercase().contains(q))
        }
    }

    val filteredThemes = remember(themeFilter, q) {
        ThemePaletteId.entries.filter { p ->
            (themeFilter == ThemeCategory.ALL || p.category == themeFilter) &&
                (q.isEmpty() || p.displayName.lowercase().contains(q) || p.subtitle.lowercase().contains(q) || p.category.label.lowercase().contains(q))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Receiver Settings",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "5 clean layouts • 8 themes • DPI • Optimizer • Buffers • Remote • Backup",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onOpenAbout,
                            modifier = Modifier.testTag("settings_open_about_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "About Shoaib Shah and feedback",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search settings, themes, buffer, DPI, remote…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            ReceiverFocusableCard(
                                onClick = { activeTab = tab },
                                isSelected = selected,
                                shape = CircleShape,
                                minHeight = 48.dp,
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.testTag("settings_tab_${tab.name}")
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (showSpeed) {
                item {
                    DeviceAnalyzerAndPerformanceSection(
                        settings = settings,
                        report = deviceReport,
                        onReAnalyzeAndOptimize = onReAnalyzeAndOptimize,
                        onSetPerformanceMode = onSetPerformanceMode,
                        onSetReduceAnimations = onSetReduceAnimations,
                        onSetImageCacheLimitMb = onSetImageCacheLimitMb,
                        onSetOptimizeLogosLowRam = onSetOptimizeLogosLowRam
                    )
                }
            }

            if (showAppearance) {
                item {
                    SettingsGroupCard(
                        title = "5 CLEAN LAYOUTS",
                        subtitle = "Choose Classic Floating OSD, MyTVOnline 3, MAG TV Box, Velvet Glass, or Horizon Guide."
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LayoutCategory.entries.forEach { cat ->
                                val selected = layoutFilter == cat
                                ReceiverFocusableCard(
                                    onClick = { layoutFilter = cat },
                                    isSelected = selected,
                                    shape = CircleShape,
                                    minHeight = 48.dp,
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.testTag("settings_layout_cat_${cat.name}")
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredLayouts.forEach { style ->
                                DesignLayoutPreviewCard(
                                    style = style,
                                    isSelected = settings.themeStyle == style,
                                    onClick = { onSetThemeStyle(style) }
                                )
                            }
                        }
                    }
                }
                item {
                    SettingsGroupCard(
                        title = "8 CURATED THEMES",
                        subtitle = "Pair any clean dark, OLED, lite, or daylight color theme with any layout."
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ThemeCategory.entries.forEach { cat ->
                                val selected = themeFilter == cat
                                ReceiverFocusableCard(
                                    onClick = { themeFilter = cat },
                                    isSelected = selected,
                                    shape = CircleShape,
                                    minHeight = 48.dp,
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredThemes.forEach { palette ->
                                ThemePaletteSwatchCard(
                                    palette = palette,
                                    isSelected = settings.themePalette == palette,
                                    onClick = { onSetThemePalette(palette) }
                                )
                            }
                        }
                    }
                }
            }

            if (showDpi) {
                item {
                    DpiAndDisplaySection(
                        settings = settings,
                        onSetDeviceScreenMode = onSetDeviceScreenMode,
                        onApplyDpiPreset = onApplyDpiPreset,
                        onSetUiScalePercent = onSetUiScalePercent,
                        onSetFontScalePercent = onSetFontScalePercent,
                        onSetTvOverscanDp = onSetTvOverscanDp,
                        onSetKeepScreenOn = onSetKeepScreenOn,
                        onSetClock24Hour = onSetClock24Hour,
                        onSetShowSignalTelemetry = onSetShowSignalTelemetry
                    )
                }
            }

            if (showPlayer) {
                item {
                    PlayerBufferAndDecoderSection(
                        settings = settings,
                        onSetPlayerEngine = onSetPlayerEngine,
                        onSetBufferPreset = onSetBufferPreset,
                        onSetCustomBuffers = onSetCustomBuffers,
                        onSetPrioritizeTime = onSetPrioritizeTime,
                        onSetDecoderPriority = onSetDecoderPriority,
                        onSetAudioOffload = onSetAudioOffload,
                        onSetDropLateFrames = onSetDropLateFrames,
                        onSetAutoReconnect = onSetAutoReconnect,
                        onSetAutoReconnectRetries = onSetAutoReconnectRetries,
                        onSetNetworkTimeout = onSetNetworkTimeout,
                        onSetSubtitleScale = onSetSubtitleScale,
                        onSetAspectRatio = onSetAspectRatio,
                        onSetXtreamFormat = onSetXtreamFormat,
                        onSaveUserAgent = onSaveUserAgent
                    )
                }
            }

            if (showChannels) {
                item {
                    ChannelListSortingAndRemoteSection(
                        settings = settings,
                        onSetChannelSortOrder = onSetChannelSortOrder,
                        onSetShowLogos = onSetShowLogos,
                        onSetShowNumbers = onSetShowNumbers,
                        onSetShowGroupCounts = onSetShowGroupCounts,
                        onSetCompactRows = onSetCompactRows,
                        onSetAutoPlayLast = onSetAutoPlayLast,
                        onSetRememberLastGroup = onSetRememberLastGroup,
                        onSetOsdTimeout = onSetOsdTimeout,
                        onSetDialTimeoutMs = onSetDialTimeoutMs,
                        onSetRemoteKeyAction = onSetRemoteKeyAction,
                        onResetRemoteKeys = onResetRemoteKeys
                    )
                }
            }

            if (showEpg) {
                item {
                    SettingsGroupCard(title = "TV GUIDE (EPG — OPTIONAL)") {
                        SettingToggleRow(
                            title = "Enable EPG (Program Guide)",
                            subtitle = if (settings.epgEnabled) {
                                "Enabled — showing Now & Next program titles in Info Bar and Channel List"
                            } else {
                                "Disabled (default) — clean minimal channel list with zero clutter"
                            },
                            checked = settings.epgEnabled,
                            onCheckedChange = onSetEpgEnabled,
                            testTag = "toggle_epg_switch"
                        )
                        if (settings.epgEnabled && activePlaylist != null) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                            OutlinedTextField(
                                value = epgUrlDraft,
                                onValueChange = { epgUrlDraft = it },
                                label = { Text("XMLTV EPG URL (.xml or .xml.gz)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("settings_epg_url_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onSaveAndSyncEpgUrl(epgUrlDraft) },
                                    enabled = !isSyncing && epgUrlDraft.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("save_sync_epg_button")
                                ) {
                                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save & Sync EPG")
                                }
                                if (activePlaylist.epgUrl.isNotBlank()) {
                                    ReceiverFocusableCard(
                                        onClick = onSyncEpgNow,
                                        shape = RoundedCornerShape(8.dp),
                                        minHeight = 48.dp,
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Refresh Now",
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showBackup) {
                item {
                    BackupAndStorageSection(
                        onExportBackup = { includeCreds ->
                            pendingIncludeCredentials = includeCreds
                            exportBackupLauncher.launch("lumatv_backup.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/*"))
                        },
                        onClearCache = onClearCache,
                        onClearWatchHistory = onClearWatchHistory,
                        onResetAllSettings = onResetAllSettings
                    )
                }
            }

            if (!showSpeed && !showAppearance && !showDpi && !showPlayer && !showChannels && !showEpg && !showBackup) {
                item {
                    SettingsGroupCard(title = "NO MATCHING SETTINGS") {
                        Text(
                            text = "No options matched \"$searchQuery\". Try searching for theme, DPI, buffer, remote, or backup.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                SettingsGroupCard(
                    title = "ABOUT & FEEDBACK",
                    subtitle = "Made by Shoaib Shah — send feedback, share optional stream diagnostics, or open the Developer Inbox."
                ) {
                    Button(
                        onClick = onOpenAbout,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_about_card_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Info, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open About & Feedback")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
