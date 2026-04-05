package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.PollClient.clearToken
import com.sobuu.ghostpoll.PollClient.init
import com.sobuu.ghostpoll.PollClient.login
import com.sobuu.ghostpoll.PollClient.token
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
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
data class PollTranslation(val language: String, val question: String, val options: List<String>)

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
    val multipleChoice: Boolean = true
)

/** Credentials for the admin login endpoint. */
@Serializable
data class LoginRequest(val username: String, val password: String)

/** Token returned on successful login. */
@Serializable
data class LoginResponse(val token: String)

/** Payload for creating a new poll. */
@Serializable
data class CreatePollRequest(
    val translations: List<PollTranslation>,
    val duration: Int = 24,
    val scheduledAt: Long,
    val multipleChoice: Boolean = true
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
    val resultsByLanguage: Map<String, Map<String, Int>> = emptyMap()
)

@Serializable
private data class SubmitResponseRequest(
    val pollId: String,
    val answer: String,
    val language: String = "en"
)

/** Thrown by [PollClient.login] when the server returns HTTP 401. */
class InvalidCredentialsException : Exception("Invalid credentials")

/** The project API key returned by the admin endpoints. */
@Serializable
data class ApiKeyResponse(val key: String)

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
    val ACTIVE_BACKEND = ServerBackend.PHP

    /** URL used when ACTIVE_BACKEND == ServerBackend.KTOR (local or Docker). */
    private const val KTOR_BASE_URL = "http://localhost:8081"

    /** URL used when ACTIVE_BACKEND == ServerBackend.PHP (shared hosting). */
    private const val PHP_BASE_URL = "https://ghostpoll.getsobuu.com"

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
    suspend fun fetchAdminPolls(): List<Poll> =
        client.get("$BASE_URL/admin/polls") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()

    /**
     * Creates a new poll (admin endpoint).
     * Requires a valid [token].
     *
     * @param request Poll content and scheduling details.
     * @return The newly created [Poll] including its generated ID.
     */
    suspend fun createPoll(request: CreatePollRequest): Poll =
        client.post("$BASE_URL/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(request)
        }.body()

    /**
     * Fetches aggregated vote counts for a poll (admin endpoint).
     * Requires a valid [token].
     *
     * @param pollId UUID of the poll to query.
     */
    suspend fun getPollResults(pollId: String): PollResults =
        client.get("$BASE_URL/admin/polls/$pollId/results") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()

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
     * Fetches the project API key (admin endpoint).
     * Requires a valid [token].
     */
    suspend fun getApiKey(): ApiKeyResponse =
        client.get("$BASE_URL/admin/api-key") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()

    /**
     * Rotates the project API key (admin endpoint).
     * Requires a valid [token].
     *
     * @return [ApiKeyResponse] containing the newly generated key.
     */
    suspend fun rotateApiKey(): ApiKeyResponse =
        client.post("$BASE_URL/admin/api-key/rotate") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()

    /** Clears the in-memory session token (call on logout). */
    fun clearToken() {
        token = null
    }
}
