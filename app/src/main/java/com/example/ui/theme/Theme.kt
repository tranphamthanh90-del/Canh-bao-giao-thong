package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.AppThemeMode

@Immutable
data class CockpitPalette(
    val mode: AppThemeMode,
    val background: Color,
    val backgroundGradientEnd: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val chromeBar: Color,
    val outline: Color,
    val outlineSubtle: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentOnContainer: Color,
    val secondary: Color,
    val secondaryDeep: Color,
    val primaryAction: Color,
    val caution: Color,
    val cautionDeep: Color,
    val cautionOnContainer: Color,
    val danger: Color,
    val dangerDeep: Color,
    val simAccent: Color,
    val simDeep: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val onAccent: Color,
    val isGlass: Boolean = false
)

val DefaultCockpitPalette = CockpitPalette(
    mode = AppThemeMode.DEFAULT,
    background = CockpitObsidian,
    backgroundGradientEnd = CockpitObsidian,
    surface = CockpitSurface,
    surfaceHigh = CockpitSurfaceHigh,
    chromeBar = CockpitSurface,
    outline = CockpitOutline,
    outlineSubtle = CockpitOutlineSubtle,
    accent = EmeraldSafe,
    accentDeep = EmeraldSafeDeep,
    accentOnContainer = EmeraldOnContainer,
    secondary = TelemetryCyan,
    secondaryDeep = TelemetryCyanDeep,
    primaryAction = TelemetryBlue,
    caution = AmberCaution,
    cautionDeep = AmberCautionDeep,
    cautionOnContainer = AmberOnContainer,
    danger = CrimsonAlert,
    dangerDeep = CrimsonAlertDeep,
    simAccent = SimIndigo,
    simDeep = SimIndigoDeep,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    onAccent = CockpitObsidian,
    isGlass = false
)

val TerracottaCockpitPalette = CockpitPalette(
    mode = AppThemeMode.TERRACOTTA,
    background = TerracottaBg,
    backgroundGradientEnd = TerracottaBgEnd,
    surface = TerracottaSurface,
    surfaceHigh = TerracottaSurfaceHigh,
    chromeBar = TerracottaSurface,
    outline = TerracottaOutline,
    outlineSubtle = TerracottaOutlineSubtle,
    accent = TerracottaAccent,
    accentDeep = TerracottaAccentDeep,
    accentOnContainer = TerracottaOnContainer,
    secondary = TerracottaSand,
    secondaryDeep = TerracottaSandDeep,
    primaryAction = Color(0xFFC85A38),
    caution = AmberCaution,
    cautionDeep = Color(0xFF472C0D),
    cautionOnContainer = AmberOnContainer,
    danger = CrimsonAlert,
    dangerDeep = Color(0xFF541414),
    simAccent = Color(0xFFE9A882),
    simDeep = Color(0xFF3E2419),
    textPrimary = TerracottaTextPrimary,
    textSecondary = TerracottaTextSecondary,
    textMuted = TerracottaTextMuted,
    onAccent = TerracottaBg,
    isGlass = false
)

val GlassCockpitPalette = CockpitPalette(
    mode = AppThemeMode.GLASS,
    background = GlassBgTop,
    backgroundGradientEnd = GlassBgBottom,
    surface = GlassSurface,
    surfaceHigh = GlassSurfaceHigh,
    chromeBar = GlassChromeBar,
    outline = GlassOutline,
    outlineSubtle = GlassOutlineSubtle,
    accent = GlassAccent,
    accentDeep = GlassAccentDeep,
    accentOnContainer = GlassOnContainer,
    secondary = GlassCyan,
    secondaryDeep = GlassCyanDeep,
    primaryAction = Color(0xFF0284C7),
    caution = AmberCaution,
    cautionDeep = Color(0x52D97706),
    cautionOnContainer = AmberOnContainer,
    danger = CrimsonAlert,
    dangerDeep = Color(0x58DC2626),
    simAccent = Color(0xFFA5B4FC),
    simDeep = Color(0x4A4F46E5),
    textPrimary = TextPrimary,
    textSecondary = GlassTextSecondary,
    textMuted = GlassTextMuted,
    onAccent = GlassBgTop,
    isGlass = true
)

val LocalCockpitColors = staticCompositionLocalOf { DefaultCockpitPalette }

object VietDriveTheme {
    val colors: CockpitPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalCockpitColors.current
}

fun paletteFor(mode: AppThemeMode): CockpitPalette = when (mode) {
    AppThemeMode.DEFAULT -> DefaultCockpitPalette
    AppThemeMode.TERRACOTTA -> TerracottaCockpitPalette
    AppThemeMode.GLASS -> GlassCockpitPalette
}

@Composable
fun VietDriveGuardTheme(
    themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeMode)
    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentDeep,
        onPrimaryContainer = palette.accentOnContainer,
        secondary = palette.secondary,
        onSecondary = palette.onAccent,
        secondaryContainer = palette.secondaryDeep,
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.caution,
        onTertiary = palette.onAccent,
        tertiaryContainer = palette.cautionDeep,
        onTertiaryContainer = palette.cautionOnContainer,
        error = palette.danger,
        onError = SignWhite,
        errorContainer = palette.dangerDeep,
        onErrorContainer = SignWhite,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceHigh,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.outline,
        outlineVariant = palette.outlineSubtle
    )

    CompositionLocalProvider(LocalCockpitColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VietDriveTypography,
            content = content
        )
    }
}
