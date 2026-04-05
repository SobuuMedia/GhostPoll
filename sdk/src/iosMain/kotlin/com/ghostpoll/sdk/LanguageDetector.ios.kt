package com.ghostpoll.sdk

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

internal actual fun detectLanguage(): String {
    @Suppress("UNCHECKED_CAST")
    val lang = (NSLocale.preferredLanguages.firstOrNull() as? String)
        ?.take(2)
        ?.lowercase()
        ?: "en"
    return if (lang in SUPPORTED_LANGUAGES) lang else "en"
}
