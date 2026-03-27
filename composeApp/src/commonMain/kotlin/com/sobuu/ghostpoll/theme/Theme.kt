package com.sobuu.ghostpoll.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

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

@Composable
fun GhostPollTheme(
    locale: String = "en",
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = AppTypography(locale = locale),
        content = content
    )
}