package com.sobuu.ghostpoll.features.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.PollClient
import kotlinx.coroutines.launch

sealed class ApiKeyError {
    data object Load : ApiKeyError()
    data object Rotate : ApiKeyError()
}

class SettingsViewModel : ViewModel() {
    var locale by mutableStateOf("en")
        private set

    val isSimulationEnabled get() = com.sobuu.ghostpoll.SimulationConfig.isEnabled

    var apiKey by mutableStateOf<String?>(null)
        private set
    var isLoadingKey by mutableStateOf(false)
        private set
    var keyError by mutableStateOf<ApiKeyError?>(null)
        private set

    fun changeLocale(code: String) {
        locale = code
    }

    fun setSimulationEnabled(enabled: Boolean) {
        com.sobuu.ghostpoll.SimulationConfig.isEnabled = enabled
    }

    fun loadApiKey() {
        viewModelScope.launch {
            isLoadingKey = true
            keyError = null
            try {
                apiKey = PollClient.getApiKey().key
            } catch (e: Exception) {
                keyError = ApiKeyError.Load
            } finally {
                isLoadingKey = false
            }
        }
    }

    fun rotateApiKey() {
        viewModelScope.launch {
            isLoadingKey = true
            keyError = null
            try {
                apiKey = PollClient.rotateApiKey().key
            } catch (e: Exception) {
                keyError = ApiKeyError.Rotate
            } finally {
                isLoadingKey = false
            }
        }
    }
}
