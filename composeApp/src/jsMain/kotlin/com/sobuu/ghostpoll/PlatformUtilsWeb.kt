package com.sobuu.ghostpoll

import kotlinx.browser.window

actual fun reloadPage() = window.location.reload()

actual fun copyToClipboard(text: String): Boolean = try {
    @Suppress("UNCHECKED_CAST_TO_EXTERNAL_INTERFACE")
    js("navigator.clipboard.writeText(text)")
    true
} catch (_: Throwable) {
    false
}
