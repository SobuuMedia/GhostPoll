package com.sobuu.ghostpoll.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.sobuu.ghostpoll.ThemeConfig

val LightColorScheme = lightColorScheme(
    primary = Cerulean,
    onPrimary = GhostWhite,
    secondary = LightBlue,
    onSecondary = GhostWhite,
    tertiary = RichBlack,
    error = Bittersweet,
    onError = GhostWhite,
    background = GhostWhite,
)

val DarkColorScheme = darkColorScheme(
    primary = CeruleanLight,
    onPrimary = RichBlack,
    secondary = LightBlue,
    onSecondary = RichBlack,
    tertiary = GhostWhite,
    error = Bittersweet,
    onError = GhostWhite,
    background = RichBlack,
    onBackground = GhostWhite,
    surface = DarkSurface,
    onSurface = GhostWhite,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = GhostWhite,
)

@Composable
fun GhostPollTheme(
    locale: String = "en",
    content: @Composable () -> Unit
) {
    val isDarkMode = ThemeConfig.isDarkMode
    MaterialTheme(
        colorScheme = if (isDarkMode) DarkColorScheme else LightColorScheme,
        typography = AppTypography(locale = locale),
        content = content
    )
}