package com.ghostpoll.sdk

/**
 * Common abstraction for seen-poll persistence and per-install identity,
 * allowing test doubles to be injected in place of the platform-specific
 * [SeenPollsStore].
 */
internal interface SeenPollsStoreContract {
    fun hasSeenPoll(pollId: String): Boolean
    fun markAsSeen(pollId: String)

    /**
     * Returns a stable per-install UUID. Generated once and persisted, so it
     * survives app restarts. Sent as X-GhostPoll-Install on every SDK request.
     */
    fun installId(): String
}
