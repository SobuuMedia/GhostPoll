package com.ghostpoll.sdk

/**
 * Common abstraction for seen-poll persistence, allowing test doubles to be
 * injected in place of the platform-specific [SeenPollsStore].
 */
internal interface SeenPollsStoreContract {
    fun hasSeenPoll(pollId: String): Boolean
    fun markAsSeen(pollId: String)
}
