package com.ghostpoll.sdk

import platform.Foundation.NSUserDefaults

internal actual class SeenPollsStore actual constructor() : SeenPollsStoreContract {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun hasSeenPoll(pollId: String): Boolean =
        defaults.boolForKey("ghostpoll_seen_$pollId")

    override fun markAsSeen(pollId: String) {
        defaults.setBool(true, forKey = "ghostpoll_seen_$pollId")
    }
}
