package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.PollClient.clearToken
import com.sobuu.ghostpoll.PollClient.init
import com.sobuu.ghostpoll.PollClient.login
import com.sobuu.ghostpoll.PollClient.token
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------
// Shared data models (mirroring the server's Application.kt models)
// ---------------------------------------------------------------------------

/** A single language variant of a poll question and its answer options. */
@Serializable
data class PollTranslation(
    val language: String,
    val question: String,
    val options: List<String>,
    /** Optional custom label for the "Other" write-in option; null falls back to the localized default. */
    val otherLabel: String? = null
)

/** Full poll object as returned by the API. */
@Serializable
data class Poll(
    val id: String,
    val translations: List<PollTranslation>,
    /** Duration of the active period in hours. */
    val duration: Int,
    /** Unix epoch milliseconds when the poll becomes active. */
    val scheduledAt: Long,
    /** Unix epoch milliseconds when the poll expires. */
    val expiresAt: Long,
    /** "scheduled" | "active" | "finished" */
    val status: String,
    /** Whether respondents can select multiple answers. */
    val multipleChoice: Boolean = true,
    /** Whether respondents may add a free-text ("Other") write-in answer. */
    val allowOther: Boolean = false,
    /** Unix epoch milliseconds when the poll was created. */
    val createdAt: Long = 0,
    /** Unix epoch milliseconds when the poll finished. */
    val finishedAt: Long? = null,
    /** Unix epoch milliseconds when the poll was archived. */
    val archivedAt: Long? = null,
    /** Username of the user who created this poll. */
    val createdBy: String? = null,
    /** ID of the app this poll belongs to; null for legacy polls with no app. */
    val appId: String? = null,
    /** Number of quarantined responses (admin view). */
    val quarantineCount: Int = 0
)

/** Credentials for the admin login endpoint. */
@Serializable
data class LoginRequest(val username: String, val password: String)

/** Token returned on successful login. */
@Serializable
data class LoginResponse(val token: String, val role: String)

/** Payload for creating a new poll. */
@Serializable
data class CreatePollRequest(
    val translations: List<PollTranslation>,
    val duration: Int = 24,
    val scheduledAt: Long,
    val multipleChoice: Boolean = true,
    /** Whether respondents may add a free-text ("Other") write-in answer. */
    val allowOther: Boolean = false,
    /** ID of the app this poll belongs to. Required — the backend rejects a blank value. */
    val appId: String
)

/** Aggregated vote counts for a poll, with optional per-language breakdown. */
@Serializable
data class PollResults(
    val pollId: String,
    /** Total count per option text (summed across all languages). */
    val results: Map<String, Int>,
    /** Total responses per language code (e.g. "en" → 142). */
    val byLanguage: Map<String, Int> = emptyMap(),
    /** For each option text: how many respondents in each language chose it. */
    val resultsByLanguage: Map<String, Map<String, Int>> = emptyMap(),
    /** Free-text ("Other") write-in answers, one entry per submission. */
    val writeIns: List<String> = emptyList()
)

@Serializable
private data class SubmitResponseRequest(
    val pollId: String,
    val answer: String,
    val language: String = "en",
    val isFreeText: Boolean = false
)

/** Thrown when the server returns a non-2xx status. */
class ApiException(val statusCode: Int, message: String) : Exception(message)

/** Thrown by [PollClient.login] when the server returns HTTP 401. */
class InvalidCredentialsException : Exception("Invalid credentials")

/** Standard error envelope returned by the server. */
@Serializable
private data class ErrorBody(val error: String)

/** An app's API key returned by the admin reveal/rotate endpoints. */
@Serializable
data class ApiKeyResponse(val key: String)

/** App row with its API key masked for display. */
@Serializable
data class AppWithMaskedKey(
    val id: String,
    val name: String,
    val createdAt: Long,
    val createdBy: String? = null,
    val maskedKey: String,
    val assignedTo: List<String> = emptyList()
)

/** App row with its full plaintext API key — returned only on create. */
@Serializable
data class AppWithKey(
    val id: String,
    val name: String,
    val createdAt: Long,
    val createdBy: String? = null,
    val apiKey: String,
    val assignedTo: List<String> = emptyList()
)

/** Payload for creating a new app. */
@Serializable
data class CreateAppRequest(val name: String, val assignedTo: List<String> = emptyList())

/** A user account in the admin dashboard. */
@Serializable
data class UserInfo(val username: String, val role: String, val createdAt: Long)

/** Payload for creating a new user (admin only). */
@Serializable
data class CreateUserRequest(val username: String, val password: String, val role: String)

/** One quarantined response entry. */
@Serializable
data class QuarantineEntry(
    val id: Int,
    val answer: String,
    val language: String,
    val isFreeText: Boolean,
    val timestamp: Long,
    val installHashTruncated: String? = null,
    val reason: String,
    val quarantinedAt: Long
)

/** Wrapper for the list quarantine endpoint. */
@Serializable
data class QuarantineListResponse(val pollId: String, val responses: List<QuarantineEntry>)

/** Selects which server implementation the dashboard and SDK talk to. */
enum class ServerBackend { KTOR, PHP }

