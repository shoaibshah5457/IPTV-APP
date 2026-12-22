package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.satBoxDataStore: DataStore<Preferences> by preferencesDataStore(name = "satbox_settings")

enum class LayoutCategory(val label: String) {
    ALL("All (5)"),
    CLASSIC("Classic & STB (2)"),
    MODERN("Modern Clean (3)")
}

enum class ReceiverThemeStyle(
    val displayName: String,
    val badge: String,
    val subtitle: String,
    val defaultPalette: ThemePaletteId,
    val category: LayoutCategory = LayoutCategory.MODERN
) {
    CLASSIC_FLOATING_OSD(
        displayName = "Classic Floating OSD",
        badge = "OSD BOX",
        subtitle = "Floating dark bordered box with group tab, gold programme line & remote keys",
        defaultPalette = ThemePaletteId.OSD_MIDNIGHT,
        category = LayoutCategory.CLASSIC
    ),
    MYTVONLINE_3(
        displayName = "MyTVOnline 3",
        badge = "MOL3 PRO",
        subtitle = "Dark obsidian sidebar, crisp channel list & live PiP video preview pane",
        defaultPalette = ThemePaletteId.MOL3_OBSIDIAN,
        category = LayoutCategory.MODERN
    ),
    MAG_TV_BOX(
        displayName = "MAG TV Box",
        badge = "MAG STB",
        subtitle = "Classic set-top box portal with cobalt bar, live preview, EPG & 4 color keys",
        defaultPalette = ThemePaletteId.MAG_PORTAL_BLUE,
        category = LayoutCategory.CLASSIC
    ),
    VELVET_GLASS(
        displayName = "Velvet Glass",
        badge = "CLEAN PICK",
        subtitle = "Airy smoked-glass side drawer, floating minimal pill HUD & zero clutter",
        defaultPalette = ThemePaletteId.VELVET_SMOKE,
        category = LayoutCategory.MODERN
    ),
    HORIZON_GUIDE(
        displayName = "Horizon Guide",
        badge = "GUIDE PICK",
        subtitle = "Clean full-width modern TV guide with top category bar & live progress cards",
        defaultPalette = ThemePaletteId.HORIZON_SLATE,
        category = LayoutCategory.MODERN
    );

    val isPersistentDashboard: Boolean
        get() = this == MYTVONLINE_3 || this == MAG_TV_BOX

    companion object {
        fun fromStored(name: String?): ReceiverThemeStyle = when (name) {
            "CLASSIC_FLOATING_OSD" -> CLASSIC_FLOATING_OSD
            "MYTVONLINE_3" -> MYTVONLINE_3
            "MAG_TV_BOX" -> MAG_TV_BOX
            "VELVET_GLASS" -> VELVET_GLASS
            "HORIZON_GUIDE" -> HORIZON_GUIDE
            else -> CLASSIC_FLOATING_OSD
        }
    }
}

enum class ThemeCategory(val label: String) {
    ALL("All (8)"),
    DARK("Dark & Clean"),
    SPECIAL("OLED / Fast / Light")
}

/**
 * 8 clean, curated color themes designed to pair effortlessly with any of the 5 layouts.
 */
enum class ThemePaletteId(
    val displayName: String,
    val category: ThemeCategory,
    val subtitle: String,
    val isLight: Boolean = false,
    val isUltraLite: Boolean = false
) {
    OSD_MIDNIGHT("OSD Midnight", ThemeCategory.DARK, "Classic floating box navy charcoal & warm gold programme text"),
    MOL3_OBSIDIAN("MOL3 Obsidian", ThemeCategory.DARK, "Sleek Formuler carbon dark with crisp electric sky-blue"),
    MAG_PORTAL_BLUE("MAG Portal Blue", ThemeCategory.DARK, "Authentic Infomir cobalt blue with azure & gold highlights"),
    VELVET_SMOKE("Velvet Smoke", ThemeCategory.DARK, "Refined cinema graphite with crisp white & frosted ice-blue"),
    HORIZON_SLATE("Horizon Slate", ThemeCategory.DARK, "Clean charcoal slate with vivid teal & warm broadcast amber"),
    PURE_OLED("Pure OLED Black", ThemeCategory.SPECIAL, "True #000000 pitch black for zero glare & OLED contrast"),
    ULTRA_LITE_FLAT("Ultra-Lite Fast", ThemeCategory.SPECIAL, "Flat zero-glow skin tuned for older slow Android TV boxes", isUltraLite = true),
    CLEAN_DAYLIGHT("Clean Daylight", ThemeCategory.SPECIAL, "Bright minimalist light surface for sunny daytime rooms", isLight = true);

    companion object {
        fun fromStored(name: String?, fallback: ThemePaletteId = OSD_MIDNIGHT): ThemePaletteId =
            entries.firstOrNull { it.name == name } ?: fallback
    }
}

enum class PerformanceMode(val displayName: String, val subtitle: String) {
    AUTO("Auto (Recommended)", "Follows hardware analyzer profile for your device"),
    ULTRA_LITE("Ultra-Lite (Fastest)", "No animations, minimal RAM cache & flat UI for old boxes"),
    BALANCED("Balanced", "Smooth scrolling with sensible memory & battery usage"),
    HIGH_QUALITY("High Quality", "Full animations, rich artwork cache & generous buffering");

