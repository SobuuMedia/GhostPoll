package com.ghostpoll.sdk

/**
 * In-memory [SeenPollsStoreContract] for use in tests.
 * Replaces the platform-specific [SeenPollsStore] so tests don't touch
 * SharedPreferences / NSUserDefaults / java.util.prefs.Preferences.
 */
internal class FakeSeenPollsStore : SeenPollsStoreContract {
    private val seen = mutableSetOf<String>()

    override fun hasSeenPoll(pollId: String): Boolean = pollId in seen
    override fun markAsSeen(pollId: String) {
        seen.add(pollId)
    }

    fun reset() = seen.clear()
    fun seenIds(): Set<String> = seen.toSet()
}
