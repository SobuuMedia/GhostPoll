package com.sobuu.ghostpoll

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.ktor.client.engine.cio.CIO

fun main() = application {
    PollClient.init(CIO.create())
    Window(onCloseRequest = ::exitApplication, title = "GhostPoll") {
        App()
    }
}
