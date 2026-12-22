package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.local.ThemePaletteId

data class ThemeSwatchColors(
    val background: Color,
    val surface: Color,
    val primary: Color,
    val secondary: Color,
    val onSurface: Color
)

private fun buildDarkPalette(
    bg: Color,
    surfaceLow: Color,
    surface: Color,
    surfaceHigh: Color,
    outline: Color,
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    secondaryContainer: Color,
    tertiary: Color,
    textPrimary: Color,
    textSecondary: Color,
    error: Color = SignalCrimson
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = bg,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = textPrimary,
    tertiary = tertiary,
    onTertiary = bg,
    background = bg,
    onBackground = textPrimary,
    surface = surface,
    onSurface = textPrimary,
    surfaceVariant = surfaceHigh,
    onSurfaceVariant = textSecondary,
    surfaceContainerLowest = bg,
    surfaceContainerLow = surfaceLow,
    surfaceContainer = surface,
    surfaceContainerHigh = surfaceHigh,
    surfaceContainerHighest = surfaceHigh,
    outline = outline,
    outlineVariant = outline.copy(alpha = 0.55f),
    error = error,
    onError = Color.White
)

private fun buildLightPalette(
    bg: Color,
    surfaceLow: Color,
    surface: Color,
    surfaceHigh: Color,
    outline: Color,
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    secondaryContainer: Color,
    tertiary: Color,
    textPrimary: Color,
    textSecondary: Color,
    error: Color = Color(0xFFBA1A1A)
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = Color.White,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = textPrimary,
    tertiary = tertiary,
    onTertiary = Color.White,
    background = bg,
    onBackground = textPrimary,
    surface = surface,
    onSurface = textPrimary,
    surfaceVariant = surfaceHigh,
    onSurfaceVariant = textSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = surfaceLow,
    surfaceContainer = surface,
    surfaceContainerHigh = surfaceHigh,
    surfaceContainerHighest = surfaceHigh,
    outline = outline,
    outlineVariant = outline.copy(alpha = 0.45f),
    error = error,
    onError = Color.White
)

private val OsdMidnightScheme = buildDarkPalette(
    bg = OsdMidnightBg,
    surfaceLow = OsdMidnightSurfaceLow,
    surface = OsdMidnightSurface,
    surfaceHigh = OsdMidnightSurfaceHigh,
    outline = OsdMidnightBorder,
    primary = OsdGoldProgramme,
    onPrimary = Color(0xFF1A1202),
    primaryContainer = OsdSlateHighlight,
    onPrimaryContainer = OsdTextPrimary,
    secondary = OsdCyanAccent,
    secondaryContainer = Color(0xFF132D42),
    tertiary = SignalEmerald,
    textPrimary = OsdTextPrimary,
    textSecondary = OsdTextSecondary
)

private val Mol3ObsidianScheme = buildDarkPalette(
    bg = Mol3Bg,
    surfaceLow = Mol3SurfaceLow,
    surface = Mol3Surface,
    surfaceHigh = Mol3SurfaceHigh,
    outline = Mol3Border,
    primary = Mol3SkyPrimary,
    onPrimary = Mol3SkyOnPrimary,
    primaryContainer = Mol3SkyContainer,
    onPrimaryContainer = Mol3SkyOnContainer,
    secondary = Color(0xFF93C5FD),
    secondaryContainer = Color(0xFF172C47),
    tertiary = Mol3EmeraldLive,
    textPrimary = Mol3TextPrimary,
    textSecondary = Mol3TextSecondary
)

private val MagPortalBlueScheme = buildDarkPalette(
    bg = MagDeepNavy,
    surfaceLow = MagPanelNavy,
    surface = MagSurface,
    surfaceHigh = MagSurfaceHigh,
    outline = MagBorder,
    primary = MagAzurePrimary,
    onPrimary = MagOnAzure,
    primaryContainer = MagAzureContainer,
    onPrimaryContainer = MagTextPrimary,
    secondary = MagGoldAccent,
    secondaryContainer = Color(0xFF3E340A),
    tertiary = SignalEmerald,
    textPrimary = MagTextPrimary,
    textSecondary = MagTextSecondary
)

