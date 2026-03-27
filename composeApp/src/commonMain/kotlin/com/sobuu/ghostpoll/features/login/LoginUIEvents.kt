package com.sobuu.ghostpoll.features.login

sealed class LoginUIEvents {
    data class PasswordChanged(val value: String) : LoginUIEvents()
    data class UsernameChanged(val value: String) : LoginUIEvents()
    data object Login : LoginUIEvents()
}