package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = ForestOnPrimary,
    primaryContainer = ForestPrimaryContainer,
    onPrimaryContainer = ForestOnPrimaryContainer,
    secondary = HarvestSecondary,
    onSecondary = HarvestOnSecondary,
    secondaryContainer = HarvestSecondaryContainer,
    onSecondaryContainer = HarvestOnSecondaryContainer,
    tertiary = WaterTertiary,
    onTertiary = WaterOnTertiary,
    tertiaryContainer = WaterTertiaryContainer,
    onTertiaryContainer = WaterOnTertiaryContainer,
    background = IvoryBackground,
    onBackground = CharcoalOnSurface,
    surface = IvorySurface,
    onSurface = CharcoalOnSurface,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = MossOnSurfaceVariant,
    surfaceContainerLowest = IvorySurfaceContainerLowest,
    surfaceContainerLow = IvorySurfaceContainerLow,
    surfaceContainerHigh = IvorySurfaceContainerHigh,
    outline = StoneOutline,
    outlineVariant = StoneOutlineVariant,
    error = StatusError,
    errorContainer = StatusErrorContainer
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainerHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLow,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

val AwiemsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AwiemsTheme(
    darkThemeOverride: Boolean? = null,
    languageCode: String = "en",
    content: @Composable () -> Unit
) {
    val useDark = darkThemeOverride ?: isSystemInDarkTheme()
    val isUrdu = languageCode == "ur"
    val layoutDirection = if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = if (useDark) DarkColors else LightColors,
            typography = buildAppTypography(isUrdu),
            shapes = AwiemsShapes,
            content = content
        )
    }
}
