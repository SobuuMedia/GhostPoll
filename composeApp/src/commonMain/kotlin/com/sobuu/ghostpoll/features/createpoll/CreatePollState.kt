package com.sobuu.ghostpoll.features.createpoll

data class LanguageForm(
    val language: String = "en",
    val question: String = "",
    val options: List<String> = listOf("", ""),
    /** Custom label for the "Other" write-in option; blank falls back to the localized default. */
    val otherLabel: String = ""
)

data class CreatePollState(
    val forms: List<LanguageForm> = listOf(LanguageForm()),
    val duration: Int = 24,           // hours
    val pollType: String = "multiple", // "multiple" or "single"
    val allowOther: Boolean = false,   // adds an "Other" free-text write-in option
    val isLoading: Boolean = false,
    val error: CreatePollError? = null,
    val success: Boolean = false
)
