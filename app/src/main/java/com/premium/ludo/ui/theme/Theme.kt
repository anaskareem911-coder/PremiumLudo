package com.premium.ludo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LudoColors = lightColorScheme(
    primary = Color(0xFFE85D4A),
    onPrimary = Color.White,
    secondary = Color(0xFF39A879),
    background = Color(0xFFFFF9F2),
    surface = Color.White,
    onSurface = Color(0xFF342C2A),
    onBackground = Color(0xFF342C2A),
)

@Composable
fun LudoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LudoColors,
        content = content,
    )
}
