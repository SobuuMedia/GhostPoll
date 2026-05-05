package com.sobuu.ghostpoll

import kotlinx.browser.window

actual fun loadBooleanPreference(key: String): Boolean =
    window.localStorage.getItem(key) == "true"

actual fun saveBooleanPreference(key: String, value: Boolean) {
    window.localStorage.setItem(key, value.toString())
}

actual fun loadStringPreference(key: String, default: String): String =
    window.localStorage.getItem(key) ?: default

actual fun saveStringPreference(key: String, value: String) {
    window.localStorage.setItem(key, value)
}
