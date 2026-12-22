package com.example.data.device

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.media.MediaCodecList
import android.os.Build
import com.example.data.local.BufferPreset
import com.example.data.local.DecoderPriority
import com.example.data.local.PerformanceMode
import com.example.data.local.ThemePaletteId
import java.util.Locale

enum class DeviceTier(val label: String, val badge: String) {
    LITE("Lite / Low-RAM", "FAST LITE"),
    BALANCED("Balanced", "BALANCED"),
    PERFORMANCE("Performance / 4K", "PRO 4K")
}

data class DeviceAnalysisReport(
    val tier: DeviceTier,
    val totalRamGb: Float,
    val availableRamGb: Float,
    val isLowRamDevice: Boolean,
    val cpuCores: Int,
    val androidVersion: String,
    val sdkInt: Int,
    val deviceClass: String, // "Android TV", "Tablet", "Phone"
    val screenResolution: String,
    val densityDpi: Int,
    val hasHardwareHevc: Boolean,
    val hasHardwareAv1: Boolean,
    val hasHardwareH264: Boolean,
    val modelLabel: String,
    val recommendedPerformanceMode: PerformanceMode,
    val recommendedReduceAnimations: Boolean,
    val recommendedImageCacheMb: Int,
    val recommendedOptimizeLogos: Boolean,
    val recommendedBufferPreset: BufferPreset,
    val recommendedDecoderPriority: DecoderPriority,
    val recommendedPrioritizeTime: Boolean,
    val recommendedDropLateFrames: Boolean,
    val recommendedCompactRows: Boolean,
    val recommendedUiScalePercent: Int,
    val recommendedOverscanDp: Int,
    val recommendedPalette: ThemePaletteId?
) {
    val summaryLine: String
        get() = buildString {
            append("${tier.label} • ${String.format(Locale.US, "%.1f", totalRamGb)} GB RAM • ")
            append("${cpuCores}-core • $deviceClass ($densityDpi dpi)")
        }

    val recommendationsList: List<String>
        get() = buildList {
            add("Performance: ${recommendedPerformanceMode.displayName}")
            add("Live Buffer: ${recommendedBufferPreset.displayName}")
            add("Decoder: ${recommendedDecoderPriority.displayName}")
            add("Image Cache Cap: ${recommendedImageCacheMb} MB")
            add("UI Scale: ${recommendedUiScalePercent}% • Overscan: ${recommendedOverscanDp}dp")
            if (recommendedReduceAnimations) add("Instant UI transitions enabled for smoother scrolling")
            if (recommendedOptimizeLogos) add("Low-RAM logo optimization enabled")
        }
}

object DeviceAnalyzer {

