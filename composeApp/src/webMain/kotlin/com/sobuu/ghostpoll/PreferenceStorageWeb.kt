package com.sobuu.ghostpoll

import kotlinx.browser.window

actual fun loadBooleanPreference(key: String): Boolean =
    window.localStorage.getItem(key) == "true"

actual fun saveBooleanPreference(key: String, value: Boolean) {
    window.localStorage.setItem(key, value.toString())
}