    companion object {
        fun fromStored(name: String?): PerformanceMode =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}

enum class BufferPreset(
    val displayName: String,
    val subtitle: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val playbackStartMs: Int,
    val rebufferMs: Int
) {
    ULTRA_LOW("Ultra-Low Latency", "Instant zap, minimal RAM (best for fast fiber)", 4_000, 14_000, 800, 1_500),
    FAST_ZAP("Fast Zap (Lite)", "Quick channel switching for slower TV boxes", 6_000, 22_000, 1_000, 2_000),
    BALANCED("Balanced", "Default blend of zap speed and stability", 10_000, 45_000, 1_500, 3_000),
    STABLE("Stable Live", "Extra buffer headroom for Wi-Fi streams", 18_000, 65_000, 3_000, 5_000),
    HIGH_BUFFER("High Buffer (Anti-Freeze)", "Maximum buffer for weak connections or 4K VOD", 30_000, 90_000, 4_500, 7_500),
    CUSTOM("Custom", "Use manual millisecond sliders below", 10_000, 45_000, 1_500, 3_000);

    companion object {
        fun fromStored(name: String?): BufferPreset =
            entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

enum class DecoderPriority(val displayName: String, val subtitle: String) {
    HARDWARE_ONLY("Hardware Only", "Lowest CPU & battery use (recommended on older boxes)"),
    HARDWARE_FALLBACK("Hardware + Fallback", "Try hardware first, auto-fallback on tricky streams"),
    SOFTWARE_PREFER("Compatibility / Extension", "Prefer extension/software decoders for rare codecs");

    companion object {
        fun fromStored(name: String?): DecoderPriority =
            entries.firstOrNull { it.name == name } ?: HARDWARE_FALLBACK
    }
}

enum class ChannelSortOrder(val label: String) {
    PLAYLIST("Playlist Order"),
    NAME_ASC("Name A – Z"),
    NAME_DESC("Name Z – A"),
    GROUP_NAME("Group, then A – Z"),
    MOST_WATCHED("Most Recent First");

    companion object {
        fun fromStored(name: String?): ChannelSortOrder =
            entries.firstOrNull { it.name == name } ?: PLAYLIST
    }
}

enum class DeviceScreenMode(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val recommendedUiScale: Int,
    val recommendedFontScale: Int,
    val recommendedOverscanDp: Int
) {
    AUTO(
        label = "Auto Detect",
        shortLabel = "Auto",
        subtitle = "Adapts automatically to screen size",
        recommendedUiScale = 100,
        recommendedFontScale = 100,
        recommendedOverscanDp = 0
    ),
    TV(
        label = "TV Screen",
        shortLabel = "TV",
        subtitle = "10-foot living room: side rail, split panes, safe margins & larger text",
        recommendedUiScale = 115,
        recommendedFontScale = 110,
        recommendedOverscanDp = 16
    ),
    TABLET(
        label = "Tablet",
        shortLabel = "Tablet",
        subtitle = "Wide two-pane layout, side navigation rail & multi-column grids",
        recommendedUiScale = 100,
        recommendedFontScale = 100,
        recommendedOverscanDp = 0
    ),
    PHONE(
        label = "Phone",
        shortLabel = "Phone",
        subtitle = "Compact mobile single-column layout & bottom navigation bar",
        recommendedUiScale = 95,
        recommendedFontScale = 100,
        recommendedOverscanDp = 0
    );

    companion object {
        fun fromStored(name: String?): DeviceScreenMode =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}

enum class DpiPreset(val label: String, val uiScalePercent: Int, val fontScalePercent: Int) {
    TINY("Tiny (75%)", 75, 90),
    COMPACT("Compact (85%)", 85, 95),
    NORMAL("Normal (100%)", 100, 100),
    LARGE("Large (115%)", 115, 105),
    TV_SAFE("TV Safe (125%)", 125, 110),
    BIG_TEXT("Big Text (140%)", 140, 120)
}

enum class RemoteAction(val label: String) {
    CHANNEL_LIST("Open Channel List"),
    INFO_BAR("Toggle Info Bar"),
    ZAP_NEXT("Channel Up (Next)"),
    ZAP_PREV("Channel Down (Previous)"),
    RECALL_LAST("Recall Last Channel"),
    TOGGLE_FAVORITE("Toggle Favorite"),
    SEEK_BACK_10("Seek Back 10s (VOD)"),
    SEEK_FWD_10("Seek Forward 10s (VOD)"),
    ASPECT_RATIO("Cycle Aspect Ratio"),
    TRACK_OPTIONS("Audio / Player Options"),
    MUTE_TOGGLE("Mute / Unmute"),
    NONE("Do Nothing");

    companion object {
        fun fromStored(name: String?, fallback: RemoteAction): RemoteAction =
            entries.firstOrNull { it.name == name } ?: fallback
    }
}

enum class RemoteKeySlot(val label: String, val defaultAction: RemoteAction) {
    OK("OK / Center / Enter", RemoteAction.CHANNEL_LIST),
    UP("D-Pad Up", RemoteAction.ZAP_NEXT),
    DOWN("D-Pad Down", RemoteAction.ZAP_PREV),
    LEFT("D-Pad Left", RemoteAction.CHANNEL_LIST),
    RIGHT("D-Pad Right", RemoteAction.INFO_BAR),
    INFO("Info Button", RemoteAction.INFO_BAR),
    MENU("Menu Button", RemoteAction.TRACK_OPTIONS)
}

enum class PlayerEngineType(val displayName: String, val subtitle: String) {
    MEDIA3_HARDWARE(
        displayName = "ExoPlayer (Hardware)",
        subtitle = "Fast Media3 hardware decoding for HLS, MPEG-TS & 4K"
    ),
    MEDIA3_COMPATIBILITY(
        displayName = "ExoPlayer (High Buffer / Fallback)",
        subtitle = "Extra live buffer & decoder fallback for unstable streams"
    ),
    NATIVE_MEDIA_PLAYER(
        displayName = "Classic Native Player",
        subtitle = "Built-in Android MediaPlayer stack as an alternate decoder"
    ),
    EXTERNAL_PLAYER(
        displayName = "External Player (VLC / MX)",
        subtitle = "Open streams in VLC, MX Player, Kodi, or any TV player"
    )
}

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3");

    fun next(): AspectRatioMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class XtreamStreamFormat(val extension: String, val label: String) {
    MPEG_TS("ts", "MPEG-TS (.ts)"),
    HLS("m3u8", "HLS (.m3u8)")
}

data class ReceiverSettings(
    // 5 Clean Layouts & 8 Curated Themes
    val themeStyle: ReceiverThemeStyle = ReceiverThemeStyle.CLASSIC_FLOATING_OSD,
    val themePalette: ThemePaletteId = ThemePaletteId.OSD_MIDNIGHT,

    // DPI & Display Scaling
    val deviceScreenMode: DeviceScreenMode = DeviceScreenMode.AUTO,
    val uiScalePercent: Int = 100, // 70..150
    val fontScalePercent: Int = 100, // 85..135
    val tvOverscanMarginDp: Int = 0, // 0..32
    val keepScreenOn: Boolean = true,
    val clock24Hour: Boolean = true,
    val showSignalTelemetry: Boolean = true,

    // Performance & Startup Device Analyzer
    val hasRunDeviceAnalysis: Boolean = false,
    val lastAnalyzedTier: String = "Balanced",
    val lastAnalyzedSummary: String = "",
    val lastAnalyzedAt: Long = 0L,
    val performanceMode: PerformanceMode = PerformanceMode.AUTO,
    val reduceAnimations: Boolean = false,
    val imageCacheLimitMb: Int = 48, // 16..256
    val optimizeLogosLowRam: Boolean = false,

    // Player Engine, Buffer & Decoder Tuning
    val playerEngine: PlayerEngineType = PlayerEngineType.MEDIA3_HARDWARE,
    val bufferPreset: BufferPreset = BufferPreset.BALANCED,
    val minBufferMs: Int = 10_000,
    val maxBufferMs: Int = 45_000,
    val playbackStartBufferMs: Int = 1_500,
    val rebufferMs: Int = 3_000,
    val prioritizeTimeOverSize: Boolean = true,
    val decoderPriority: DecoderPriority = DecoderPriority.HARDWARE_FALLBACK,
    val audioOffloadEnabled: Boolean = false,
    val dropLateFrames: Boolean = true,
    val autoReconnectLive: Boolean = true,
    val autoReconnectRetries: Int = 3, // 1..10
    val networkTimeoutSeconds: Int = 15, // 5..45
    val subtitleTextScalePercent: Int = 100, // 75..150
    val xtreamStreamFormat: XtreamStreamFormat = XtreamStreamFormat.MPEG_TS,
    val customUserAgent: String = "SatBoxTV/1.0",

    // Channel List, Sorting & EPG
    val epgEnabled: Boolean = false,
    val showChannelLogos: Boolean = true,
    val showChannelNumbers: Boolean = true,
    val showGroupCounts: Boolean = true,
    val compactChannelRows: Boolean = false,
    val channelSortOrder: ChannelSortOrder = ChannelSortOrder.PLAYLIST,
    val autoPlayLastChannel: Boolean = true,
    val rememberLastGroup: Boolean = true,
    val lastSelectedGroup: String = "All",
    val osdTimeoutSeconds: Int = 5,
    val numericDialTimeoutMs: Int = 1_600, // 800..3500
    val aspectRatio: AspectRatioMode = AspectRatioMode.FIT,
    val lastChannelId: Long = -1L,
    val previousChannelId: Long = -1L,

    // Custom TV Remote Key Remapping
    val remoteKeyMap: Map<RemoteKeySlot, RemoteAction> = RemoteKeySlot.entries.associateWith { it.defaultAction }
) {
    val effectiveMinBufferMs: Int
        get() = if (bufferPreset == BufferPreset.CUSTOM) minBufferMs else bufferPreset.minBufferMs
    val effectiveMaxBufferMs: Int
        get() = if (bufferPreset == BufferPreset.CUSTOM) maxBufferMs else bufferPreset.maxBufferMs
    val effectivePlaybackStartMs: Int
        get() = if (bufferPreset == BufferPreset.CUSTOM) playbackStartBufferMs else bufferPreset.playbackStartMs
    val effectiveRebufferMs: Int
        get() = if (bufferPreset == BufferPreset.CUSTOM) rebufferMs else bufferPreset.rebufferMs

    val isLiteVisualsActive: Boolean
        get() = reduceAnimations || performanceMode == PerformanceMode.ULTRA_LITE || themePalette.isUltraLite

    fun remoteActionFor(slot: RemoteKeySlot): RemoteAction =
        remoteKeyMap[slot] ?: slot.defaultAction
}

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_STYLE = stringPreferencesKey("receiver_theme_style")
        val THEME_PALETTE = stringPreferencesKey("receiver_theme_palette")

        val DEVICE_SCREEN_MODE = stringPreferencesKey("device_screen_mode")
        val UI_SCALE = intPreferencesKey("ui_scale_percent")
        val FONT_SCALE = intPreferencesKey("font_scale_percent")
        val TV_OVERSCAN = intPreferencesKey("tv_overscan_dp")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val SHOW_TELEMETRY = booleanPreferencesKey("show_signal_telemetry")

        val HAS_ANALYZED = booleanPreferencesKey("has_run_device_analysis")
        val ANALYZED_TIER = stringPreferencesKey("last_analyzed_tier")
        val ANALYZED_SUMMARY = stringPreferencesKey("last_analyzed_summary")
        val ANALYZED_AT = longPreferencesKey("last_analyzed_at")
        val PERF_MODE = stringPreferencesKey("performance_mode")
        val REDUCE_ANIM = booleanPreferencesKey("reduce_animations")
        val IMG_CACHE_MB = intPreferencesKey("image_cache_limit_mb")
        val OPTIMIZE_LOGOS = booleanPreferencesKey("optimize_logos_low_ram")

        val PLAYER_ENGINE = stringPreferencesKey("player_engine_type")
        val BUFFER_PRESET = stringPreferencesKey("buffer_preset")
        val MIN_BUFFER_MS = intPreferencesKey("min_buffer_ms")
        val MAX_BUFFER_MS = intPreferencesKey("max_buffer_ms")
        val START_BUFFER_MS = intPreferencesKey("start_buffer_ms")
        val REBUFFER_MS = intPreferencesKey("rebuffer_ms")
        val PRIORITIZE_TIME = booleanPreferencesKey("prioritize_time_over_size")
        val DECODER_PRIORITY = stringPreferencesKey("decoder_priority")
        val AUDIO_OFFLOAD = booleanPreferencesKey("audio_offload")
        val DROP_LATE_FRAMES = booleanPreferencesKey("drop_late_frames")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val AUTO_RECONNECT_RETRIES = intPreferencesKey("auto_reconnect_retries")
        val NET_TIMEOUT_SEC = intPreferencesKey("network_timeout_sec")
        val SUBTITLE_SCALE = intPreferencesKey("subtitle_scale_percent")
        val XTREAM_FORMAT = stringPreferencesKey("xtream_stream_format")
        val USER_AGENT = stringPreferencesKey("custom_user_agent")

        val EPG_ENABLED = booleanPreferencesKey("epg_enabled")
        val SHOW_LOGOS = booleanPreferencesKey("show_logos")
        val SHOW_NUMBERS = booleanPreferencesKey("show_numbers")
        val SHOW_GROUP_COUNTS = booleanPreferencesKey("show_group_counts")
        val COMPACT_ROWS = booleanPreferencesKey("compact_channel_rows")
        val CHANNEL_SORT = stringPreferencesKey("channel_sort_order")
        val AUTO_PLAY_LAST = booleanPreferencesKey("auto_play_last")
        val REMEMBER_GROUP = booleanPreferencesKey("remember_last_group")
        val LAST_GROUP = stringPreferencesKey("last_selected_group")
        val OSD_TIMEOUT = intPreferencesKey("osd_timeout_seconds")
        val DIAL_TIMEOUT_MS = intPreferencesKey("dial_timeout_ms")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val LAST_CHANNEL_ID = longPreferencesKey("last_channel_id")
        val PREV_CHANNEL_ID = longPreferencesKey("previous_channel_id")

        fun remoteKey(slot: RemoteKeySlot) = stringPreferencesKey("remote_key_${slot.name}")
    }

    val settingsFlow: Flow<ReceiverSettings> = context.satBoxDataStore.data.map { prefs ->
        val style = ReceiverThemeStyle.fromStored(prefs[Keys.THEME_STYLE])
        val palette = ThemePaletteId.fromStored(prefs[Keys.THEME_PALETTE], style.defaultPalette)
        val keyMap = RemoteKeySlot.entries.associateWith { slot ->
            RemoteAction.fromStored(prefs[Keys.remoteKey(slot)], slot.defaultAction)
        }
        ReceiverSettings(
            themeStyle = style,
            themePalette = palette,
            deviceScreenMode = DeviceScreenMode.fromStored(prefs[Keys.DEVICE_SCREEN_MODE]),
            uiScalePercent = (prefs[Keys.UI_SCALE] ?: 100).coerceIn(70, 150),
            fontScalePercent = (prefs[Keys.FONT_SCALE] ?: 100).coerceIn(85, 135),
            tvOverscanMarginDp = (prefs[Keys.TV_OVERSCAN] ?: 0).coerceIn(0, 32),
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            clock24Hour = prefs[Keys.CLOCK_24H] ?: true,
            showSignalTelemetry = prefs[Keys.SHOW_TELEMETRY] ?: true,
            hasRunDeviceAnalysis = prefs[Keys.HAS_ANALYZED] ?: false,
            lastAnalyzedTier = prefs[Keys.ANALYZED_TIER] ?: "Balanced",
            lastAnalyzedSummary = prefs[Keys.ANALYZED_SUMMARY].orEmpty(),
            lastAnalyzedAt = prefs[Keys.ANALYZED_AT] ?: 0L,
            performanceMode = PerformanceMode.fromStored(prefs[Keys.PERF_MODE]),
            reduceAnimations = prefs[Keys.REDUCE_ANIM] ?: false,
            imageCacheLimitMb = (prefs[Keys.IMG_CACHE_MB] ?: 48).coerceIn(16, 256),
            optimizeLogosLowRam = prefs[Keys.OPTIMIZE_LOGOS] ?: false,
            playerEngine = prefs[Keys.PLAYER_ENGINE]?.let { name ->
                PlayerEngineType.entries.firstOrNull { it.name == name }
            } ?: PlayerEngineType.MEDIA3_HARDWARE,
            bufferPreset = BufferPreset.fromStored(prefs[Keys.BUFFER_PRESET]),
            minBufferMs = (prefs[Keys.MIN_BUFFER_MS] ?: 10_000).coerceIn(2_000, 60_000),
            maxBufferMs = (prefs[Keys.MAX_BUFFER_MS] ?: 45_000).coerceIn(8_000, 120_000),
            playbackStartBufferMs = (prefs[Keys.START_BUFFER_MS] ?: 1_500).coerceIn(500, 10_000),
            rebufferMs = (prefs[Keys.REBUFFER_MS] ?: 3_000).coerceIn(1_000, 15_000),
            prioritizeTimeOverSize = prefs[Keys.PRIORITIZE_TIME] ?: true,
            decoderPriority = DecoderPriority.fromStored(prefs[Keys.DECODER_PRIORITY]),
            audioOffloadEnabled = prefs[Keys.AUDIO_OFFLOAD] ?: false,
            dropLateFrames = prefs[Keys.DROP_LATE_FRAMES] ?: true,
            autoReconnectLive = prefs[Keys.AUTO_RECONNECT] ?: true,
            autoReconnectRetries = (prefs[Keys.AUTO_RECONNECT_RETRIES] ?: 3).coerceIn(1, 10),
            networkTimeoutSeconds = (prefs[Keys.NET_TIMEOUT_SEC] ?: 15).coerceIn(5, 45),
            subtitleTextScalePercent = (prefs[Keys.SUBTITLE_SCALE] ?: 100).coerceIn(75, 150),
            xtreamStreamFormat = prefs[Keys.XTREAM_FORMAT]?.let { name ->
                XtreamStreamFormat.entries.firstOrNull { it.name == name }
            } ?: XtreamStreamFormat.MPEG_TS,
            customUserAgent = prefs[Keys.USER_AGENT]?.ifBlank { "SatBoxTV/1.0" } ?: "SatBoxTV/1.0",
            epgEnabled = prefs[Keys.EPG_ENABLED] ?: false,
            showChannelLogos = prefs[Keys.SHOW_LOGOS] ?: true,
            showChannelNumbers = prefs[Keys.SHOW_NUMBERS] ?: true,
            showGroupCounts = prefs[Keys.SHOW_GROUP_COUNTS] ?: true,
            compactChannelRows = prefs[Keys.COMPACT_ROWS] ?: false,
            channelSortOrder = ChannelSortOrder.fromStored(prefs[Keys.CHANNEL_SORT]),
            autoPlayLastChannel = prefs[Keys.AUTO_PLAY_LAST] ?: true,
            rememberLastGroup = prefs[Keys.REMEMBER_GROUP] ?: true,
            lastSelectedGroup = prefs[Keys.LAST_GROUP]?.ifBlank { "All" } ?: "All",
            osdTimeoutSeconds = (prefs[Keys.OSD_TIMEOUT] ?: 5).coerceIn(3, 15),
            numericDialTimeoutMs = (prefs[Keys.DIAL_TIMEOUT_MS] ?: 1_600).coerceIn(800, 3_500),
            aspectRatio = prefs[Keys.ASPECT_RATIO]?.let { name ->
                AspectRatioMode.entries.firstOrNull { it.name == name }
            } ?: AspectRatioMode.FIT,
            lastChannelId = prefs[Keys.LAST_CHANNEL_ID] ?: -1L,
            previousChannelId = prefs[Keys.PREV_CHANNEL_ID] ?: -1L,
            remoteKeyMap = keyMap
        )
    }

    suspend fun setThemeStyle(style: ReceiverThemeStyle, alsoApplyDefaultPalette: Boolean = false) {
        context.satBoxDataStore.edit {
            it[Keys.THEME_STYLE] = style.name
            if (alsoApplyDefaultPalette) {
                it[Keys.THEME_PALETTE] = style.defaultPalette.name
            }
        }
    }

    suspend fun setThemePalette(palette: ThemePaletteId) {
        context.satBoxDataStore.edit { it[Keys.THEME_PALETTE] = palette.name }
    }

    suspend fun setDeviceScreenMode(mode: DeviceScreenMode, applyRecommendedScaling: Boolean = true) {
        context.satBoxDataStore.edit {
            it[Keys.DEVICE_SCREEN_MODE] = mode.name
            if (applyRecommendedScaling) {
                it[Keys.UI_SCALE] = mode.recommendedUiScale
                it[Keys.FONT_SCALE] = mode.recommendedFontScale
                it[Keys.TV_OVERSCAN] = mode.recommendedOverscanDp
            }
        }
    }

    suspend fun setUiScalePercent(percent: Int) {
        context.satBoxDataStore.edit { it[Keys.UI_SCALE] = percent.coerceIn(70, 150) }
    }

    suspend fun setFontScalePercent(percent: Int) {
        context.satBoxDataStore.edit { it[Keys.FONT_SCALE] = percent.coerceIn(85, 135) }
    }

    suspend fun setTvOverscanMarginDp(dp: Int) {
        context.satBoxDataStore.edit { it[Keys.TV_OVERSCAN] = dp.coerceIn(0, 32) }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setClock24Hour(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.CLOCK_24H] = enabled }
    }

    suspend fun setShowSignalTelemetry(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.SHOW_TELEMETRY] = enabled }
    }

    suspend fun setPerformanceMode(mode: PerformanceMode) {
        context.satBoxDataStore.edit {
            it[Keys.PERF_MODE] = mode.name
            when (mode) {
                PerformanceMode.ULTRA_LITE -> {
                    it[Keys.REDUCE_ANIM] = true
                    it[Keys.OPTIMIZE_LOGOS] = true
                    it[Keys.IMG_CACHE_MB] = 20
                }
                PerformanceMode.HIGH_QUALITY -> {
                    it[Keys.REDUCE_ANIM] = false
                    it[Keys.OPTIMIZE_LOGOS] = false
                    it[Keys.IMG_CACHE_MB] = 96
                }
                PerformanceMode.BALANCED, PerformanceMode.AUTO -> Unit
            }
        }
    }

    suspend fun setReduceAnimations(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.REDUCE_ANIM] = enabled }
    }

    suspend fun setImageCacheLimitMb(mb: Int) {
        context.satBoxDataStore.edit { it[Keys.IMG_CACHE_MB] = mb.coerceIn(16, 256) }
    }

    suspend fun setOptimizeLogosLowRam(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.OPTIMIZE_LOGOS] = enabled }
    }

    suspend fun setPlayerEngine(engine: PlayerEngineType) {
        context.satBoxDataStore.edit { it[Keys.PLAYER_ENGINE] = engine.name }
    }

    suspend fun setBufferPreset(preset: BufferPreset) {
        context.satBoxDataStore.edit {
            it[Keys.BUFFER_PRESET] = preset.name
            if (preset != BufferPreset.CUSTOM) {
                it[Keys.MIN_BUFFER_MS] = preset.minBufferMs
                it[Keys.MAX_BUFFER_MS] = preset.maxBufferMs
                it[Keys.START_BUFFER_MS] = preset.playbackStartMs
                it[Keys.REBUFFER_MS] = preset.rebufferMs
            }
        }
    }

    suspend fun setCustomBuffers(minMs: Int, maxMs: Int, startMs: Int, rebufferMs: Int) {
        val safeMin = minMs.coerceIn(2_000, 60_000)
        val safeMax = maxMs.coerceIn(safeMin + 2_000, 120_000)
        val safeStart = startMs.coerceIn(500, safeMin.coerceAtMost(10_000))
        val safeRebuffer = rebufferMs.coerceIn(1_000, safeMin.coerceAtMost(15_000))
        context.satBoxDataStore.edit {
            it[Keys.BUFFER_PRESET] = BufferPreset.CUSTOM.name
            it[Keys.MIN_BUFFER_MS] = safeMin
            it[Keys.MAX_BUFFER_MS] = safeMax
            it[Keys.START_BUFFER_MS] = safeStart
            it[Keys.REBUFFER_MS] = safeRebuffer
        }
    }

    suspend fun setPrioritizeTimeOverSize(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.PRIORITIZE_TIME] = enabled }
    }

    suspend fun setDecoderPriority(priority: DecoderPriority) {
        context.satBoxDataStore.edit { it[Keys.DECODER_PRIORITY] = priority.name }
    }

    suspend fun setAudioOffloadEnabled(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.AUDIO_OFFLOAD] = enabled }
    }

    suspend fun setDropLateFrames(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.DROP_LATE_FRAMES] = enabled }
    }

    suspend fun setAutoReconnectLive(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setAutoReconnectRetries(retries: Int) {
        context.satBoxDataStore.edit { it[Keys.AUTO_RECONNECT_RETRIES] = retries.coerceIn(1, 10) }
    }

    suspend fun setNetworkTimeoutSeconds(seconds: Int) {
        context.satBoxDataStore.edit { it[Keys.NET_TIMEOUT_SEC] = seconds.coerceIn(5, 45) }
    }

    suspend fun setSubtitleTextScalePercent(percent: Int) {
        context.satBoxDataStore.edit { it[Keys.SUBTITLE_SCALE] = percent.coerceIn(75, 150) }
    }

    suspend fun setXtreamStreamFormat(format: XtreamStreamFormat) {
        context.satBoxDataStore.edit { it[Keys.XTREAM_FORMAT] = format.name }
    }

    suspend fun setCustomUserAgent(userAgent: String) {
        context.satBoxDataStore.edit {
            it[Keys.USER_AGENT] = userAgent.trim().ifBlank { "SatBoxTV/1.0" }
        }
    }

    suspend fun setEpgEnabled(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.EPG_ENABLED] = enabled }
    }

    suspend fun setShowChannelLogos(show: Boolean) {
        context.satBoxDataStore.edit { it[Keys.SHOW_LOGOS] = show }
    }

    suspend fun setShowChannelNumbers(show: Boolean) {
        context.satBoxDataStore.edit { it[Keys.SHOW_NUMBERS] = show }
    }

    suspend fun setShowGroupCounts(show: Boolean) {
        context.satBoxDataStore.edit { it[Keys.SHOW_GROUP_COUNTS] = show }
    }

    suspend fun setCompactChannelRows(compact: Boolean) {
        context.satBoxDataStore.edit { it[Keys.COMPACT_ROWS] = compact }
    }

    suspend fun setChannelSortOrder(order: ChannelSortOrder) {
        context.satBoxDataStore.edit { it[Keys.CHANNEL_SORT] = order.name }
    }

    suspend fun setAutoPlayLastChannel(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.AUTO_PLAY_LAST] = enabled }
    }

    suspend fun setRememberLastGroup(enabled: Boolean) {
        context.satBoxDataStore.edit { it[Keys.REMEMBER_GROUP] = enabled }
    }

    suspend fun setLastSelectedGroup(group: String) {
        context.satBoxDataStore.edit { it[Keys.LAST_GROUP] = group.ifBlank { "All" } }
    }

    suspend fun setOsdTimeoutSeconds(seconds: Int) {
        context.satBoxDataStore.edit { it[Keys.OSD_TIMEOUT] = seconds.coerceIn(3, 15) }
    }

    suspend fun setNumericDialTimeoutMs(ms: Int) {
        context.satBoxDataStore.edit { it[Keys.DIAL_TIMEOUT_MS] = ms.coerceIn(800, 3_500) }
    }

    suspend fun setAspectRatio(mode: AspectRatioMode) {
        context.satBoxDataStore.edit { it[Keys.ASPECT_RATIO] = mode.name }
    }

    suspend fun setLastChannelIds(currentId: Long, previousId: Long) {
        context.satBoxDataStore.edit {
            it[Keys.LAST_CHANNEL_ID] = currentId
            if (previousId > 0L && previousId != currentId) {
                it[Keys.PREV_CHANNEL_ID] = previousId
            }
        }
    }

    suspend fun setRemoteKeyAction(slot: RemoteKeySlot, action: RemoteAction) {
        context.satBoxDataStore.edit { it[Keys.remoteKey(slot)] = action.name }
    }

    suspend fun resetRemoteKeyMappings() {
        context.satBoxDataStore.edit { prefs ->
            RemoteKeySlot.entries.forEach { slot ->
                prefs[Keys.remoteKey(slot)] = slot.defaultAction.name
            }
        }
    }

    suspend fun applyDeviceOptimization(
        tierLabel: String,
        summary: String,
        performanceMode: PerformanceMode,
        reduceAnimations: Boolean,
        imageCacheMb: Int,
        optimizeLogos: Boolean,
        bufferPreset: BufferPreset,
        decoderPriority: DecoderPriority,
        prioritizeTime: Boolean,
        dropLateFrames: Boolean,
        compactRows: Boolean,
        uiScalePercent: Int,
        tvOverscanDp: Int,
        recommendedPalette: ThemePaletteId? = null
    ) {
        context.satBoxDataStore.edit { prefs ->
            prefs[Keys.HAS_ANALYZED] = true
            prefs[Keys.ANALYZED_TIER] = tierLabel
            prefs[Keys.ANALYZED_SUMMARY] = summary
            prefs[Keys.ANALYZED_AT] = System.currentTimeMillis()
            prefs[Keys.PERF_MODE] = performanceMode.name
            prefs[Keys.REDUCE_ANIM] = reduceAnimations
            prefs[Keys.IMG_CACHE_MB] = imageCacheMb.coerceIn(16, 256)
            prefs[Keys.OPTIMIZE_LOGOS] = optimizeLogos
            prefs[Keys.BUFFER_PRESET] = bufferPreset.name
            prefs[Keys.MIN_BUFFER_MS] = bufferPreset.minBufferMs
            prefs[Keys.MAX_BUFFER_MS] = bufferPreset.maxBufferMs
            prefs[Keys.START_BUFFER_MS] = bufferPreset.playbackStartMs
            prefs[Keys.REBUFFER_MS] = bufferPreset.rebufferMs
            prefs[Keys.DECODER_PRIORITY] = decoderPriority.name
            prefs[Keys.PRIORITIZE_TIME] = prioritizeTime
            prefs[Keys.DROP_LATE_FRAMES] = dropLateFrames
            prefs[Keys.COMPACT_ROWS] = compactRows
            prefs[Keys.UI_SCALE] = uiScalePercent.coerceIn(70, 150)
            prefs[Keys.TV_OVERSCAN] = tvOverscanDp.coerceIn(0, 32)
            if (recommendedPalette != null) {
                prefs[Keys.THEME_PALETTE] = recommendedPalette.name
            }
        }
    }

    suspend fun applyFullSettings(settings: ReceiverSettings) {
        context.satBoxDataStore.edit { prefs ->
            prefs[Keys.THEME_STYLE] = settings.themeStyle.name
            prefs[Keys.THEME_PALETTE] = settings.themePalette.name
            prefs[Keys.DEVICE_SCREEN_MODE] = settings.deviceScreenMode.name
            prefs[Keys.UI_SCALE] = settings.uiScalePercent.coerceIn(70, 150)
            prefs[Keys.FONT_SCALE] = settings.fontScalePercent.coerceIn(85, 135)
            prefs[Keys.TV_OVERSCAN] = settings.tvOverscanMarginDp.coerceIn(0, 32)
            prefs[Keys.KEEP_SCREEN_ON] = settings.keepScreenOn
            prefs[Keys.CLOCK_24H] = settings.clock24Hour
            prefs[Keys.SHOW_TELEMETRY] = settings.showSignalTelemetry
            prefs[Keys.PERF_MODE] = settings.performanceMode.name
            prefs[Keys.REDUCE_ANIM] = settings.reduceAnimations
            prefs[Keys.IMG_CACHE_MB] = settings.imageCacheLimitMb.coerceIn(16, 256)
            prefs[Keys.OPTIMIZE_LOGOS] = settings.optimizeLogosLowRam
            prefs[Keys.PLAYER_ENGINE] = settings.playerEngine.name
            prefs[Keys.BUFFER_PRESET] = settings.bufferPreset.name
            prefs[Keys.MIN_BUFFER_MS] = settings.minBufferMs.coerceIn(2_000, 60_000)
            prefs[Keys.MAX_BUFFER_MS] = settings.maxBufferMs.coerceIn(8_000, 120_000)
            prefs[Keys.START_BUFFER_MS] = settings.playbackStartBufferMs.coerceIn(500, 10_000)
            prefs[Keys.REBUFFER_MS] = settings.rebufferMs.coerceIn(1_000, 15_000)
            prefs[Keys.PRIORITIZE_TIME] = settings.prioritizeTimeOverSize
            prefs[Keys.DECODER_PRIORITY] = settings.decoderPriority.name
            prefs[Keys.AUDIO_OFFLOAD] = settings.audioOffloadEnabled
            prefs[Keys.DROP_LATE_FRAMES] = settings.dropLateFrames
            prefs[Keys.AUTO_RECONNECT] = settings.autoReconnectLive
            prefs[Keys.AUTO_RECONNECT_RETRIES] = settings.autoReconnectRetries.coerceIn(1, 10)
            prefs[Keys.NET_TIMEOUT_SEC] = settings.networkTimeoutSeconds.coerceIn(5, 45)
            prefs[Keys.SUBTITLE_SCALE] = settings.subtitleTextScalePercent.coerceIn(75, 150)
            prefs[Keys.XTREAM_FORMAT] = settings.xtreamStreamFormat.name
            prefs[Keys.USER_AGENT] = settings.customUserAgent.trim().ifBlank { "SatBoxTV/1.0" }
            prefs[Keys.EPG_ENABLED] = settings.epgEnabled
            prefs[Keys.SHOW_LOGOS] = settings.showChannelLogos
            prefs[Keys.SHOW_NUMBERS] = settings.showChannelNumbers
            prefs[Keys.SHOW_GROUP_COUNTS] = settings.showGroupCounts
            prefs[Keys.COMPACT_ROWS] = settings.compactChannelRows
            prefs[Keys.CHANNEL_SORT] = settings.channelSortOrder.name
            prefs[Keys.AUTO_PLAY_LAST] = settings.autoPlayLastChannel
            prefs[Keys.REMEMBER_GROUP] = settings.rememberLastGroup
            prefs[Keys.OSD_TIMEOUT] = settings.osdTimeoutSeconds.coerceIn(3, 15)
            prefs[Keys.DIAL_TIMEOUT_MS] = settings.numericDialTimeoutMs.coerceIn(800, 3_500)
            prefs[Keys.ASPECT_RATIO] = settings.aspectRatio.name
            settings.remoteKeyMap.forEach { (slot, action) ->
                prefs[Keys.remoteKey(slot)] = action.name
            }
        }
    }

    suspend fun resetAllSettings() {
        context.satBoxDataStore.edit { it.clear() }
    }
}
