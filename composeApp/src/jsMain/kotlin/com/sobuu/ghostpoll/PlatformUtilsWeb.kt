package com.sobuu.ghostpoll

import kotlinx.browser.window

actual fun reloadPage() = window.location.reload()
