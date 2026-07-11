package com.sobuu.ghostpoll

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Global simulation flag backed by Compose snapshot state so that any
 * composable or `snapshotFlow` observer is automatically notified when
 * the value changes (e.g. when the user flips the toggle in Settings).
 */
object SimulationConfig {
    var isEnabled by mutableStateOf(false)
        internal set
}
