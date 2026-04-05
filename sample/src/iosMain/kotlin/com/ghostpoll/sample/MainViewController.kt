package com.ghostpoll.sample

import androidx.compose.ui.window.ComposeUIViewController
import com.ghostpoll.sdk.GhostPoll

/**
 * iOS entry point.
 *
 * GhostPoll.init is called inside the configure block, which runs before any composable is
 * built — the equivalent of Application.onCreate() on Android. This avoids the LaunchedEffect
 * race condition where GhostPollHost could start fetching before init completes.
 *
 * Replace the serverUrl and apiKey with your own values from the GhostPoll dashboard.
 */
fun MainViewController() = ComposeUIViewController(
    configure = {
        GhostPoll.init(
            serverUrl = "https://polls.example.com",
            apiKey = "gp_your_api_key"
        )
    }
) {
    App()
}
