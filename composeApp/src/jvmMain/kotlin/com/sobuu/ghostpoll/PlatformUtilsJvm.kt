package com.sobuu.ghostpoll

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

actual fun reloadPage() = Unit

actual fun copyToClipboard(text: String): Boolean = try {
    val clipboard = Toolkit.getDefaultToolkit().systemClipboard
    clipboard.setContents(StringSelection(text), null)
    true
} catch (_: Throwable) {
    false
}
