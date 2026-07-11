package com.sobuu.ghostpoll.features.createpoll

sealed class CreatePollError {
    object FillTranslation : CreatePollError()

    /** No app was chosen for the poll, but at least one app exists to choose from. */
    object SelectApp : CreatePollError()

    /** The account has no apps yet, so a poll cannot be targeted at one. */
    object NoAppsAvailable : CreatePollError()
    data class FailedCreate(val message: String) : CreatePollError()
}
