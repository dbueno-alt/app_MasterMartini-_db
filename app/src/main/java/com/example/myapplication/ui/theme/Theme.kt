package com.example.myapplication.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = VerdeMartini,
    secondary = DoradoMartini,
    tertiary = RojoMartini,
    background = Blanco,
    surface = Blanco,
    onPrimary = Blanco,
    onSecondary = NegroMartini,
    onBackground = NegroMartini,
    onSurface = NegroMartini
)

private val DarkColorScheme = darkColorScheme(
    primary = VerdeMartini,
    secondary = DoradoMartini,
    tertiary = RojoMartini,
    background = Color(0xFF121414),
    surface = Color(0xFF1B1F1E),
    onPrimary = Blanco,
    onSecondary = NegroMartini,
    onBackground = Blanco,
    onSurface = Blanco
)

@Composable
fun MasterMartiniTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        content = content
    )
}