package com.ghostpoll.sdk

import platform.Foundation.NSUserDefaults

internal actual class SeenPollsStore actual constructor() : SeenPollsStoreContract {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual override fun hasSeenPoll(pollId: String): Boolean =
        defaults.boolForKey("ghostpoll_seen_$pollId")

    actual override fun markAsSeen(pollId: String) {
        defaults.setBool(true, forKey = "ghostpoll_seen_$pollId")
    }
}
