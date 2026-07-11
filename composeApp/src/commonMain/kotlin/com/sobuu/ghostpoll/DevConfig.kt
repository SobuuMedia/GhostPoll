package com.sobuu.ghostpoll

/**
 * Set to `false` before publishing a production release to strip all
 * developer tooling (simulation mode, etc.) from the compiled output.
 * Because this is a `const val`, the Kotlin compiler eliminates every
 * `if (IS_DEV_MODE)` branch at compile time when the value is `false`.
 */
const val IS_DEV_MODE = false
