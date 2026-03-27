package com.sobuu.ghostpoll.features.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class SettingsViewModel : ViewModel() {
    var locale by mutableStateOf("en")
        private set

    val isSimulationEnabled get() = com.sobuu.ghostpoll.SimulationConfig.isEnabled

    fun setLocale(code: String) {
        locale = code
    }

    fun setSimulationEnabled(enabled: Boolean) {
        com.sobuu.ghostpoll.SimulationConfig.isEnabled = enabled
    }
}
