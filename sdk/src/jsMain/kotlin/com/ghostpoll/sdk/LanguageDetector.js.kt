package com.ghostpoll.sdk

import kotlinx.browser.window

internal actual fun detectLanguage(): String {
    val lang = window.navigator.language.take(2).lowercase()
    return if (lang in SUPPORTED_LANGUAGES) lang else "en"
}
