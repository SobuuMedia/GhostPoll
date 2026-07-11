package com.sobuu.ghostpoll.features.login

sealed class LoginErrors {
    object EmptyDataError : LoginErrors()
    object InvalidCredentials : LoginErrors()
    object NetworkError : LoginErrors()
}