// ---------------------------------------------------------------------------
// HTTP client singleton
// ---------------------------------------------------------------------------

/**
 * Multiplatform HTTP client for communicating with the GhostPoll backend.
 *
 * Initialisation is platform-specific: each platform's entry point calls
 * [init] with the appropriate Ktor engine before the composable tree starts.
 *
 * ```
 * // Android
 * PollClient.init(OkHttpEngine(OkHttpConfig()))
 *
 * // iOS
 * PollClient.init(Darwin.create())
 *
 * // JVM
 * PollClient.init(CIO.create())
 *
 * // WASM / JS
 * PollClient.initDefault()
 * ```
 *
 * After a successful [login], the bearer token is stored in [token] and
 * appended automatically to all authenticated requests.
 */
object PollClient {

    // -----------------------------------------------------------------------
    // Backend selection
    // Change ACTIVE_BACKEND to switch between the Ktor/Docker server and the
    // PHP shared-hosting server. See SETUP.md §11 for details.
    // -----------------------------------------------------------------------

    /** Active server backend. Change this constant to switch backends. */
    val ACTIVE_BACKEND = ServerBackend.KTOR

    /**
     * URL used when ACTIVE_BACKEND == ServerBackend.KTOR (local or Docker).
     * `/api` is a same-origin path proxied by nginx to the Ktor server, so the
     * dashboard works behind the Docker stack regardless of host. For a local
     * `./gradlew :server:run`, point this at e.g. "http://localhost:8081".
     */
    private const val KTOR_BASE_URL = "/api"

    /** URL used when ACTIVE_BACKEND == ServerBackend.PHP (shared hosting). */
    private const val PHP_BASE_URL = "https://your-ghostpoll-host.example"

    /** Resolved base URL for the active backend. */
    val BASE_URL: String = when (ACTIVE_BACKEND) {
        ServerBackend.KTOR -> KTOR_BASE_URL
        ServerBackend.PHP -> PHP_BASE_URL
    }


    private var _client: HttpClient? = null
    private val client: HttpClient
        get() = _client ?: error("PollClient not initialised. Call init() or initDefault() first.")

    /**
     * The current bearer token.
     * Set automatically by [login]; cleared by [clearToken].
     * Stored in memory only — not persisted across app restarts.
     */
    var token: String? = null

    /**
     * Initialises the HTTP client with a platform-specific engine.
     * No-op if the client is already initialised.
     *
     * @param engine Platform engine (OkHttp, Darwin, CIO, etc.).
     */
    fun init(engine: HttpClientEngine) {
        if (_client == null) {
            _client = HttpClient(engine) {
                install(ContentNegotiation) { json() }
            }
        }
    }

    /**
     * Initialises the HTTP client using Ktor's default engine for the
     * current platform. Use this on WASM / JS targets.
     * No-op if the client is already initialised.
     */
    fun initDefault() {
        if (_client == null) {
            _client = HttpClient {
                install(ContentNegotiation) { json() }
            }
        }
    }

    /** Throws [ApiException] if [response] is not a 2xx status. */
    private suspend fun checkStatus(response: io.ktor.client.statement.HttpResponse) {
        if (response.status.value < 200 || response.status.value >= 300) {
            val msg = try {
                response.body<ErrorBody>().error
            } catch (_: Exception) {
                "Request failed (HTTP ${response.status.value})"
            }
            throw ApiException(response.status.value, msg)
        }
    }

    // -----------------------------------------------------------------------
    // Public endpoints
    // -----------------------------------------------------------------------

    /**
     * Authenticates against the admin login endpoint.
     *
     * @param username Admin username (matches `ADMIN_USERNAME` env var on the server).
     * @param password Admin password (matches `ADMIN_PASSWORD` env var on the server).
     * @return [LoginResponse] containing the session token on success.
     * @throws InvalidCredentialsException if the server returns HTTP 401.
     * @throws Exception for network or unexpected server errors.
     */
    suspend fun login(username: String, password: String): LoginResponse {
        val response = client.post("$BASE_URL/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(username, password))
        }
        if (response.status == HttpStatusCode.Unauthorized) throw InvalidCredentialsException()
        return response.body()
    }

    /**
     * Fetches all polls (public endpoint), optionally filtered to a single language.
     *
     * @param language IETF language tag to filter by, or `null` for all languages.
     */
    suspend fun fetchPolls(language: String? = null): List<Poll> {
        val url = if (language != null) "$BASE_URL/polls?lang=$language" else "$BASE_URL/polls"
        return client.get(url).body()
    }

    // -----------------------------------------------------------------------
    // Admin endpoints (require a valid session token)
    // -----------------------------------------------------------------------

    /**
     * Fetches all polls including all language translations (admin endpoint).
     * Requires a valid [token].
     */
    suspend fun fetchAdminPolls(): List<Poll> {
        val response = client.get("$BASE_URL/admin/polls") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
        return response.body()
    }

    /**
     * Creates a new poll (admin endpoint).
     * Requires a valid [token].
     *
     * @param request Poll content and scheduling details.
     * @return The newly created [Poll] including its generated ID.
     */
    suspend fun createPoll(request: CreatePollRequest): Poll {
        val response = client.post("$BASE_URL/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(request)
        }
        checkStatus(response)
        return response.body()
    }

