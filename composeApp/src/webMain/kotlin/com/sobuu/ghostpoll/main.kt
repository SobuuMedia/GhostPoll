package com.sobuu.ghostpoll

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.sobuu.ghostpoll.theme.GhostPollTheme

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        //App()
        GhostPollTheme {
            LoginScreen()
        }
    }
}