package com.linguaforge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = ForgeTeal,
    onPrimary = ForgeOnTeal,
    primaryContainer = Color(0xFFD3E8E4),
    onPrimaryContainer = ForgeTealDeep,
    secondary = ForgeCopper,
    onSecondary = ForgeOnTeal,
    secondaryContainer = Color(0xFFF1E2D2),
    onSecondaryContainer = ForgeCopperDeep,
    tertiary = ForgeCopperDeep,
    onTertiary = ForgeOnTeal,
    background = ForgeCanvas,
    onBackground = ForgeInk,
    surface = ForgeSurface,
    onSurface = ForgeInk,
    surfaceVariant = ForgeSurfaceVariant,
    onSurfaceVariant = ForgeInkSoft,
    surfaceContainer = Color(0xFFF1EFE8),
    surfaceContainerHigh = Color(0xFFEDEAE2),
    surfaceContainerHighest = ForgeSurfaceVariant,
    surfaceContainerLow = Color(0xFFFAF8F3),
    outline = ForgeOutline,
    outlineVariant = Color(0xFFE3DFD5),
    error = ForgeError,
    onError = ForgeOnTeal,
    errorContainer = Color(0xFFF6DEDC),
    onErrorContainer = Color(0xFF7A2B27)
)

private val DarkColors = darkColorScheme(
    primary = ForgeDarkTeal,
    onPrimary = ForgeDarkOnTeal,
    primaryContainer = Color(0xFF234E4A),
    onPrimaryContainer = Color(0xFFC8E6E1),
    secondary = ForgeDarkCopper,
    onSecondary = Color(0xFF2A1B0C),
    secondaryContainer = Color(0xFF43301E),
    onSecondaryContainer = Color(0xFFF0D6B8),
    tertiary = ForgeDarkCopper,
    onTertiary = Color(0xFF2A1B0C),
    background = ForgeDarkCanvas,
    onBackground = ForgeDarkInk,
    surface = ForgeDarkSurface,
    onSurface = ForgeDarkInk,
    surfaceVariant = ForgeDarkSurfaceVariant,
    onSurfaceVariant = ForgeDarkInkSoft,
    surfaceContainer = Color(0xFF1A232D),
    surfaceContainerHigh = Color(0xFF212C38),
    surfaceContainerHighest = ForgeDarkSurfaceVariant,
    surfaceContainerLow = Color(0xFF182029),
    outline = ForgeDarkOutline,
    outlineVariant = Color(0xFF35424E),
    error = ForgeDarkError,
    onError = Color(0xFF3B1210),
    errorContainer = Color(0xFF5A211D),
    onErrorContainer = Color(0xFFF7DAD7)
)

@Composable
fun LinguaForgeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ForgeTypography,
        shapes = ForgeShapes,
        content = content
    )
}
