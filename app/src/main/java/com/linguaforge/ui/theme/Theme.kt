package com.linguaforge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = ForgePurple,
    secondary = ForgeGreen,
    tertiary = ForgePink,
    background = ForgeCanvas,
    surface = ForgeCanvas
)

private val DarkColors = darkColorScheme(
    primary = ForgePurple,
    secondary = ForgeGreen,
    tertiary = ForgePink
)

@Composable
fun LinguaForgeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
