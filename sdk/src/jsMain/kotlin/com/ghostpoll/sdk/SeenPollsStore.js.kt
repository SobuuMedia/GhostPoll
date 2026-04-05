package com.ghostpoll.sdk

import kotlinx.browser.localStorage

internal actual class SeenPollsStore actual constructor() : SeenPollsStoreContract {

    actual override fun hasSeenPoll(pollId: String): Boolean =
        localStorage.getItem("ghostpoll_seen_$pollId") != null

    actual override fun markAsSeen(pollId: String) {
        localStorage.setItem("ghostpoll_seen_$pollId", "1")
    }
}
