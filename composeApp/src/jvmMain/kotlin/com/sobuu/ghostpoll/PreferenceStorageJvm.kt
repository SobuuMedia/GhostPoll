package com.sobuu.ghostpoll

actual fun loadBooleanPreference(key: String): Boolean = false
actual fun saveBooleanPreference(key: String, value: Boolean) = Unit
