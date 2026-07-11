package com.sobuu.ghostpoll.features.createpoll

data class LanguageForm(
    val language: String = "en",
    val question: String = "",
    val options: List<String> = listOf("", ""),
    /** Custom label for the "Other" write-in option; blank falls back to the localized default. */
    val otherLabel: String = ""
)

/** A selectable target app for a poll (subset of the app model needed by the picker). */
data class AppOption(val id: String, val name: String)

data class CreatePollState(
    val forms: List<LanguageForm> = listOf(LanguageForm()),
    val duration: Int = 24,           // hours
    val pollType: String = "multiple", // "multiple" or "single"
    val allowOther: Boolean = false,   // adds an "Other" free-text write-in option
    /** Apps the poll can be assigned to; loaded from the backend on init. */
    val apps: List<AppOption> = emptyList(),
    /** The chosen target app's id; a poll must belong to exactly one app. */
    val appId: String? = null,
    val isLoading: Boolean = false,
    val error: CreatePollError? = null,
    val success: Boolean = false
)
