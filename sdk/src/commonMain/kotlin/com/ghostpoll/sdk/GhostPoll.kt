package com.ghostpoll.sdk

import com.ghostpoll.sdk.GhostPoll.init

/**
 * Thrown when the server rejects a request with HTTP 401.
 *
 * This indicates the API key passed to [GhostPoll.init] is missing or invalid.
 * Check your key in your GhostPoll dashboard under **Settings → API Keys** and
 * make sure you are passing it as `GhostPoll.init(apiKey = "your-key")`.
 */
class GhostPollUnauthorizedException(message: String) : Exception(message)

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
    internal var apiKey: String? = null

    /**
     * Backing store for seen-poll deduplication. Typed as [SeenPollsStoreContract]
     * so tests can replace it with a [FakeSeenPollsStore] without touching
     * platform-specific storage.
     */
    internal var seenPolls: SeenPollsStoreContract = SeenPollsStore()

    /**
     * Custom dialog colors used by [GhostPoll.attach] (XML/Fragment mode).
     * Leave null to auto-detect from the system dark/light theme.
     *
     * For [GhostPollHost] (Compose mode), pass colors directly as a parameter instead:
     * ```kotlin
     * GhostPollHost(colors = GhostPollDefaults.colors().copy(primaryColor = Color.Red)) { }
     * ```
     */
    var dialogColors: GhostPollColors? = null

    /**
     * Initializes the SDK. Call this once before using any other SDK function.
     *
     * On Android, prefer the platform-specific overload that also accepts a
     * `Context`: `GhostPoll.init(context, serverUrl, language)`.
     *
     * @param serverUrl Base URL of your GhostPoll server (no trailing slash).
     * @param apiKey    SDK API key from your GhostPoll dashboard (Settings → API Keys).
     *                  Required when connecting to a cloud/SaaS GhostPoll instance.
     *                  Omit (or pass null) for self-hosted servers that have not enabled
     *                  API-key validation.
     * @param language Optional IETF language tag (e.g. "en", "es").
     *                 Auto-detected from device locale when null.
     */
    fun init(serverUrl: String, apiKey: String? = null, language: String? = null) {
        this.serverUrl = serverUrl.trimEnd('/')
        this.apiKey = apiKey?.trim()?.takeIf { it.isNotEmpty() }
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
     * @throws GhostPollUnauthorizedException if the server rejects the API key.
     */
    suspend fun fetchActivePoll(): ActivePoll? {
        check(serverUrl.isNotEmpty()) {
            "GhostPoll not initialized. Call GhostPoll.init() first."
        }
        return runCatching {
            GhostPollSdkClient
                .fetchActivePolls(serverUrl, language, apiKey)
                .firstOrNull { !seenPolls.hasSeenPoll(it.id) }
        }.getOrElse { e ->
            if (e is GhostPollUnauthorizedException) throw e
            null
        }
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
            GhostPollSdkClient.submitResponse(serverUrl, pollId, answer, language, apiKey)
        }
        seenPolls.markAsSeen(pollId)
    }
}
