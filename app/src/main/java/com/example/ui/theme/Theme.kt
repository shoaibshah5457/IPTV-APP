package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.DeviceScreenMode
import com.example.data.local.ReceiverThemeStyle
import com.example.data.local.ThemePaletteId

data class ReceiverVisualSpec(
    val style: ReceiverThemeStyle,
    val palette: ThemePaletteId,
    val panelCornerRadius: Dp,
    val rowCornerRadius: Dp,
    val channelPrefix: String,
    val osdBorderWidth: Dp,
    val osdBackgroundAlpha: Float,
    val headerGradientStart: Color,
    val headerGradientEnd: Color,
    val isLiteVisuals: Boolean = false
)

val LocalReceiverVisualSpec = staticCompositionLocalOf {
    ReceiverVisualSpec(
        style = ReceiverThemeStyle.CLASSIC_FLOATING_OSD,
        palette = ThemePaletteId.OSD_MIDNIGHT,
        panelCornerRadius = 6.dp,
        rowCornerRadius = 4.dp,
        channelPrefix = "",
        osdBorderWidth = 1.5.dp,
        osdBackgroundAlpha = 0.94f,
        headerGradientStart = OsdMidnightSurfaceLow,
        headerGradientEnd = OsdMidnightSurface,
        isLiteVisuals = false
    )
}

val LocalDeviceScreenMode = staticCompositionLocalOf { DeviceScreenMode.AUTO }

fun DeviceScreenMode.resolveIsWide(availableWidth: Dp, autoBreakpoint: Dp = 680.dp): Boolean = when (this) {
    DeviceScreenMode.PHONE -> false
    DeviceScreenMode.TABLET -> availableWidth >= 460.dp
    DeviceScreenMode.TV -> true
    DeviceScreenMode.AUTO -> availableWidth >= autoBreakpoint
}

fun DeviceScreenMode.resolveTileColumns(availableWidth: Dp): Int = when (this) {
    DeviceScreenMode.PHONE -> 1
    DeviceScreenMode.TABLET -> if (availableWidth >= 680.dp) 2 else 1
    DeviceScreenMode.TV -> if (availableWidth >= 960.dp) 3 else 2
    DeviceScreenMode.AUTO -> when {
        availableWidth >= 960.dp -> 3
        availableWidth >= 620.dp -> 2
        else -> 1
    }
}

fun DeviceScreenMode.resolveMovieTileMinWidth(): Dp = when (this) {
    DeviceScreenMode.PHONE -> 128.dp
    DeviceScreenMode.TABLET -> 156.dp
    DeviceScreenMode.TV -> 182.dp
    DeviceScreenMode.AUTO -> 146.dp
}

private fun shapesForStyle(style: ReceiverThemeStyle, isLite: Boolean): Shapes = when {
    isLite -> Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(10.dp),
        extraLarge = RoundedCornerShape(12.dp)
    )
    style == ReceiverThemeStyle.CLASSIC_FLOATING_OSD -> Shapes(
        extraSmall = RoundedCornerShape(2.dp),
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(6.dp),
        large = RoundedCornerShape(8.dp),
        extraLarge = RoundedCornerShape(10.dp)
    )
    style == ReceiverThemeStyle.MAG_TV_BOX -> Shapes(
        extraSmall = RoundedCornerShape(2.dp),
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(6.dp),
        large = RoundedCornerShape(8.dp),
        extraLarge = RoundedCornerShape(10.dp)
    )
    style == ReceiverThemeStyle.VELVET_GLASS -> Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )
    else -> Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(18.dp),
        extraLarge = RoundedCornerShape(22.dp)
    )
}