private val VelvetSmokeScheme = buildDarkPalette(
    bg = VelvetBg,
    surfaceLow = VelvetSurfaceLow,
    surface = VelvetSurface,
    surfaceHigh = VelvetSurfaceHigh,
    outline = VelvetBorder,
    primary = VelvetWhitePrimary,
    onPrimary = VelvetOnWhite,
    primaryContainer = VelvetWhiteContainer,
    onPrimaryContainer = VelvetTextPrimary,
    secondary = VelvetIceSecondary,
    secondaryContainer = Color(0xFF143145),
    tertiary = SignalEmerald,
    textPrimary = VelvetTextPrimary,
    textSecondary = VelvetTextSecondary
)

private val HorizonSlateScheme = buildDarkPalette(
    bg = HorizonBg,
    surfaceLow = HorizonSurfaceLow,
    surface = HorizonSurface,
    surfaceHigh = HorizonSurfaceHigh,
    outline = HorizonBorder,
    primary = HorizonTealPrimary,
    onPrimary = HorizonOnTeal,
    primaryContainer = HorizonTealContainer,
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = HorizonAmberSecondary,
    secondaryContainer = Color(0xFF3D2A07),
    tertiary = SignalEmerald,
    textPrimary = HorizonTextPrimary,
    textSecondary = HorizonTextSecondary
)

private val PureOledScheme = buildDarkPalette(
    bg = Color(0xFF000000),
    surfaceLow = Color(0xFF090A0D),
    surface = Color(0xFF101217),
    surfaceHigh = Color(0xFF1A1E26),
    outline = Color(0xFF323947),
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF041D36),
    primaryContainer = Color(0xFF142F4D),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFFBBF24),
    secondaryContainer = Color(0xFF3B2B08),
    tertiary = SignalEmerald,
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFF9CA3AF)
)

private val UltraLiteFlatScheme = buildDarkPalette(
    bg = Color(0xFF111317),
    surfaceLow = Color(0xFF16191F),
    surface = Color(0xFF1C2028),
    surfaceHigh = Color(0xFF262C36),
    outline = Color(0xFF3E4654),
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF051C36),
    primaryContainer = Color(0xFF1B3452),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFFCD34D),
    secondaryContainer = Color(0xFF3D310B),
    tertiary = SignalEmerald,
    textPrimary = Color(0xFFECEFF4),
    textSecondary = Color(0xFF9CA4B2)
)

private val CleanDaylightScheme = buildLightPalette(
    bg = Color(0xFFF5F7FB),
    surfaceLow = Color(0xFFFFFFFF),
    surface = Color(0xFFECF0F6),
    surfaceHigh = Color(0xFFDFE6F0),
    outline = Color(0xFFB3BFCF),
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0E2A6B),
    secondary = Color(0xFFB45309),
    secondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF15803D),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF4B5563)
)

fun colorSchemeForPalette(palette: ThemePaletteId): ColorScheme = when (palette) {
    ThemePaletteId.OSD_MIDNIGHT -> OsdMidnightScheme
    ThemePaletteId.MOL3_OBSIDIAN -> Mol3ObsidianScheme
    ThemePaletteId.MAG_PORTAL_BLUE -> MagPortalBlueScheme
    ThemePaletteId.VELVET_SMOKE -> VelvetSmokeScheme
    ThemePaletteId.HORIZON_SLATE -> HorizonSlateScheme
    ThemePaletteId.PURE_OLED -> PureOledScheme
    ThemePaletteId.ULTRA_LITE_FLAT -> UltraLiteFlatScheme
    ThemePaletteId.CLEAN_DAYLIGHT -> CleanDaylightScheme
}

fun swatchForPalette(palette: ThemePaletteId): ThemeSwatchColors {
    val cs = colorSchemeForPalette(palette)
    return ThemeSwatchColors(
        background = cs.background,
        surface = cs.surface,
        primary = cs.primary,
        secondary = cs.secondary,
        onSurface = cs.onSurface
    )
}
