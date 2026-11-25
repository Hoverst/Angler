package com.example.angler.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = DarkTeal,
    secondary = Accent,
    tertiary = DarkGreen,
    background = Background,
    surface = Background,
    onPrimary = White,
    onSecondary = DarkTeal,
    onTertiary = White,
    onBackground = DarkTeal,
    onSurface = DarkTeal
)

@Composable
fun AnglerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
