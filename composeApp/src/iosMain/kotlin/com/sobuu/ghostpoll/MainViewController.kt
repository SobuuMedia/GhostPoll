package com.sobuu.ghostpoll

import androidx.compose.ui.window.ComposeUIViewController
import io.ktor.client.engine.darwin.Darwin

fun MainViewController() = ComposeUIViewController {
    PollClient.init(Darwin.create())
    App()
}
