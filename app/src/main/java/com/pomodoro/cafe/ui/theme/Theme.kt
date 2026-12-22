package com.pomodoro.cafe.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// p3R 简约风格配色
val CreamBg = Color(0xFFFAF6F0)
val TomatoRed = Color(0xFFE85D4A)
val TomatoRedDark = Color(0xFFC94A38)
val TeaGreen = Color(0xFF7FA98B)
val CoffeeBrown = Color(0xFF6B4F3F)
val TextPrimary = Color(0xFF3A2E2A)
val TextSecondary = Color(0xFF8A7A70)
val CardWhite = Color(0xFFFFFFFF)
val AccentGold = Color(0xFFE8B84B)

private val LightColors = lightColorScheme(
    primary = TomatoRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE0D6),
    onPrimaryContainer = TomatoRedDark,
    secondary = TeaGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EFE7),
    onSecondaryContainer = CoffeeBrown,
    tertiary = AccentGold,
    background = CreamBg,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF2ECE4),
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFFD8CFC5),
)

@Composable
fun PomodoroCafeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
