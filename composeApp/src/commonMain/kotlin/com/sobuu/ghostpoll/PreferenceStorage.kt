package com.sobuu.ghostpoll

expect fun loadBooleanPreference(key: String): Boolean
expect fun saveBooleanPreference(key: String, value: Boolean)

expect fun loadStringPreference(key: String, default: String = ""): String
expect fun saveStringPreference(key: String, value: String)