private fun visualSpecForStyle(
    style: ReceiverThemeStyle,
    palette: ThemePaletteId,
    scheme: ColorScheme,
    isLite: Boolean
): ReceiverVisualSpec = when (style) {
    ReceiverThemeStyle.CLASSIC_FLOATING_OSD -> ReceiverVisualSpec(
        style = style,
        palette = palette,
        panelCornerRadius = 6.dp,
        rowCornerRadius = 3.dp,
        channelPrefix = "",
        osdBorderWidth = 1.5.dp,
        osdBackgroundAlpha = if (isLite) 0.98f else 0.94f,
        headerGradientStart = scheme.surfaceContainerLow,
        headerGradientEnd = scheme.surfaceContainer,
        isLiteVisuals = isLite
    )
    ReceiverThemeStyle.MYTVONLINE_3 -> ReceiverVisualSpec(
        style = style,
        palette = palette,
        panelCornerRadius = if (isLite) 10.dp else 16.dp,
        rowCornerRadius = if (isLite) 6.dp else 10.dp,
        channelPrefix = "",
        osdBorderWidth = 1.dp,
        osdBackgroundAlpha = if (isLite) 0.96f else 0.92f,
        headerGradientStart = scheme.surfaceContainerLow,
        headerGradientEnd = scheme.surfaceContainer,
        isLiteVisuals = isLite
    )
    ReceiverThemeStyle.MAG_TV_BOX -> ReceiverVisualSpec(
        style = style,
        palette = palette,
        panelCornerRadius = 4.dp,
        rowCornerRadius = 3.dp,
        channelPrefix = "",
        osdBorderWidth = 1.dp,
        osdBackgroundAlpha = 0.96f,
        headerGradientStart = scheme.surfaceContainer,
        headerGradientEnd = scheme.surfaceContainerLow,
        isLiteVisuals = isLite
    )
    ReceiverThemeStyle.VELVET_GLASS -> ReceiverVisualSpec(
        style = style,
        palette = palette,
        panelCornerRadius = if (isLite) 14.dp else 24.dp,
        rowCornerRadius = if (isLite) 10.dp else 14.dp,
        channelPrefix = "",
        osdBorderWidth = 1.dp,
        osdBackgroundAlpha = if (isLite) 0.95f else 0.86f,
        headerGradientStart = scheme.surfaceContainerLow,
        headerGradientEnd = scheme.surfaceContainer,
        isLiteVisuals = isLite
    )
    ReceiverThemeStyle.HORIZON_GUIDE -> ReceiverVisualSpec(
        style = style,
        palette = palette,
        panelCornerRadius = if (isLite) 10.dp else 16.dp,
        rowCornerRadius = if (isLite) 8.dp else 12.dp,
        channelPrefix = "",
        osdBorderWidth = 1.dp,
        osdBackgroundAlpha = if (isLite) 0.96f else 0.93f,
        headerGradientStart = scheme.surfaceContainerLow,
        headerGradientEnd = scheme.surfaceContainer,
        isLiteVisuals = isLite
    )
}

@Composable
fun SatBoxTheme(
    themeStyle: ReceiverThemeStyle = ReceiverThemeStyle.CLASSIC_FLOATING_OSD,
    themePalette: ThemePaletteId = ThemePaletteId.OSD_MIDNIGHT,
    deviceScreenMode: DeviceScreenMode = DeviceScreenMode.AUTO,
    uiScalePercent: Int = 100,
    fontScalePercent: Int = 100,
    isLiteVisuals: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, uiScalePercent, fontScalePercent) {
        val uiMult = (uiScalePercent.coerceIn(70, 150)) / 100f
        val fontMult = (fontScalePercent.coerceIn(85, 135)) / 100f
        Density(
            density = baseDensity.density * uiMult,
            fontScale = baseDensity.fontScale * fontMult
        )
    }

    val colorScheme = remember(themePalette) {
        colorSchemeForPalette(themePalette)
    }

    val visualSpec = remember(themeStyle, themePalette, colorScheme, isLiteVisuals) {
        visualSpecForStyle(themeStyle, themePalette, colorScheme, isLiteVisuals)
    }

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalReceiverVisualSpec provides visualSpec,
        LocalDeviceScreenMode provides deviceScreenMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SatBoxTypography,
            shapes = shapesForStyle(themeStyle, isLiteVisuals),
            content = content
        )
    }
}
