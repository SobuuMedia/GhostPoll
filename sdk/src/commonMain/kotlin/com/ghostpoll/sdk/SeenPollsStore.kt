package com.ghostpoll.sdk

/**
 * Platform-specific persistent store for tracking which polls the current user
 * has already seen. Once a poll is marked as seen it will not be returned by
 * [GhostPoll.fetchActivePoll] again, even across app restarts.
 *
 * Implements [SeenPollsStoreContract] so tests can inject a [FakeSeenPollsStore]
 * in place of the real platform implementation.
 */
internal expect class SeenPollsStore() : SeenPollsStoreContract {
    override fun hasSeenPoll(pollId: String): Boolean
    override fun markAsSeen(pollId: String)
    override fun installId(): String
}
