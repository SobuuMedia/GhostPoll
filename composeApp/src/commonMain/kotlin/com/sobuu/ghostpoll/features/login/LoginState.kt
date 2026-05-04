package com.sobuu.ghostpoll.features.login

data class LoginState(
    val isLoading: Boolean = false,
    val loggedIn: Boolean = false,
    val error: LoginErrors? = null,
    val username: String = "",
    val password: String = "",
    val role: String? = null
)