package com.sobuu.ghostpoll.features.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.PollClient
import com.sobuu.ghostpoll.ThemeConfig
import com.sobuu.ghostpoll.loadBooleanPreference
import com.sobuu.ghostpoll.loadStringPreference
import com.sobuu.ghostpoll.saveBooleanPreference
import com.sobuu.ghostpoll.saveStringPreference
import kotlinx.coroutines.launch

sealed class ApiKeyError {
    data object Load : ApiKeyError()
    data object Rotate : ApiKeyError()
}

private const val KEY_DARK_MODE = "dark_mode"
private const val KEY_LOCALE = "locale"
private const val KEY_DEFAULT_DURATION = "default_duration"
private const val KEY_DEFAULT_POLL_TYPE = "default_poll_type"

class SettingsViewModel : ViewModel() {
    var locale by mutableStateOf(loadStringPreference(KEY_LOCALE, "en"))
        private set

    val isSimulationEnabled get() = com.sobuu.ghostpoll.SimulationConfig.isEnabled
    val isDarkMode get() = ThemeConfig.isDarkMode

    var defaultDuration by mutableStateOf(
        loadStringPreference(
            KEY_DEFAULT_DURATION,
            "24"
        ).toIntOrNull() ?: 24
    )
        private set
    var defaultPollType by mutableStateOf(loadStringPreference(KEY_DEFAULT_POLL_TYPE, "multiple"))
        private set

    var apiKey by mutableStateOf<String?>(null)
        private set
    var isLoadingKey by mutableStateOf(false)
        private set
    var keyError by mutableStateOf<ApiKeyError?>(null)
        private set

    init {
        ThemeConfig.isDarkMode = loadBooleanPreference(KEY_DARK_MODE)
    }

    fun changeLocale(code: String) {
        locale = code
        saveStringPreference(KEY_LOCALE, code)
    }

    fun setDarkMode(enabled: Boolean) {
        ThemeConfig.isDarkMode = enabled
        saveBooleanPreference(KEY_DARK_MODE, enabled)
    }

    fun setSimulationEnabled(enabled: Boolean) {
        if (enabled && !com.sobuu.ghostpoll.PollClient.BASE_URL.contains("localhost")) {
            // Simulation mode is only allowed against localhost servers to prevent
            // accidental admin bypass in production.
            return
        }
        com.sobuu.ghostpoll.SimulationConfig.isEnabled = enabled
    }

    fun setDefaultDuration(hours: Int) {
        defaultDuration = hours
        saveStringPreference(KEY_DEFAULT_DURATION, hours.toString())
    }

    fun setDefaultPollType(type: String) {
        defaultPollType = type
        saveStringPreference(KEY_DEFAULT_POLL_TYPE, type)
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
