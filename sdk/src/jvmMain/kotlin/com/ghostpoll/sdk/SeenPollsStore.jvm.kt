package com.ghostpoll.sdk

import java.util.prefs.Preferences

internal actual class SeenPollsStore actual constructor() : SeenPollsStoreContract {
    private val prefs = Preferences.userRoot().node("ghostpoll_sdk")

    actual override fun hasSeenPoll(pollId: String): Boolean = prefs.getBoolean(pollId, false)

    actual override fun markAsSeen(pollId: String) {
        prefs.putBoolean(pollId, true)
        prefs.flush()
    }
}
