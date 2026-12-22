package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.device.DeviceAnalysisReport
import com.example.data.local.AspectRatioMode
import com.example.data.local.BufferPreset
import com.example.data.local.ChannelSortOrder
import com.example.data.local.DecoderPriority
import com.example.data.local.DeviceScreenMode
import com.example.data.local.DpiPreset
import com.example.data.local.PerformanceMode
import com.example.data.local.PlayerEngineType
import com.example.data.local.ReceiverSettings
import com.example.data.local.RemoteAction
import com.example.data.local.RemoteKeySlot
import com.example.data.local.XtreamStreamFormat
import com.example.ui.components.ReceiverFocusableCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReceiverVisualSpec
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceAnalyzerAndPerformanceSection(
    settings: ReceiverSettings,
    report: DeviceAnalysisReport?,
    onReAnalyzeAndOptimize: () -> Unit,
    onSetPerformanceMode: (PerformanceMode) -> Unit,
    onSetReduceAnimations: (Boolean) -> Unit,
    onSetImageCacheLimitMb: (Int) -> Unit,
    onSetOptimizeLogosLowRam: (Boolean) -> Unit
) {
    val visualSpec = LocalReceiverVisualSpec.current
    SettingsGroupCard(
        title = "DEVICE ANALYZER & SPEED",
        subtitle = "LumaTV checks your hardware on first launch and picks the smoothest settings automatically."
    ) {
        if (report != null) {
            val cardShape = RoundedCornerShape(visualSpec.rowCornerRadius)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), cardShape)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = report.modelLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = report.tier.badge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HardwareBadge("RAM", "${String.format(Locale.US, "%.1f", report.totalRamGb)} GB")
                    HardwareBadge("CPU", "${report.cpuCores} cores")
                    HardwareBadge("TYPE", report.deviceClass)
                    HardwareBadge("SCREEN", "${report.screenResolution} • ${report.densityDpi}dpi")
                    HardwareBadge("OS", report.androidVersion)
                    HardwareBadge("H.264", if (report.hasHardwareH264) "HW" else "SW")
                    HardwareBadge("HEVC", if (report.hasHardwareHevc) "HW" else "SW")
                    HardwareBadge("AV1", if (report.hasHardwareAv1) "HW" else "SW")
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Recommended: ${report.recommendedPerformanceMode.displayName} • ${report.recommendedBufferPreset.displayName} • ${report.recommendedDecoderPriority.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Button(
            onClick = onReAnalyzeAndOptimize,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reanalyze_device_button")
        ) {
            Icon(imageVector = Icons.Rounded.AutoFixHigh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Re-Analyze Device & Auto-Optimize")
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "Performance Profile",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PerformanceMode.entries.forEach { mode ->
                val selected = settings.performanceMode == mode
                ReceiverFocusableCard(
                    onClick = { onSetPerformanceMode(mode) },
                    isSelected = selected,
                    shape = RoundedCornerShape(visualSpec.rowCornerRadius),
                    modifier = Modifier.fillMaxWidth().testTag("perf_mode_${mode.name}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            title = "Reduce Animations (Instant Cuts)",
            subtitle = "Eliminates transition lag on slower TV boxes & older phones",
            checked = settings.reduceAnimations,
            onCheckedChange = onSetReduceAnimations,
            testTag = "toggle_reduce_animations"
        )
        SettingToggleRow(
            title = "Low-RAM Logo Optimization",
            subtitle = "Downsamples channel logos and skips decorative scanlines/glows",
            checked = settings.optimizeLogosLowRam,
            onCheckedChange = onSetOptimizeLogosLowRam,
            testTag = "toggle_low_ram_logos"
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingSliderRow(
            title = "Image & Logo Cache Limit",
            valueLabel = "${settings.imageCacheLimitMb} MB",
            value = settings.imageCacheLimitMb.toFloat(),
            valueRange = 16f..256f,
            steps = 11,
            onValueChange = { onSetImageCacheLimitMb(it.roundToInt()) },
            subtitle = "Lower for older 1–2 GB devices; higher for large poster libraries"
        )
    }
}

@Composable
private fun HardwareBadge(label: String, value: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DpiAndDisplaySection(
    settings: ReceiverSettings,
    onSetDeviceScreenMode: (DeviceScreenMode) -> Unit,
    onApplyDpiPreset: (DpiPreset) -> Unit,
    onSetUiScalePercent: (Int) -> Unit,
    onSetFontScalePercent: (Int) -> Unit,
    onSetTvOverscanDp: (Int) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetClock24Hour: (Boolean) -> Unit,
    onSetShowSignalTelemetry: (Boolean) -> Unit
) {
    val visualSpec = LocalReceiverVisualSpec.current
    SettingsGroupCard(
        title = "SCREEN TYPE (TV / TABLET / PHONE) & DPI",
        subtitle = "Pick your screen type to automatically adjust side rails, split panes, grid columns, overscan, and text scale."
    ) {
        Text(
            text = "Device Screen Type",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DeviceScreenMode.entries.forEach { mode ->
                val selected = settings.deviceScreenMode == mode
                val icon = when (mode) {
                    DeviceScreenMode.AUTO -> Icons.Rounded.Devices
                    DeviceScreenMode.TV -> Icons.Rounded.Tv
                    DeviceScreenMode.TABLET -> Icons.Rounded.Tablet
                    DeviceScreenMode.PHONE -> Icons.Rounded.Smartphone
                }
                ReceiverFocusableCard(
                    onClick = { onSetDeviceScreenMode(mode) },
                    isSelected = selected,
                    shape = RoundedCornerShape(visualSpec.rowCornerRadius),
                    modifier = Modifier.fillMaxWidth().testTag("screen_mode_${mode.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected screen type",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))
        Text(
            text = "Quick TV / Phone Presets",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DpiPreset.entries.forEach { preset ->
                SettingChoicePill(
                    label = preset.label,
                    selected = settings.uiScalePercent == preset.uiScalePercent,
                    onClick = { onApplyDpiPreset(preset) },
                    modifier = Modifier.testTag("dpi_preset_${preset.name}")
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        SettingSliderRow(
            title = "UI Scale (In-App DPI)",
            valueLabel = "${settings.uiScalePercent}%",
            value = settings.uiScalePercent.toFloat(),
            valueRange = 70f..150f,
            steps = 15,
            onValueChange = { onSetUiScalePercent(it.roundToInt()) },
            subtitle = "Scales cards, icons, buttons, and channel list geometry live"
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingSliderRow(
            title = "Font Size Scale",
            valueLabel = "${settings.fontScalePercent}%",
            value = settings.fontScalePercent.toFloat(),
            valueRange = 85f..135f,
            steps = 9,
            onValueChange = { onSetFontScalePercent(it.roundToInt()) }
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingSliderRow(
            title = "TV Overscan Safe Margin",
            valueLabel = "${settings.tvOverscanMarginDp} dp",
            value = settings.tvOverscanMarginDp.toFloat(),
            valueRange = 0f..32f,
            steps = 7,
            onValueChange = { onSetTvOverscanDp(it.roundToInt()) },
            subtitle = "Adds edge padding for older TVs that crop the borders"
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 10.dp))
        SettingToggleRow(
            title = "Keep Screen On",
            subtitle = "Prevents screen timeout while watching Live TV & Movies",
            checked = settings.keepScreenOn,
            onCheckedChange = onSetKeepScreenOn,
            testTag = "toggle_keep_screen_on"
        )
        SettingToggleRow(
            title = "24-Hour Clock Format",
            subtitle = "Show 21:30 instead of 9:30 PM on receiver OSD headers",
            checked = settings.clock24Hour,
            onCheckedChange = onSetClock24Hour,
            testTag = "toggle_clock_24h"
        )
        SettingToggleRow(
            title = "Show Signal Resolution Badges",
            subtitle = "Display 1080p, 4K, FPS, audio & player engine tags on info bar",
            checked = settings.showSignalTelemetry,
            onCheckedChange = onSetShowSignalTelemetry,
            testTag = "toggle_signal_telemetry"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerBufferAndDecoderSection(
    settings: ReceiverSettings,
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
    onSetAspectRatio: (AspectRatioMode) -> Unit,
    onSetXtreamFormat: (XtreamStreamFormat) -> Unit,
    onSaveUserAgent: (String) -> Unit
) {
    val visualSpec = LocalReceiverVisualSpec.current
    var userAgentDraft by remember(settings.customUserAgent) { mutableStateOf(settings.customUserAgent) }

    SettingsGroupCard(
        title = "PLAYER ENGINE, BUFFER & DECODER",
        subtitle = "Fine-tune playback engines, live buffer headroom, hardware decoders, and network recovery."
    ) {
        Text("Video Player Engine", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PlayerEngineType.entries.forEach { engine ->
                val selected = settings.playerEngine == engine
                ReceiverFocusableCard(
                    onClick = { onSetPlayerEngine(engine) },
                    isSelected = selected,
                    shape = RoundedCornerShape(visualSpec.rowCornerRadius),
                    modifier = Modifier.fillMaxWidth().testTag("select_player_${engine.name}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = engine.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(text = engine.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selected) {
                            Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))
        Text("Live Buffer Profile", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BufferPreset.entries.forEach { preset ->
                SettingChoicePill(
                    label = preset.displayName,
                    selected = settings.bufferPreset == preset,
                    onClick = { onSetBufferPreset(preset) }
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        SettingSliderRow(
            title = "Min Buffer Duration",
            valueLabel = "${settings.effectiveMinBufferMs / 1000}s",
            value = settings.effectiveMinBufferMs.toFloat(),
            valueRange = 2_000f..60_000f,
            onValueChange = {
                onSetCustomBuffers(it.roundToInt(), settings.effectiveMaxBufferMs.coerceAtLeast(it.roundToInt() + 2_000), settings.effectivePlaybackStartMs, settings.effectiveRebufferMs)
            }
        )
        SettingSliderRow(
            title = "Max Buffer Duration",
            valueLabel = "${settings.effectiveMaxBufferMs / 1000}s",
            value = settings.effectiveMaxBufferMs.toFloat(),
            valueRange = 8_000f..120_000f,
            onValueChange = {
                onSetCustomBuffers(settings.effectiveMinBufferMs, it.roundToInt(), settings.effectivePlaybackStartMs, settings.effectiveRebufferMs)
            }
        )
        SettingSliderRow(
            title = "Playback Start Buffer",
            valueLabel = "${String.format(Locale.US, "%.1f", settings.effectivePlaybackStartMs / 1000f)}s",
            value = settings.effectivePlaybackStartMs.toFloat(),
            valueRange = 500f..10_000f,
            onValueChange = {
                onSetCustomBuffers(settings.effectiveMinBufferMs, settings.effectiveMaxBufferMs, it.roundToInt(), settings.effectiveRebufferMs)
            }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))
        Text("Decoder Priority", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DecoderPriority.entries.forEach { priority ->
                val selected = settings.decoderPriority == priority
                ReceiverFocusableCard(
                    onClick = { onSetDecoderPriority(priority) },
                    isSelected = selected,
                    shape = RoundedCornerShape(visualSpec.rowCornerRadius),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = priority.displayName, style = MaterialTheme.typography.titleSmall, color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                            Text(text = priority.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selected) {
                            Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            title = "Prioritize Time Over RAM Size",
            subtitle = "Turn off on 1 GB TV boxes to keep buffer memory strictly capped",
            checked = settings.prioritizeTimeOverSize,
            onCheckedChange = onSetPrioritizeTime,
            testTag = "toggle_prioritize_time"
        )
        SettingToggleRow(
            title = "Audio Hardware Offload",
            subtitle = "Uses low-power audio DSP where supported by your device",
            checked = settings.audioOffloadEnabled,
            onCheckedChange = onSetAudioOffload,
            testTag = "toggle_audio_offload"
        )
        SettingToggleRow(
            title = "Drop Late Video Frames",
            subtitle = "Keeps live sports audio/video synced on slower CPUs",
            checked = settings.dropLateFrames,
            onCheckedChange = onSetDropLateFrames,
            testTag = "toggle_drop_late_frames"
        )
        SettingToggleRow(
            title = "Auto-Reconnect Live Streams",
            subtitle = "Automatically recover if a live broadcast briefly drops",
            checked = settings.autoReconnectLive,
            onCheckedChange = onSetAutoReconnect,
            testTag = "toggle_auto_reconnect"
        )
        SettingSliderRow(
            title = "Reconnect Retry Attempts",
            valueLabel = "${settings.autoReconnectRetries}×",
            value = settings.autoReconnectRetries.toFloat(),
            valueRange = 1f..10f,
            steps = 8,
            onValueChange = { onSetAutoReconnectRetries(it.roundToInt()) }
        )
        SettingSliderRow(
            title = "Network Connect Timeout",
            valueLabel = "${settings.networkTimeoutSeconds}s",
            value = settings.networkTimeoutSeconds.toFloat(),
            valueRange = 5f..45f,
            steps = 7,
            onValueChange = { onSetNetworkTimeout(it.roundToInt()) }
        )
        SettingSliderRow(
            title = "Subtitle Text Size",
            valueLabel = "${settings.subtitleTextScalePercent}%",
            value = settings.subtitleTextScalePercent.toFloat(),
            valueRange = 75f..150f,
            steps = 14,
            onValueChange = { onSetSubtitleScale(it.roundToInt()) }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))
        Text("Xtream Live Stream Format", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            XtreamStreamFormat.entries.forEach { fmt ->
                SettingChoicePill(label = fmt.label, selected = settings.xtreamStreamFormat == fmt, onClick = { onSetXtreamFormat(fmt) })
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text("Default Video Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AspectRatioMode.entries.forEach { ratio ->
                SettingChoicePill(label = ratio.label, selected = settings.aspectRatio == ratio, onClick = { onSetAspectRatio(ratio) })
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = userAgentDraft,
                onValueChange = { userAgentDraft = it },
                label = { Text("HTTP User-Agent") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onSaveUserAgent(userAgentDraft) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text("Apply")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChannelListSortingAndRemoteSection(
    settings: ReceiverSettings,
    onSetChannelSortOrder: (ChannelSortOrder) -> Unit,
    onSetShowLogos: (Boolean) -> Unit,
    onSetShowNumbers: (Boolean) -> Unit,
    onSetShowGroupCounts: (Boolean) -> Unit,
    onSetCompactRows: (Boolean) -> Unit,
    onSetAutoPlayLast: (Boolean) -> Unit,
    onSetRememberLastGroup: (Boolean) -> Unit,
    onSetOsdTimeout: (Int) -> Unit,
    onSetDialTimeoutMs: (Int) -> Unit,
    onSetRemoteKeyAction: (RemoteKeySlot, RemoteAction) -> Unit,
    onResetRemoteKeys: () -> Unit
) {
    val visualSpec = LocalReceiverVisualSpec.current
    var editingSlot by remember { mutableStateOf<RemoteKeySlot?>(null) }

    SettingsGroupCard(
        title = "CHANNEL LIST & SORTING",
        subtitle = "Control channel ordering, row density, and receiver startup behavior."
    ) {
        Text("Default Channel Sort Order", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChannelSortOrder.entries.forEach { order ->
                SettingChoicePill(
                    label = order.label,
                    selected = settings.channelSortOrder == order,
                    onClick = { onSetChannelSortOrder(order) },
                    modifier = Modifier.testTag("sort_order_${order.name}")
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            title = "Channel Numbers (001, 002…)",
            subtitle = "Show classic numbered satellite receiver indices",
            checked = settings.showChannelNumbers,
            onCheckedChange = onSetShowNumbers,
            testTag = "toggle_channel_numbers"
        )
        SettingToggleRow(
            title = "Show Channel Logos",
            subtitle = "Disable on very slow TV boxes for ultra-fast scrolling",
            checked = settings.showChannelLogos,
            onCheckedChange = onSetShowLogos,
            testTag = "toggle_channel_logos"
        )
        SettingToggleRow(
            title = "Show Group Channel Counts",
            subtitle = "Display total channel counts inside category chips",
            checked = settings.showGroupCounts,
            onCheckedChange = onSetShowGroupCounts,
            testTag = "toggle_group_counts"
        )
        SettingToggleRow(
            title = "Compact Channel Rows",
            subtitle = "Fit more channels on screen at once",
            checked = settings.compactChannelRows,
            onCheckedChange = onSetCompactRows,
            testTag = "toggle_compact_rows"
        )
        SettingToggleRow(
            title = "Auto-Tune Last Channel on Startup",
            subtitle = "Jump straight into Live TV when opening LumaTV",
            checked = settings.autoPlayLastChannel,
            onCheckedChange = onSetAutoPlayLast,
            testTag = "toggle_autoplay_last"
        )
        SettingToggleRow(
            title = "Remember Last Selected Group",
            subtitle = "Re-open your favorite category automatically",
            checked = settings.rememberLastGroup,
            onCheckedChange = onSetRememberLastGroup,
            testTag = "toggle_remember_group"
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingSliderRow(
            title = "Info Bar Auto-Hide Timer",
            valueLabel = "${settings.osdTimeoutSeconds}s",
            value = settings.osdTimeoutSeconds.toFloat(),
            valueRange = 3f..15f,
            steps = 11,
            onValueChange = { onSetOsdTimeout(it.roundToInt()) }
        )
        SettingSliderRow(
            title = "Number Key Dial Delay",
            valueLabel = "${String.format(Locale.US, "%.1f", settings.numericDialTimeoutMs / 1000f)}s",
            value = settings.numericDialTimeoutMs.toFloat(),
            valueRange = 800f..3500f,
            onValueChange = { onSetDialTimeoutMs(it.roundToInt()) },
            subtitle = "Wait time after typing channel digits (e.g. 0-4-2)"
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    SettingsGroupCard(
        title = "CUSTOM TV REMOTE KEY REMAPPING",
        subtitle = "Tap any remote key to reassign what it does while watching fullscreen Live TV."
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RemoteKeySlot.entries.forEach { slot ->
                val activeAction = settings.remoteActionFor(slot)
                val isExpanded = editingSlot == slot
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(visualSpec.rowCornerRadius))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    ReceiverFocusableCard(
                        onClick = { editingSlot = if (isExpanded) null else slot },
                        isSelected = isExpanded,
                        shape = RoundedCornerShape(visualSpec.rowCornerRadius),
                        modifier = Modifier.fillMaxWidth().testTag("remap_key_${slot.name}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = slot.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = activeAction.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (isExpanded) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            RemoteAction.entries.forEach { action ->
                                SettingChoicePill(
                                    label = action.label,
                                    selected = action == activeAction,
                                    onClick = {
                                        onSetRemoteKeyAction(slot, action)
                                        editingSlot = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onResetRemoteKeys,
            modifier = Modifier.testTag("reset_remote_keys_button")
        ) {
            Text("Reset Remote Keys to Classic Defaults")
        }
    }
}

@Composable
fun BackupAndStorageSection(
    onExportBackup: (includeCredentials: Boolean) -> Unit,
    onImportBackup: () -> Unit,
    onClearCache: () -> Unit,
    onClearWatchHistory: () -> Unit,
    onResetAllSettings: () -> Unit
) {
    var includeCredentials by remember { mutableStateOf(false) }

    SettingsGroupCard(
        title = "BACKUP, RESTORE & STORAGE",
        subtitle = "Save or move your settings and playlists between phone, tablet, and TV using Android's document picker (no broad storage permission required)."
    ) {
        SettingToggleRow(
            title = "Include Xtream Passwords in Backup",
            subtitle = "Off by default for safety. Turn on only when moving your own backup file securely.",
            checked = includeCredentials,
            onCheckedChange = { includeCredentials = it },
            testTag = "toggle_backup_credentials"
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onExportBackup(includeCredentials) },
                modifier = Modifier.weight(1f).testTag("export_backup_button")
            ) {
                Icon(imageVector = Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export Backup")
            }
            OutlinedButton(
                onClick = onImportBackup,
                modifier = Modifier.weight(1f).testTag("import_backup_button")
            ) {
                Icon(imageVector = Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore")
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onClearCache,
                modifier = Modifier.weight(1f).testTag("clear_cache_button")
            ) {
                Icon(imageVector = Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clear Cache")
            }
            OutlinedButton(
                onClick = onClearWatchHistory,
                modifier = Modifier.weight(1f).testTag("clear_history_button")
            ) {
                Text("Clear History")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onResetAllSettings,
            modifier = Modifier.fillMaxWidth().testTag("reset_all_settings_button")
        ) {
            Icon(imageVector = Icons.Rounded.SettingsBackupRestore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset All Settings & Re-Optimize")
        }
    }
}