    fun analyze(context: Context): DeviceAnalysisReport {
        val appContext = context.applicationContext
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalRamGb = if (memInfo.totalMem > 0L) {
            memInfo.totalMem / (1024f * 1024f * 1024f)
        } else {
            2.0f
        }
        val availRamGb = if (memInfo.availMem > 0L) {
            memInfo.availMem / (1024f * 1024f * 1024f)
        } else {
            1.0f
        }
        val isLowRam = am?.isLowRamDevice == true
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        val uiModeManager = appContext.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTv = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        val dm = appContext.resources.displayMetrics
        val smallestWidthDp = (minOf(dm.widthPixels, dm.heightPixels) / dm.density).toInt()
        val deviceClass = when {
            isTv -> "Android TV"
            smallestWidthDp >= 600 -> "Tablet"
            else -> "Phone"
        }

        val codecCaps = inspectHardwareCodecs()
        val sdk = Build.VERSION.SDK_INT
        val androidVer = "Android ${Build.VERSION.RELEASE} (API $sdk)"
        val modelLabel = listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { !it.isNullOrBlank() }
            .joinToString(" ")
            .ifBlank { "Android Device" }

        val tier = when {
            isLowRam || totalRamGb <= 2.6f || cpuCores <= 4 && totalRamGb <= 3.5f || sdk <= Build.VERSION_CODES.P ->
                DeviceTier.LITE
            totalRamGb >= 5.5f && cpuCores >= 6 && (codecCaps.hevc || codecCaps.av1) ->
                DeviceTier.PERFORMANCE
            else -> DeviceTier.BALANCED
        }

        return when (tier) {
            DeviceTier.LITE -> DeviceAnalysisReport(
                tier = tier,
                totalRamGb = totalRamGb,
                availableRamGb = availRamGb,
                isLowRamDevice = isLowRam,
                cpuCores = cpuCores,
                androidVersion = androidVer,
                sdkInt = sdk,
                deviceClass = deviceClass,
                screenResolution = "${dm.widthPixels}×${dm.heightPixels}",
                densityDpi = dm.densityDpi,
                hasHardwareHevc = codecCaps.hevc,
                hasHardwareAv1 = codecCaps.av1,
                hasHardwareH264 = codecCaps.h264,
                modelLabel = modelLabel,
                recommendedPerformanceMode = PerformanceMode.ULTRA_LITE,
                recommendedReduceAnimations = true,
                recommendedImageCacheMb = 20,
                recommendedOptimizeLogos = true,
                recommendedBufferPreset = BufferPreset.FAST_ZAP,
                recommendedDecoderPriority = DecoderPriority.HARDWARE_ONLY,
                recommendedPrioritizeTime = true,
                recommendedDropLateFrames = true,
                recommendedCompactRows = true,
                recommendedUiScalePercent = if (isTv) 110 else 95,
                recommendedOverscanDp = if (isTv) 12 else 0,
                recommendedPalette = ThemePaletteId.ULTRA_LITE_FLAT
            )

            DeviceTier.BALANCED -> DeviceAnalysisReport(
                tier = tier,
                totalRamGb = totalRamGb,
                availableRamGb = availRamGb,
                isLowRamDevice = isLowRam,
                cpuCores = cpuCores,
                androidVersion = androidVer,
                sdkInt = sdk,
                deviceClass = deviceClass,
                screenResolution = "${dm.widthPixels}×${dm.heightPixels}",
                densityDpi = dm.densityDpi,
                hasHardwareHevc = codecCaps.hevc,
                hasHardwareAv1 = codecCaps.av1,
                hasHardwareH264 = codecCaps.h264,
                modelLabel = modelLabel,
                recommendedPerformanceMode = PerformanceMode.BALANCED,
                recommendedReduceAnimations = false,
                recommendedImageCacheMb = 48,
                recommendedOptimizeLogos = false,
                recommendedBufferPreset = BufferPreset.BALANCED,
                recommendedDecoderPriority = DecoderPriority.HARDWARE_FALLBACK,
                recommendedPrioritizeTime = true,
                recommendedDropLateFrames = true,
                recommendedCompactRows = false,
                recommendedUiScalePercent = if (isTv) 115 else 100,
                recommendedOverscanDp = if (isTv) 8 else 0,
                recommendedPalette = null // Preserve current clean theme palette
            )

            DeviceTier.PERFORMANCE -> DeviceAnalysisReport(
                tier = tier,
                totalRamGb = totalRamGb,
                availableRamGb = availRamGb,
                isLowRamDevice = isLowRam,
                cpuCores = cpuCores,
                androidVersion = androidVer,
                sdkInt = sdk,
                deviceClass = deviceClass,
                screenResolution = "${dm.widthPixels}×${dm.heightPixels}",
                densityDpi = dm.densityDpi,
                hasHardwareHevc = codecCaps.hevc,
                hasHardwareAv1 = codecCaps.av1,
                hasHardwareH264 = codecCaps.h264,
                modelLabel = modelLabel,
                recommendedPerformanceMode = PerformanceMode.HIGH_QUALITY,
                recommendedReduceAnimations = false,
                recommendedImageCacheMb = 96,
                recommendedOptimizeLogos = false,
                recommendedBufferPreset = BufferPreset.STABLE,
                recommendedDecoderPriority = DecoderPriority.HARDWARE_FALLBACK,
                recommendedPrioritizeTime = false,
                recommendedDropLateFrames = true,
                recommendedCompactRows = false,
                recommendedUiScalePercent = if (isTv) 115 else 100,
                recommendedOverscanDp = if (isTv) 8 else 0,
                recommendedPalette = null
            )
        }
    }

    private data class HardwareCodecFlags(
        val h264: Boolean,
        val hevc: Boolean,
        val av1: Boolean
    )

    private fun inspectHardwareCodecs(): HardwareCodecFlags {
        var h264 = false
        var hevc = false
        var av1 = false
        runCatching {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            for (info in list) {
                if (info.isEncoder) continue
                val isSoftware = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.isSoftwareOnly
                } else {
                    val lower = info.name.lowercase(Locale.US)
                    lower.startsWith("omx.google.") || lower.startsWith("c2.android.")
                }
                if (isSoftware) continue
                for (type in info.supportedTypes) {
                    when (type.lowercase(Locale.US)) {
                        "video/avc" -> h264 = true
                        "video/hevc" -> hevc = true
                        "video/av01" -> av1 = true
                    }
                }
            }
        }
        return HardwareCodecFlags(h264 = h264, hevc = hevc, av1 = av1)
    }
}