    /**
     * Fetches aggregated vote counts for a poll (admin endpoint).
     * Requires a valid [token].
     *
     * @param pollId UUID of the poll to query.
     */
    suspend fun getPollResults(pollId: String): PollResults {
        val response = client.get("$BASE_URL/admin/polls/$pollId/results") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
        return response.body()
    }

    /**
     * Submits a vote for a poll (public endpoint, no auth required).
     *
     * @param pollId UUID of the poll.
     * @param answer Exact text of the chosen option.
     * @param language IETF language tag of the respondent's device.
     */
    suspend fun submitResponse(pollId: String, answer: String, language: String = "en") {
        client.post("$BASE_URL/polls/$pollId/responses") {
            contentType(ContentType.Application.Json)
            setBody(SubmitResponseRequest(pollId, answer, language))
        }
    }

    /**
     * Lists all registered apps with their masked API keys (admin endpoint).
     * Requires a valid [token].
     */
    suspend fun listApps(): List<AppWithMaskedKey> {
        val response = client.get("$BASE_URL/admin/apps") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
        return response.body()
    }

    /**
     * Creates a new app and issues its first API key (admin endpoint).
     * Requires a valid [token].
     *
     * @param name Unique name for the app (3-64 characters).
     * @return [AppWithKey] containing the full plaintext API key.
     */
    suspend fun createApp(name: String, assignedTo: List<String> = emptyList()): AppWithKey {
        val response = client.post("$BASE_URL/admin/apps") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(CreateAppRequest(name, assignedTo))
        }
        checkStatus(response)
        return response.body()
    }

    /**
     * Reveals the full API key for a specific app (admin endpoint).
     * Requires a valid [token].
     *
     * @param appId UUID of the app.
     * @return [ApiKeyResponse] containing the plaintext key.
     */
    suspend fun revealAppKey(appId: String): ApiKeyResponse {
        val response = client.get("$BASE_URL/admin/apps/$appId/api-key") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
        return response.body()
    }

    /**
     * Rotates the API key for a specific app (admin endpoint).
     * Requires a valid [token].
     *
     * @param appId UUID of the app.
     * @return [ApiKeyResponse] containing the newly generated key.
     */
    suspend fun rotateAppKey(appId: String): ApiKeyResponse {
        val response = client.post("$BASE_URL/admin/apps/$appId/rotate-key") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
        return response.body()
    }

    /**
     * Deletes an app and its API key (admin endpoint).
     * Requires a valid [token].
     *
     * @param appId UUID of the app to delete.
     */
    suspend fun deleteApp(appId: String) {
        val response = client.delete("$BASE_URL/admin/apps/$appId") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
    }

    @Serializable
    private data class AssignRequest(val username: String)

    /**
     * Assigns a user to an app (admin only).
     * Requires a valid [token].
     */
    suspend fun assignApp(appId: String, username: String) {
        val response = client.post("$BASE_URL/admin/apps/$appId/assign") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(AssignRequest(username))
        }
        checkStatus(response)
    }

    /**
     * Unassigns a user from an app (admin only).
     * Requires a valid [token].
     */
    suspend fun unassignApp(appId: String, username: String) {
        val response = client.delete("$BASE_URL/admin/apps/$appId/assign/$username") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
    }

    /**
     * Archives a finished poll (admin endpoint).
     * Requires a valid [token].
     */
    suspend fun archivePoll(pollId: String) {
        val response = client.post("$BASE_URL/admin/polls/$pollId/archive") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
    }

    /**
     * Fetches all archived polls (admin endpoint).
     * Requires a valid [token].
     */
    suspend fun fetchArchivedPolls(): List<Poll> {
        val response = client.get("$BASE_URL/admin/archive") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
        return response.body()
    }

    /**
     * Fetches all user accounts (admin only).
     * Requires a valid [token].
     */
    suspend fun fetchUsers(): List<UserInfo> {
        val response = client.get("$BASE_URL/admin/users") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
        return response.body()
    }

    /**
     * Creates a new user account (admin only).
     * Requires a valid [token].
     */
    suspend fun createUser(request: CreateUserRequest): UserInfo {
        val response = client.post("$BASE_URL/admin/users") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(request)
        }
        checkStatus(response)
        return response.body()
    }

    /**
     * Deletes a user account (admin only).
     * Requires a valid [token].
     */
    suspend fun deleteUser(username: String) {
        val response = client.delete("$BASE_URL/admin/users/$username") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
    }

    suspend fun fetchQuarantine(pollId: String): QuarantineListResponse {
        val response = client.get("$BASE_URL/admin/quarantine/$pollId") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
        return response.body()
    }

    suspend fun releaseQuarantine(id: Int) {
        val response = client.post("$BASE_URL/admin/quarantine/$id/release") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
    }

    suspend fun discardQuarantine(id: Int) {
        val response = client.post("$BASE_URL/admin/quarantine/$id/discard") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        checkStatus(response)
    }

    fun clearToken() {
        token = null
    }
}
