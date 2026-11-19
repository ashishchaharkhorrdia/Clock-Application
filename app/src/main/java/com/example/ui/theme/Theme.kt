package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DeskClockColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    secondary = Color(0xFF00E5FF),
    onSecondary = Color.Black,
    background = Color(0xFF030306),
    onBackground = Color.White,
    surface = Color(0xFF08080E),
    onSurface = Color.White
)

@Composable
fun PrismClockTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DeskClockColorScheme,
        typography = Typography,
        content = content
    )
}
