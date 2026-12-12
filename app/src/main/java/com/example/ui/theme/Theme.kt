package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val WallCraftDarkColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = SolarAmberDark,
    primaryContainer = SolarAmberContainer,
    onPrimaryContainer = OnSolarAmberContainer,
    secondary = ElectricCyan,
    onSecondary = ElectricCyanDark,
    secondaryContainer = ElectricCyanContainer,
    onSecondaryContainer = OnElectricCyanContainer,
    tertiary = NebulaViolet,
    onTertiary = NebulaVioletDark,
    tertiaryContainer = NebulaVioletContainer,
    onTertiaryContainer = OnNebulaVioletContainer,
    background = ObsidianVoid,
    onBackground = CrispIce,
    surface = StudioSurface,
    onSurface = CrispIce,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = CoolSlate,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHighest,
    surfaceContainerHighest = StudioSurfaceHighest,
    outline = StudioOutline,
    outlineVariant = StudioOutlineVariant,
    error = StudioError,
    onError = StudioOnError,
    errorContainer = StudioErrorContainer,
    onErrorContainer = StudioOnErrorContainer
)

private val WallCraftShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun WallCraftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WallCraftDarkColorScheme,
        typography = AppTypography,
        shapes = WallCraftShapes,
        content = content
    )
}
