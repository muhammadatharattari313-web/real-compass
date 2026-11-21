package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CompassDarkColorScheme = darkColorScheme(
    primary = NeonBlue,
    onPrimary = CrispWhite,
    primaryContainer = NeonBlueGlow,
    onPrimaryContainer = NeonBlueBright,
    secondary = CrispWhite,
    onSecondary = TrueBlack,
    secondaryContainer = GlassCardBase,
    onSecondaryContainer = CrispWhite,
    tertiary = AmberAlert,
    onTertiary = TrueBlack,
    tertiaryContainer = AmberAlertContainer,
    onTertiaryContainer = AmberAlert,
    background = TrueBlack,
    onBackground = CrispWhite,
    surface = GlassSurfaceDark,
    onSurface = CrispWhite,
    surfaceVariant = GlassCardBase,
    onSurfaceVariant = MutedSilver,
    outline = GlassCardBorder,
    outlineVariant = SubtleSlate,
    error = TacticalRed,
    onError = CrispWhite,
    errorContainer = TacticalRedContainer,
    onErrorContainer = TacticalRed,
)

@Composable
fun CompassAppTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CompassDarkColorScheme,
        typography = CompassTypography,
        content = content,
    )
}
