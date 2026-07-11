package com.ghostpoll.sdk

import platform.Foundation.NSUserDefaults

internal actual class SeenPollsStore actual constructor() : SeenPollsStoreContract {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual override fun hasSeenPoll(pollId: String): Boolean =
        defaults.boolForKey("ghostpoll_seen_$pollId")

    actual override fun markAsSeen(pollId: String) {
        defaults.setBool(true, forKey = "ghostpoll_seen_$pollId")
    }

    actual override fun installId(): String {
        val existing = defaults.stringForKey("gp_install_id")
        if (existing != null) return existing
        val newId = generateInstallId()
        defaults.setObject(newId, forKey = "gp_install_id")
        return newId
    }
}
