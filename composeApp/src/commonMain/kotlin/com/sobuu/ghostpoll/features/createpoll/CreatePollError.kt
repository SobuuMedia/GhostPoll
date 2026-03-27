package com.sobuu.ghostpoll.features.createpoll

sealed class CreatePollError {
    object FillTranslation : CreatePollError()
    data class FailedCreate(val message: String) : CreatePollError()
}
