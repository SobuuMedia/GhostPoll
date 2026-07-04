package com.sobuu.ghostpoll.features.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.InvalidCredentialsException
import com.sobuu.ghostpoll.PollClient
import com.sobuu.ghostpoll.SessionValidator
import com.sobuu.ghostpoll.SessionValidatorImpl
import com.sobuu.ghostpoll.SimulationConfig
import com.sobuu.ghostpoll.TokenStorage
import com.sobuu.ghostpoll.TokenStorageGateway
import kotlinx.coroutines.launch

class LoginViewModel(
    private val tokenStorage: TokenStorage = TokenStorageGateway,
    private val loginGateway: LoginGateway = LoginGatewayImpl(),
    private val sessionValidator: SessionValidator = SessionValidatorImpl(),
) : ViewModel() {

    var state by mutableStateOf(LoginState())

    /**
     * Loads the saved token from [TokenStorage] and, if present, asks the server
     * (via [SessionValidator]) whether it is still valid. On success the user is
     * marked logged in; on failure the token is cleared from storage and memory.
     *
     * Called from `App.kt` on first composition so a hard refresh keeps the user
     * logged in when the saved token is still accepted by the server.
     */
    fun restoreSession() {
        val savedToken = tokenStorage.load()
        if (savedToken.isNullOrBlank()) {
            // Nothing to restore — stay logged out.
            return
        }
        viewModelScope.launch {
            // Set the token before probing so the validator's authenticated
            // call (e.g. fetchAdminPolls) can use it for the Authorization header.
            PollClient.token = savedToken
            val valid = sessionValidator.validate(savedToken)
            if (valid) {
                state = state.copy(loggedIn = true, role = state.role)
            } else {
                // Token rejected/expired — drop it from memory and storage.
                PollClient.clearToken()
                tokenStorage.clear()
            }
        }
    }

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
                val response = loginGateway.login(state.username, state.password)
                PollClient.token = response.token
                tokenStorage.save(response.token)
                state = state.copy(isLoading = false, loggedIn = true, role = response.role)
            } catch (e: InvalidCredentialsException) {
                state = state.copy(isLoading = false, error = LoginErrors.InvalidCredentials)
            } catch (e: Exception) {
                state = state.copy(isLoading = false, error = LoginErrors.NetworkError)
            }
        }
    }

    fun logout() {
        tokenStorage.clear()
        PollClient.clearToken()
        state = LoginState()
    }
}
