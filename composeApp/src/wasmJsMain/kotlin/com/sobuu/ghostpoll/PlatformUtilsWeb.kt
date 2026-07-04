package com.sobuu.ghostpoll

import kotlinx.browser.window

actual fun reloadPage() = window.location.reload()

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@Suppress("UNCHECKED_CAST_TO_EXTERNAL_INTERFACE")
private fun writeClipboard(text: String): Unit = js("navigator.clipboard.writeText(text)")

actual fun copyToClipboard(text: String): Boolean = try {
    writeClipboard(text)
    true
} catch (_: Throwable) {
    false
}
