package com.ghostpoll.sdk

import com.ghostpoll.sdk.GhostPoll.errorReporter
import com.ghostpoll.sdk.GhostPoll.init
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random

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
     * Optional sink for genuine poll-fetch failures (network / parse / unexpected). The SDK never
     * shows fetch errors to the user; when this is set, real errors are forwarded here so the host
     * app can route them into its own crash/analytics pipeline (e.g. CrashWatch, itself gated by the
     * user's crash-reporting consent).
     *
     * [kotlin.coroutines.cancellation.CancellationException] is deliberately never delivered here —
     * a cancelled composition/coroutine scope is normal lifecycle, not an error.
     */
    var errorReporter: ((Throwable) -> Unit)? = null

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
     * Returns the first active poll the current user has not yet seen, or null if there is no active
     * unseen poll or the fetch fails.
     *
     * All fetch failures are suppressed (returns null) — the poll dialog is best-effort and never
     * surfaces an error to the user. Genuine failures (network / parse / auth) are forwarded to
     * [errorReporter] when set; a [kotlin.coroutines.cancellation.CancellationException] from a
     * cancelled composition is re-thrown (normal lifecycle, not reported).
     *
     * @throws IllegalStateException if [init] has not been called.
     */
    suspend fun fetchActivePoll(): ActivePoll? {
        check(serverUrl.isNotEmpty()) {
            "GhostPoll not initialized. Call GhostPoll.init() first."
        }
        return try {
            GhostPollSdkClient
                .fetchActivePolls(serverUrl, language, apiKey)
                .firstOrNull { !seenPolls.hasSeenPoll(it.id) }
        } catch (cancellation: CancellationException) {
            // Composition/scope cancellation is normal lifecycle — propagate so the coroutine
            // actually stops (and Compose can re-launch on the next composition). Never reported.
            throw cancellation
        } catch (t: Throwable) {
            // Best-effort background fetch: forward genuine failures to the host reporter
            // (e.g. CrashWatch), never to the user, and return null so no dialog appears.
            errorReporter?.invoke(t)
            null
        }
    }

    /**
     * Submits the user's selected answers for [pollId] and marks the poll as seen.
     *
     * For single-choice polls [answers] contains one item; for multiple-choice,
     * pass all selected options. The server records one response per answer.
     *
     * When the poll allows a write-in ("Other") answer, pass the typed text via
     * [otherText]; it is submitted as an additional free-text response. A null or
     * blank [otherText] is ignored. Do not include the "Other" label itself in
     * [answers] — only the fixed options the user selected.
     *
     * @throws IllegalStateException if [init] has not been called.
     */
    suspend fun submit(pollId: String, answers: List<String>, otherText: String? = null) {
        check(serverUrl.isNotEmpty()) {
            "GhostPoll not initialized. Call GhostPoll.init() first."
        }
        answers.forEach { answer ->
            GhostPollSdkClient.submitResponse(serverUrl, pollId, answer, language, apiKey)
        }
        otherText?.trim()?.takeIf { it.isNotEmpty() }?.let { writeIn ->
            GhostPollSdkClient.submitResponse(
                serverUrl, pollId, writeIn, language, apiKey, isFreeText = true
            )
        }
        seenPolls.markAsSeen(pollId)
    }
}

/**
 * Generates a random 32-byte hex string as a UUID-like install identifier.
 * The server treats this as opaque — it's only used for per-install throttling
 * after salt-hashing, never stored or logged in the clear.
 */
internal fun generateInstallId(): String {
    val bytes = Random.nextBytes(16)
    // Manual hex encoding — String.format is JVM-only and unavailable on
    // Kotlin/Native (iOS) and Kotlin/JS-Wasm targets.
    val digits = "0123456789abcdef"
    val hex = bytes.joinToString("") { b ->
        val v = b.toInt() and 0xFF
        "${digits[v shr 4]}${digits[v and 0x0F]}"
    }
    return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${
        hex.substring(
            16,
            20
        )
    }-${hex.substring(20)}"
}
