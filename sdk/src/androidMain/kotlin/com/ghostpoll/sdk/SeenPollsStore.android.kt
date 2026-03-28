package com.ghostpoll.sdk

import android.content.Context

internal actual class SeenPollsStore actual constructor() : SeenPollsStoreContract {

    private val prefs
        get() = _androidContext?.getSharedPreferences("ghostpoll_sdk", Context.MODE_PRIVATE)
            ?: error(
                "GhostPoll not initialized with a Context. " +
                        "Call GhostPoll.init(context, serverUrl) before using the SDK on Android."
            )

    override fun hasSeenPoll(pollId: String): Boolean = prefs.getBoolean(pollId, false)

    override fun markAsSeen(pollId: String) {
        prefs.edit().putBoolean(pollId, true).apply()
    }
}
