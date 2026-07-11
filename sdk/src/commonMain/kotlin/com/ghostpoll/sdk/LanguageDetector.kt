package com.ghostpoll.sdk

/** IETF language tags accepted by the GhostPoll server. */
internal val SUPPORTED_LANGUAGES = setOf("en", "es", "fr", "de", "pt", "it", "zh", "ja", "ko", "ar")

/**
 * Detects the user's preferred language from the device locale,
 * falling back to "en" if the detected language is not supported by the server.
 */
internal expect fun detectLanguage(): String
