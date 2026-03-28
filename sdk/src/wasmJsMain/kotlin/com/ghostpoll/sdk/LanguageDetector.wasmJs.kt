package com.ghostpoll.sdk

internal actual fun detectLanguage(): String {
    val lang = getNavigatorLanguage().take(2).lowercase()
    return if (lang in SUPPORTED_LANGUAGES) lang else "en"
}

@JsFun("() => navigator.language || 'en'")
private external fun getNavigatorLanguage(): String
