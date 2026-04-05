package com.ghostpoll.sample

import android.app.Application
import com.ghostpoll.sdk.GhostPoll
import com.ghostpoll.sdk.init

/**
 * Initialize GhostPoll once at app startup, before any composable is built.
 * Use the Android overload so the SDK can access SharedPreferences for seen-poll tracking.
 *
 * Replace the serverUrl and apiKey with your own values from the GhostPoll dashboard.
 */
class SampleApp : Application() {
    override fun onCreate() {
        super.onCreate()
        GhostPoll.init(
            context = this,
            serverUrl = "https://polls.example.com",
            apiKey = "gp_your_api_key"
        )
    }
}
