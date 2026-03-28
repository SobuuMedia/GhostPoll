package com.ghostpoll.sdk

import com.ghostpoll.sdk.GhostPoll.init


/**
 * Main entry point for the GhostPoll SDK.
 *
 * ## Quick start
 *
 * **Compose Multiplatform / Android Compose:**
 * ```kotlin
 * // Init once (Application.onCreate or equivalent)
 * GhostPoll.init(serverUrl = "https://your.server")
 *
 * // Wrap your root composable — dialog appears automatically
 * GhostPollHost { App() }
 * ```
 *
 * **Android (XML or Compose) — attach to an activity:**
 * ```kotlin
 * // Android-specific overload — also accepts a Context
 * GhostPoll.init(context, serverUrl = "https://your.server")
 *
 * // In your Activity (once per activity instance)
 * GhostPoll.attach(this)
 * ```
 *
 * **Custom / headless UI (all platforms):**
 * ```kotlin
 * val poll = GhostPoll.fetchActivePoll() ?: return
 * // Render poll.question, poll.options, poll.multipleChoice yourself
 * GhostPoll.submit(poll.id, answers = listOf("Yes"))
 * ```
 */
object GhostPoll {

    internal var serverUrl: String = ""
    internal var language: String = "en"

    /**
     * Backing store for seen-poll deduplication. Typed as [SeenPollsStoreContract]
     * so tests can replace it with a [FakeSeenPollsStore] without touching
     * platform-specific storage.
     */
    internal var seenPolls: SeenPollsStoreContract = SeenPollsStore()

    /**
     * Initializes the SDK. Call this once before using any other SDK function.
     *
     * On Android, prefer the platform-specific overload that also accepts a
     * `Context`: `GhostPoll.init(context, serverUrl, language)`.
     *
     * @param serverUrl Base URL of your GhostPoll server (no trailing slash).
     * @param language Optional IETF language tag (e.g. "en", "es").
     *                 Auto-detected from device locale when null.
     */
    fun init(serverUrl: String, language: String? = null) {
        this.serverUrl = serverUrl.trimEnd('/')
        this.language = language?.lowercase()
            ?.let { if (it in SUPPORTED_LANGUAGES) it else "en" }
            ?: detectLanguage()
    }

    /**
     * Returns the first active poll the current user has not yet seen,
     * or null if there is no active unseen poll or a network error occurs.
     *
     * Network errors are suppressed — the poll dialog is best-effort and should
     * never crash the host app.
     *
     * @throws IllegalStateException if [init] has not been called.
     */
    suspend fun fetchActivePoll(): ActivePoll? {
        check(serverUrl.isNotEmpty()) {
            "GhostPoll not initialized. Call GhostPoll.init() first."
        }
        return runCatching {
            GhostPollSdkClient
                .fetchActivePolls(serverUrl, language)
                .firstOrNull { !seenPolls.hasSeenPoll(it.id) }
        }.getOrNull()
    }

    /**
     * Submits the user's selected answers for [pollId] and marks the poll as seen.
     *
     * For single-choice polls [answers] contains one item; for multiple-choice,
     * pass all selected options. The server records one response per answer.
     *
     * @throws IllegalStateException if [init] has not been called.
     */
    suspend fun submit(pollId: String, answers: List<String>) {
        check(serverUrl.isNotEmpty()) {
            "GhostPoll not initialized. Call GhostPoll.init() first."
        }
        answers.forEach { answer ->
            GhostPollSdkClient.submitResponse(serverUrl, pollId, answer, language)
        }
        seenPolls.markAsSeen(pollId)
    }
}
