package com.ghostpoll.sdk

import java.util.prefs.Preferences

internal actual class SeenPollsStore actual constructor() : SeenPollsStoreContract {
    private val prefs = Preferences.userRoot().node("ghostpoll_sdk")

    actual override fun hasSeenPoll(pollId: String): Boolean = prefs.getBoolean(pollId, false)

    actual override fun markAsSeen(pollId: String) {
        prefs.putBoolean(pollId, true)
        prefs.flush()
    }

    actual override fun installId(): String {
        val existing = prefs.get("gp_install_id", null)
        if (existing != null) return existing
        val newId = generateInstallId()
        prefs.put("gp_install_id", newId)
        prefs.flush()
        return newId
    }
}
