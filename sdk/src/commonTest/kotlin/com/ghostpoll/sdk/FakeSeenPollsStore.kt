package com.ghostpoll.sdk

/**
 * In-memory [SeenPollsStoreContract] for use in tests.
 * Replaces the platform-specific [SeenPollsStore] so tests don't touch
 * SharedPreferences / NSUserDefaults / java.util.prefs.Preferences.
 */
internal class FakeSeenPollsStore : SeenPollsStoreContract {
    private val seen = mutableSetOf<String>()
    private var _installId: String? = null

    override fun hasSeenPoll(pollId: String): Boolean = pollId in seen
    override fun markAsSeen(pollId: String) {
        seen.add(pollId)
    }
    override fun installId(): String {
        if (_installId == null) _installId = generateInstallId()
        return _installId!!
    }

    fun reset() {
        seen.clear()
        _installId = null
    }
    fun seenIds(): Set<String> = seen.toSet()
}
