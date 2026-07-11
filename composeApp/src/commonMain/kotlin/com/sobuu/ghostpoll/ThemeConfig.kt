package com.sobuu.ghostpoll

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Global theme flag backed by Compose snapshot state so that any
 * composable is automatically notified when the user toggles dark mode.
 */
object ThemeConfig {
    var isDarkMode by mutableStateOf(false)
        internal set
}
