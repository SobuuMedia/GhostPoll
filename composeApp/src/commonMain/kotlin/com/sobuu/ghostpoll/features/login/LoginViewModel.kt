package com.sobuu.ghostpoll.features.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.InvalidCredentialsException
import com.sobuu.ghostpoll.PollClient
import com.sobuu.ghostpoll.SimulationConfig
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {

    var state by mutableStateOf(LoginState())

    fun onEvent(event: LoginUIEvents) {
        when (event) {
            is LoginUIEvents.Login -> loginUser()
            is LoginUIEvents.PasswordChanged -> state =
                state.copy(password = event.value, error = null)

            is LoginUIEvents.UsernameChanged -> state =
                state.copy(username = event.value, error = null)
        }
    }

    private fun loginUser() {
        if (SimulationConfig.isEnabled) {
            state = state.copy(loggedIn = true, role = "admin")
            return
        }
        if (state.username.isBlank() || state.password.isBlank()) {
            state = state.copy(error = LoginErrors.EmptyDataError)
            return
        }
        viewModelScope.launch {
            state = state.copy(isLoading = true, error = null)
            try {
                val response = PollClient.login(state.username, state.password)
                PollClient.token = response.token
                state = state.copy(isLoading = false, loggedIn = true, role = response.role)
            } catch (e: InvalidCredentialsException) {
                state = state.copy(isLoading = false, error = LoginErrors.InvalidCredentials)
            } catch (e: Exception) {
                state = state.copy(isLoading = false, error = LoginErrors.NetworkError)
            }
        }
    }

    fun logout() {
        PollClient.clearToken()
        state = LoginState()
    }
}
