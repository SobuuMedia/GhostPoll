package com.sobuu.ghostpoll

expect fun loadBooleanPreference(key: String): Boolean
expect fun saveBooleanPreference(key: String, value: Boolean)
