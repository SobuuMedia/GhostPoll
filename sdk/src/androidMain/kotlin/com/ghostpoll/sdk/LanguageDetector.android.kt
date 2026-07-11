package com.ghostpoll.sdk

import java.util.Locale

internal actual fun detectLanguage(): String {
    val lang = Locale.getDefault().language.lowercase()
    return if (lang in SUPPORTED_LANGUAGES) lang else "en"
}
