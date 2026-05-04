package com.sobuu.ghostpoll

actual fun loadBooleanPreference(key: String): Boolean = false
actual fun saveBooleanPreference(key: String, value: Boolean) = Unit

actual fun loadStringPreference(key: String, default: String): String = default
actual fun saveStringPreference(key: String, value: String) = Unit
