package com.sobuu.ghostpoll

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import androidx.navigation.ExperimentalBrowserHistoryApi
import androidx.navigation.bindToBrowserNavigation

@OptIn(ExperimentalComposeUiApi::class, ExperimentalBrowserHistoryApi::class)
fun main() {
    PollClient.initDefault()
    ComposeViewport {
        App(onNavHostReady = { it.bindToBrowserNavigation() })
    }
}
