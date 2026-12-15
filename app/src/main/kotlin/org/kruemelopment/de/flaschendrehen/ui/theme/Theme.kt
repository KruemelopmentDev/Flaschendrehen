package org.kruemelopment.de.flaschendrehen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LoungeDarkColorScheme = darkColorScheme(
    primary = AmberPrimaryDark,
    onPrimary = AmberOnPrimaryDark,
    primaryContainer = AmberContainerDark,
    onPrimaryContainer = AmberOnContainerDark,
    secondary = WarmSecondaryDark,
    onSecondary = WarmOnSecondaryDark,
    secondaryContainer = WarmSecondaryContainerDark,
    onSecondaryContainer = WarmOnSecondaryContainerDark,
    tertiary = WarmTertiaryDark,
    onTertiary = WarmOnTertiaryDark,
    tertiaryContainer = WarmTertiaryContainerDark,
    onTertiaryContainer = WarmOnTertiaryContainerDark,
    background = WoodBackgroundDark,
    onBackground = WoodOnSurfaceDark,
    surface = WoodSurfaceDark,
    onSurface = WoodOnSurfaceDark,
    surfaceVariant = WoodSurfaceVariantDark,
    onSurfaceVariant = WoodOnSurfaceVariantDark,
    surfaceContainerLowest = WoodBackgroundDark,
    surfaceContainerLow = WoodSurfaceContainerLowDark,
    surfaceContainer = WoodSurfaceContainerDark,
    surfaceContainerHigh = WoodSurfaceContainerHighDark,
    surfaceContainerHighest = WoodSurfaceVariantDark,
    outline = WoodOutlineDark,
    outlineVariant = WoodOutlineVariantDark,
    error = DareColorDark,
    onError = Color(0xFF540007)
)

@Composable
fun FlaschendrehenTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LoungeDarkColorScheme,
        content = content
    )
}
