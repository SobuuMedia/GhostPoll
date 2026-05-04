package com.sobuu.ghostpoll.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.sobuu.ghostpoll.ThemeConfig

val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    secondary = LightBlue,
    onSecondary = TealOnPrimary,
    tertiary = TextPrimary,
    error = DangerRed,
    onError = TealOnPrimary,
    background = GrayBackground,
    onBackground = TextPrimary,
    surface = WhiteSurface,
    onSurface = TextPrimary,
    surfaceVariant = GrayTrack,
    onSurfaceVariant = TextSecondary,
)

val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryLight,
    onPrimary = SidebarBackground,
    secondary = DarkSurfaceVariant,
    onSecondary = TextPrimaryDark,
    tertiary = TextPrimaryDark,
    error = DangerRedDark,
    onError = TealOnPrimary,
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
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
