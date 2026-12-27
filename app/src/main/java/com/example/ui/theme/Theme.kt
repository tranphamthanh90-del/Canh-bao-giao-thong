package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val VietDriveDarkColorScheme = darkColorScheme(
    primary = EmeraldSafe,
    onPrimary = CockpitObsidian,
    primaryContainer = EmeraldSafeDeep,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = TelemetryCyan,
    onSecondary = CockpitObsidian,
    secondaryContainer = TelemetryCyanDeep,
    onSecondaryContainer = TextPrimary,
    tertiary = AmberCaution,
    onTertiary = CockpitObsidian,
    tertiaryContainer = AmberCautionDeep,
    onTertiaryContainer = AmberOnContainer,
    error = CrimsonAlert,
    onError = SignWhite,
    errorContainer = CrimsonAlertDeep,
    onErrorContainer = SignWhite,
    background = CockpitObsidian,
    onBackground = TextPrimary,
    surface = CockpitSurface,
    onSurface = TextPrimary,
    surfaceVariant = CockpitSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = CockpitOutline,
    outlineVariant = CockpitOutlineSubtle
)

@Composable
fun VietDriveGuardTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VietDriveDarkColorScheme,
        typography = VietDriveTypography,
        content = content
    )
}
