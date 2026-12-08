package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.AnisThemeMode

private val CyberCyanScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = SpaceObsidian,
    primaryContainer = Color(0xFF06384B),
    onPrimaryContainer = CyberCyan,
    secondary = ElectricBlue,
    onSecondary = StarlightWhite,
    secondaryContainer = Color(0xFF0E2954),
    onSecondaryContainer = ElectricBlueBright,
    tertiary = NeuralViolet,
    onTertiary = StarlightWhite,
    tertiaryContainer = Color(0xFF28194E),
    onTertiaryContainer = NeuralVioletSoft,
    background = SpaceObsidian,
    onBackground = StarlightWhite,
    surface = DeepNavySurface,
    onSurface = StarlightWhite,
    surfaceVariant = GlassPanelSurface,
    onSurfaceVariant = MistSlate,
    outline = GlassBorder,
    error = CrimsonAlert,
    onError = StarlightWhite
)

private val ElectricBlueScheme = darkColorScheme(
    primary = ElectricBlueBright,
    onPrimary = SpaceObsidian,
    primaryContainer = Color(0xFF0D2B63),
    onPrimaryContainer = Color(0xFFB3D1FF),
    secondary = CyberCyan,
    onSecondary = SpaceObsidian,
    secondaryContainer = Color(0xFF063547),
    onSecondaryContainer = CyberCyan,
    tertiary = NeuralViolet,
    onTertiary = StarlightWhite,
    background = SpaceObsidian,
    onBackground = StarlightWhite,
    surface = DeepNavySurface,
    onSurface = StarlightWhite,
    surfaceVariant = GlassPanelSurface,
    onSurfaceVariant = MistSlate,
    outline = GlassBorder,
    error = CrimsonAlert,
    onError = StarlightWhite
)

private val NeuralVioletScheme = darkColorScheme(
    primary = NeuralVioletSoft,
    onPrimary = SpaceObsidian,
    primaryContainer = Color(0xFF2E1A5E),
    onPrimaryContainer = NeuralVioletSoft,
    secondary = CyberCyan,
    onSecondary = SpaceObsidian,
    secondaryContainer = Color(0xFF083247),
    onSecondaryContainer = CyberCyan,
    tertiary = ElectricBlueBright,
    onTertiary = StarlightWhite,
    background = SpaceObsidian,
    onBackground = StarlightWhite,
    surface = DeepNavySurface,
    onSurface = StarlightWhite,
    surfaceVariant = GlassPanelSurface,
    onSurfaceVariant = MistSlate,
    outline = GlassBorder,
    error = CrimsonAlert,
    onError = StarlightWhite
)

val AnisShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AnisTheme(
    themeMode: AnisThemeMode = AnisThemeMode.CYBER_CYAN,
    content: @Composable () -> Unit
) {
    val scheme = when (themeMode) {
        AnisThemeMode.CYBER_CYAN -> CyberCyanScheme
        AnisThemeMode.ELECTRIC_BLUE -> ElectricBlueScheme
        AnisThemeMode.NEURAL_VIOLET -> NeuralVioletScheme
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = AnisTypography,
        shapes = AnisShapes,
        content = content
    )
}
