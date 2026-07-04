package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.db.AppApiKeys
import com.sobuu.ghostpoll.db.AppAssignments
import com.sobuu.ghostpoll.db.AppUsers
import com.sobuu.ghostpoll.db.Apps
import com.sobuu.ghostpoll.db.DatabaseFactory
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.createApplicationPlugin
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.defaultheaders.DefaultHeaders
import io.ktor.server.plugins.ratelimit.RateLimit
import io.ktor.server.plugins.ratelimit.RateLimitName
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.contentLength
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

// ---------------------------------------------------------------------------
// Data models
// ---------------------------------------------------------------------------

/** A single language variant of a poll question and its answer options. */
@Serializable
data class PollTranslation(
    /** IETF language tag (e.g. "en", "es"). Must be one of [ALLOWED_LANGUAGES]. */
    val language: String,
    /** The poll question, 1–500 characters. */
    val question: String,
    /** Answer options, between 2 and 10 items, each 1–200 characters. */
    val options: List<String>,
    /**
     * Optional custom label for the "Other" write-in option in this language.
     * When null/blank, clients fall back to their own localized "Other" text.
     * At most 200 characters.
     */
    val otherLabel: String? = null
)

/** Full poll object returned by the API. */
@Serializable
data class Poll(
    val id: String,
    val translations: List<PollTranslation>,
    /** Duration of the active period in hours (1–168). */
    val duration: Int,
    /** Unix epoch milliseconds when the poll becomes active. */
    val scheduledAt: Long,
    /** Unix epoch milliseconds when the poll expires (scheduledAt + duration * 3 600 000). */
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
    val createdBy: String? = null
)

/** Payload for submitting a vote. */
@Serializable
data class PollResponse(
    val pollId: String,
    /** The exact text of the chosen option, or the voter's free-text when [isFreeText]. */
    val answer: String,
    /** Language of the respondent's device. Defaults to "en". */
    val language: String = "en",
    /** Whether [answer] is a free-text ("Other") write-in rather than a fixed option. */
    val isFreeText: Boolean = false
)

/** Payload for creating a new poll. */
@Serializable
data class CreatePollRequest(
    val translations: List<PollTranslation>,
    /** Duration in hours (1–168). Defaults to 24. */
    val duration: Int = 24,
    /** Unix epoch milliseconds for poll start time. */
    val scheduledAt: Long,
    /** Whether respondents can select multiple answers. Defaults to true. */
    val multipleChoice: Boolean = true,
    /** Whether respondents may add a free-text ("Other") write-in answer. Defaults to false. */
    val allowOther: Boolean = false
)

/** Login credentials. */
@Serializable
data class LoginRequest(val username: String, val password: String)

/** Successful login response. */
@Serializable
data class LoginResponse(val token: String, val role: String)

/** Aggregated vote counts for a poll, with per-language breakdown. */
@Serializable
data class PollResults(
    val pollId: String,
    /** Total count per option text (summed across all languages). */
    val results: Map<String, Int>,
    /** Total responses per language code (e.g. "en" → 142). */
    val byLanguage: Map<String, Int> = emptyMap(),
    /** For each option text: how many respondents in each language chose it. */
    val resultsByLanguage: Map<String, Map<String, Int>> = emptyMap(),
    /** Free-text ("Other") write-in answers, one entry per submission. Count = size. */
    val writeIns: List<String> = emptyList()
)

/** The project API key returned by the admin endpoints. */
@Serializable
data class ApiKeyResponse(val key: String)

/** A registered SDK client app, without its API key value. */
@Serializable
data class App(
    val id: String,
    val name: String,
    val createdAt: Long,
    val createdBy: String?
)

/** App row with its API key masked for display in the dashboard list. */
@Serializable
data class AppWithMaskedKey(
    val id: String,
    val name: String,
    val createdAt: Long,
    val createdBy: String?,
    val maskedKey: String,
    val assignedTo: List<String> = emptyList()
)

/** App row with its full plaintext API key — returned only on create. */
@Serializable
data class AppWithKey(
    val id: String,
    val name: String,
    val createdAt: Long,
    val createdBy: String?,
    val apiKey: String,
    val assignedTo: List<String> = emptyList()
)

/** Payload for creating a new app. */
@Serializable
data class CreateAppRequest(val name: String, val assignedTo: List<String> = emptyList())

/** Payload for assigning a user to an app. */
@Serializable
data class AssignRequest(val username: String)

/** Mask an API key for display — all chars blocked except the last 4. */
internal fun maskApiKey(key: String): String =
    if (key.length <= 4) key else "•".repeat(key.length - 4) + key.takeLast(4)

/** Standard error envelope. */
@Serializable
data class ErrorResponse(val error: String)

// ---------------------------------------------------------------------------
// Session management
// ---------------------------------------------------------------------------

/**
 * In-memory session record.
 *
 * Tokens expire after [TOKEN_TTL_MS] milliseconds. All access is
 * synchronised on [sessions] to prevent data races under concurrent requests.
 */
internal data class Session(
    val token: String,
    val username: String,
    val role: String,
    val expiresAt: Long
)

private val sessions = mutableListOf<Session>()

/** Session time-to-live: 8 hours. */
private const val TOKEN_TTL_MS = 8L * 60 * 60 * 1_000

/** Max request body size in bytes (64 KB). */
private const val MAX_BODY_BYTES = 65536L

/** Thrown when the request body exceeds [MAX_BODY_BYTES]. */
private class PayloadTooLargeException : Exception("Request body too large")

/** Languages accepted by the API. */
val ALLOWED_LANGUAGES = setOf("en", "es", "fr", "de", "pt", "it", "zh", "ja", "ko", "ar")

/** Allowed user roles. */
private val VALID_ROLES = setOf("admin", "editor", "viewer")

// ---------------------------------------------------------------------------
// API key validation
// ---------------------------------------------------------------------------

/**
 * Returns `true` if [key] matches the single API key stored in the local database.
 */
internal fun isValidApiKey(key: String?): Boolean {
    if (key.isNullOrBlank()) return false
    return transaction {
        AppApiKeys.selectAll()
            .where { AppApiKeys.keyValue eq key }
            .count() > 0
    }
}

/** Extracts the raw token from a "Bearer <token>" Authorization header value. */
internal fun bearerToken(authHeader: String?): String? =
    authHeader?.removePrefix("Bearer ")?.trim()?.takeIf { it.isNotEmpty() }

/**
 * Finds a valid (non-expired) session for [token], pruning expired sessions as a side-effect.
 * Returns the [Session] if found, or `null`.
 */
internal fun getSession(token: String?): Session? {
    if (token == null) return null
    val now = System.currentTimeMillis()
    synchronized(sessions) {
        sessions.removeAll { it.expiresAt < now }
        return sessions.firstOrNull { it.token == token }
    }
}

/**
 * Returns `true` if [token] has one of the [requiredRoles].
 * Responds with the appropriate HTTP error and returns `false` on failure.
 */
private suspend fun requireRole(
    call: io.ktor.server.application.ApplicationCall,
    token: String?,
    vararg requiredRoles: String
): Boolean {
    val session = getSession(token)
    if (session == null) {
        call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Unauthorized"))
        return false
    }
    if (session.role !in requiredRoles) {
        call.respond(HttpStatusCode.Forbidden, ErrorResponse("Insufficient permissions"))
        return false
    }
    return true
}

// ---------------------------------------------------------------------------
// Entry point
// ---------------------------------------------------------------------------

fun main() {
    val adminUser = System.getenv("ADMIN_USERNAME")
    val adminPass = System.getenv("ADMIN_PASSWORD")
    DatabaseFactory.init(adminUser = adminUser, adminPass = adminPass)

    // Ensure at least one user exists in the database.
    val userCount = transaction { AppUsers.selectAll().count() }
    if (userCount == 0L) {
        System.err.println("ERROR: No users found in the database.")
        System.err.println("Set ADMIN_USERNAME and ADMIN_PASSWORD environment variables to create the initial admin user.")
        kotlin.system.exitProcess(1)
    }

    val port = System.getenv("PORT")?.toIntOrNull() ?: SERVER_PORT
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        configureServer()
    }.start(wait = true)
}

// ---------------------------------------------------------------------------
// Application module — separated so testApplication can install it directly
// ---------------------------------------------------------------------------

/**
 * Configures and mounts all Ktor plugins and routes.
 *
 * Separated from [main] so that [testApplication] can install this module
 * against a test engine without starting a real Netty server.
 */
fun Application.configureServer() {
    // --- Serialisation ---
    install(ContentNegotiation) { json() }

    // --- Security headers sent on every response ---
    install(DefaultHeaders) {
        header("X-Content-Type-Options", "nosniff")
        header("X-Frame-Options", "DENY")
        header("X-XSS-Protection", "1; mode=block")
        header("Referrer-Policy", "strict-origin-when-cross-origin")
        header("Cache-Control", "no-store")
        header(
            "Content-Security-Policy",
            "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self';"
        )
    }

    // --- CORS — restrict to a specific origin in production via ALLOWED_ORIGIN env var ---
    install(CORS) {
        val allowedOrigin = System.getenv("ALLOWED_ORIGIN")
        if (allowedOrigin != null) {
            allowHost(allowedOrigin, schemes = listOf("https"))
        } else {
            // Development-only: allow any localhost origin with any port
            anyHost()
        }
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        allowHeader("X-GhostPoll-Key")
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Delete)
        allowCredentials = true
    }

    // --- Request body size limit (64 KB) ---
    install(createApplicationPlugin(name = "RequestSizeLimit") {
        onCall { call ->
            val length = call.request.contentLength() ?: return@onCall
            if (length > MAX_BODY_BYTES) {
                throw PayloadTooLargeException()
            }
        }
    })

    // --- Structured error responses for unhandled exceptions ---
    install(StatusPages) {
        exception<PayloadTooLargeException> { call, cause ->
            call.respond(HttpStatusCode.PayloadTooLarge, ErrorResponse("Request body too large"))
        }
        exception<Throwable> { call, cause ->
            call.application.environment.log.error("Unhandled exception", cause)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("Internal server error"))
        }
    }

    // --- Rate limiting ---
    install(RateLimit) {
        // Max 10 login attempts per minute (brute-force protection)
        register(RateLimitName("login")) {
            rateLimiter(limit = 10, refillPeriod = 1.minutes)
        }
        // Max 30 response submissions per minute per client
        register(RateLimitName("responses")) {
            rateLimiter(limit = 30, refillPeriod = 1.minutes)
        }
    }

    routing {
        // --- Health check (used by load balancers / Docker HEALTHCHECK) ---
        get("/health") {
            call.respond(mapOf("status" to "ok"))
        }

        // --- Authentication ---
        rateLimit(RateLimitName("login")) {
            post("/auth/login") {
                val req = call.receive<LoginRequest>()
                if (req.username.isBlank() || req.password.isBlank()) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse("Username and password are required")
                    )
                    return@post
                }
                val user = UserRepo.findByUsername(req.username)
                if (user == null) {
                    call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Invalid credentials"))
                    return@post
                }
                if (!UserRepo.verifyPassword(req.username, req.password)) {
                    call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Invalid credentials"))
                    return@post
                }
                val token = UUID.randomUUID().toString()
                synchronized(sessions) {
                    sessions.add(
                        Session(
                            token,
                            user.username,
                            user.role,
                            System.currentTimeMillis() + TOKEN_TTL_MS
                        )
                    )
                }
                call.respond(LoginResponse(token, user.role))
            }
        }

        // --- Public poll endpoints ---
        // In cloud/SaaS mode (WEBSITE_DATABASE_URL is set), requests must include a valid
        // X-GhostPoll-Key header. In self-hosted mode, this check is skipped automatically.
        get("/polls") {
            val apiKey = call.request.headers["X-GhostPoll-Key"]
            if (!isValidApiKey(apiKey)) {
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ErrorResponse("Invalid or missing API key")
                )
                return@get
            }
            val lang = call.request.queryParameters["lang"]
            if (lang != null && lang !in ALLOWED_LANGUAGES) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Unsupported language: $lang")
                )
                return@get
            }
            call.respond(PollRepo.getAll(lang))
        }

        rateLimit(RateLimitName("responses")) {
            post("/polls/{id}/responses") {
                val apiKey = call.request.headers["X-GhostPoll-Key"]
                if (!isValidApiKey(apiKey)) {
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        ErrorResponse("Invalid or missing API key")
                    )
                    return@post
                }
                val pollId = call.parameters["id"]
                    ?: return@post call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse("Missing poll id")
                    )
                val response = call.receive<PollResponse>()
                validatePollResponse(response)?.let { msg ->
                    call.respond(HttpStatusCode.BadRequest, ErrorResponse(msg))
                    return@post
                }
                PollRepo.saveResponse(response.copy(pollId = pollId))
                call.respond(mapOf("status" to "ok"))
            }
        }

        // --- Admin routes — role-validated ---
        get("/admin/polls") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin", "editor", "viewer")) return@get
            call.respond(PollRepo.getAll(null))
        }

        post("/admin/polls") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin", "editor")) return@post
            val request = call.receive<CreatePollRequest>()
            validateCreatePollRequest(request)?.let { msg ->
                call.respond(HttpStatusCode.BadRequest, ErrorResponse(msg))
                return@post
            }
            val session = getSession(token)
            val poll = PollRepo.create(request, createdBy = session?.username)
            session?.let {
                call.application.environment.log.info("AUDIT: ${it.username} created poll ${poll.id}")
            }
            call.respond(poll)
        }

        get("/admin/polls/{id}/results") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin", "editor", "viewer")) return@get
            val pollId = call.parameters["id"]
                ?: return@get call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing poll id")
                )
            call.respond(PollRepo.getResults(pollId))
        }

        delete("/admin/polls/{id}") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin", "editor")) return@delete
            val pollId = call.parameters["id"]
                ?: return@delete call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing poll id")
                )
            val deleted = transaction {
                PollRepo.deletePoll(pollId)
            }
            if (!deleted) {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("Poll not found"))
                return@delete
            }
            getSession(token)?.let { session ->
                call.application.environment.log.info("AUDIT: ${session.username} deleted poll $pollId")
            }
            call.respond(mapOf("status" to "ok"))
        }

        post("/admin/polls/{id}/archive") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin", "editor")) return@post
            val pollId = call.parameters["id"]
                ?: return@post call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing poll id")
                )
            val archived = transaction { PollRepo.archivePoll(pollId) }
            if (!archived) {
                call.respond(
                    HttpStatusCode.NotFound,
                    ErrorResponse("Poll not found or already archived")
                )
                return@post
            }
            getSession(token)?.let { session ->
                call.application.environment.log.info("AUDIT: ${session.username} archived poll $pollId")
            }
            call.respond(mapOf("status" to "ok"))
        }

        get("/admin/archive") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin", "editor", "viewer")) return@get
            call.respond(PollRepo.getArchived())
        }

        // --- App management (admin only) ---

        get("/admin/apps") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            val session = getSession(token)
            if (session == null) {
                call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Unauthorized"))
                return@get
            }
            if (session.role !in listOf("admin", "editor", "viewer")) {
                call.respond(HttpStatusCode.Forbidden, ErrorResponse("Insufficient permissions"))
                return@get
            }
            val rows = transaction {
                val all = Apps.selectAll().map { appRow ->
                    val key = AppApiKeys
                        .selectAll()
                        .where { AppApiKeys.appId eq appRow[Apps.id] }
                        .firstOrNull()
                        ?.get(AppApiKeys.keyValue)
                        ?: ""
                    val assignedTo = AppAssignments
                        .selectAll()
                        .where { AppAssignments.appId eq appRow[Apps.id] }
                        .map { it[AppAssignments.username] }
                    AppWithMaskedKey(
                        id = appRow[Apps.id],
                        name = appRow[Apps.name],
                        createdAt = appRow[Apps.createdAt],
                        createdBy = appRow[Apps.createdBy],
                        maskedKey = maskApiKey(key),
                        assignedTo = assignedTo
                    )
                }
                if (session.role == "admin") {
                    all
                } else {
                    all.filter { app -> app.assignedTo.contains(session.username) }
                }
            }
            call.respond(rows)
        }

        post("/admin/apps") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin")) return@post
            val req = call.receive<CreateAppRequest>()
            val name = req.name.trim()
            if (name.length !in 3..64) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Name must be between 3 and 64 characters")
                )
                return@post
            }
            val nameTaken = transaction {
                Apps.selectAll().where { Apps.name eq name }.count() > 0
            }
            if (nameTaken) {
                call.respond(HttpStatusCode.Conflict, ErrorResponse("App name already in use"))
                return@post
            }
            val session = getSession(token)
            val newAppId = UUID.randomUUID().toString()
            val newKey = DatabaseFactory.generateApiKey()
            val now = System.currentTimeMillis()
            transaction {
                Apps.insert {
                    it[id] = newAppId
                    it[Apps.name] = name
                    it[createdAt] = now
                    it[createdBy] = session?.username
                }
                AppApiKeys.insert {
                    it[keyValue] = newKey
                    it[appId] = newAppId
                    it[createdAt] = now
                }
                req.assignedTo.forEach { username ->
                    val userExists = AppUsers.selectAll()
                        .where { AppUsers.username eq username }
                        .count() > 0
                    if (userExists) {
                        AppAssignments.insert {
                            it[AppAssignments.appId] = newAppId
                            it[AppAssignments.username] = username
                        }
                    }
                }
            }
            session?.let {
                call.application.environment.log.info(
                    "AUDIT: ${it.username} created app $newAppId (name=$name)"
                )
            }
            call.respond(
                AppWithKey(
                    id = newAppId,
                    name = name,
                    createdAt = now,
                    createdBy = session?.username,
                    apiKey = newKey,
                    assignedTo = req.assignedTo
                )
            )
        }

        get("/admin/apps/{id}/api-key") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin")) return@get
            val appId = call.parameters["id"]
                ?: return@get call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing app id")
                )
            val targetAppId = appId
            val key = transaction {
                AppApiKeys
                    .selectAll()
                    .where { AppApiKeys.appId eq targetAppId }
                    .firstOrNull()
                    ?.get(AppApiKeys.keyValue)
            }
            if (key == null) {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("App not found"))
                return@get
            }
            call.respond(ApiKeyResponse(key))
        }

        post("/admin/apps/{id}/rotate-key") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin")) return@post
            val appId = call.parameters["id"]
                ?: return@post call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing app id")
                )
            val targetAppId = appId
            val exists = transaction {
                Apps.selectAll().where { Apps.id eq targetAppId }.count() > 0
            }
            if (!exists) {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("App not found"))
                return@post
            }
            val newKey = DatabaseFactory.generateApiKey()
            transaction {
                AppApiKeys.deleteWhere { AppApiKeys.appId eq targetAppId }
                AppApiKeys.insert {
                    it[keyValue] = newKey
                    it[AppApiKeys.appId] = targetAppId
                    it[createdAt] = System.currentTimeMillis()
                }
            }
            getSession(token)?.let { session ->
                call.application.environment.log.info(
                    "AUDIT: ${session.username} rotated API key for app $appId"
                )
            }
            call.respond(ApiKeyResponse(newKey))
        }

        delete("/admin/apps/{id}") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin")) return@delete
            val appId = call.parameters["id"]
                ?: return@delete call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing app id")
                )
            val targetAppId = appId
            val deleted = transaction {
                AppApiKeys.deleteWhere { AppApiKeys.appId eq targetAppId }
                Apps.deleteWhere { Apps.id eq targetAppId } > 0
            }
            if (!deleted) {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("App not found"))
                return@delete
            }
            getSession(token)?.let { session ->
                call.application.environment.log.info(
                    "AUDIT: ${session.username} deleted app $appId"
                )
            }
            call.respond(mapOf("status" to "ok"))
        }

        post("/admin/apps/{id}/assign") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin")) return@post
            val appId = call.parameters["id"]
                ?: return@post call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing app id")
                )
            val body = call.receive<AssignRequest>()
            val username = body.username.trim()
            if (username.isEmpty()) {
                call.respond(HttpStatusCode.BadRequest, ErrorResponse("Missing username"))
                return@post
            }
            val targetAppId = appId
            val exists = transaction {
                Apps.selectAll().where { Apps.id eq targetAppId }.count() > 0
            }
            if (!exists) {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("App not found"))
                return@post
            }
            transaction {
                val alreadyAssigned = AppAssignments.selectAll()
                    .where { (AppAssignments.appId eq targetAppId) and (AppAssignments.username eq username) }
                    .count() > 0
                if (!alreadyAssigned) {
                    AppAssignments.insert {
                        it[AppAssignments.appId] = targetAppId
                        it[AppAssignments.username] = username
                    }
                }
            }
            call.respond(mapOf("status" to "ok"))
        }

        delete("/admin/apps/{id}/assign/{username}") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin")) return@delete
            val appId = call.parameters["id"]
                ?: return@delete call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing app id")
                )
            val username = call.parameters["username"]
                ?: return@delete call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing username")
                )
            val targetAppId = appId
            transaction {
                AppAssignments.deleteWhere {
                    (AppAssignments.appId eq targetAppId) and (AppAssignments.username eq username)
                }
            }
            call.respond(mapOf("status" to "ok"))
        }

        // --- User management (admin only) ---

        get("/admin/users") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin")) return@get
            call.respond(UserRepo.getAll())
        }

        post("/admin/users") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin")) return@post
            val body = call.receive<CreateUserRequest>()
            if (body.username.isBlank() || body.username.length > 64) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Username must be 1-64 characters")
                )
                return@post
            }
            if (body.password.isBlank() || body.password.length < 8) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Password must be at least 8 characters")
                )
                return@post
            }
            if (body.role !in VALID_ROLES) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Role must be one of: admin, editor, viewer")
                )
                return@post
            }
            if (UserRepo.findByUsername(body.username) != null) {
                call.respond(HttpStatusCode.Conflict, ErrorResponse("User already exists"))
                return@post
            }
            val user = UserRepo.create(body)
            getSession(token)?.let { session ->
                call.application.environment.log.info("AUDIT: ${session.username} created user ${body.username} with role ${body.role}")
            }
            call.respond(user)
        }

        delete("/admin/users/{username}") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin")) return@delete
            val targetUser = call.parameters["username"]
                ?: return@delete call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing username")
                )
            val session = getSession(token)!!

            // Cannot delete self
            if (targetUser == session.username) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Cannot delete your own account")
                )
                return@delete
            }

            // Cannot delete the last admin
            val target = UserRepo.findByUsername(targetUser)
            if (target == null) {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("User not found"))
                return@delete
            }
            if (target.role == "admin" && UserRepo.countByRole("admin") <= 1) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Cannot delete the last admin user")
                )
                return@delete
            }

            UserRepo.delete(targetUser)
            call.application.environment.log.info("AUDIT: ${session.username} deleted user $targetUser")
            call.respond(mapOf("status" to "ok"))
        }
    }
}

/** No-op module kept for backwards compatibility with test scaffolding. */
fun Application.module() {}

// ---------------------------------------------------------------------------
// Validation
// ---------------------------------------------------------------------------

/**
 * Validates a [CreatePollRequest].
 *
 * @return A human-readable error message, or `null` if the request is valid.
 */
fun validateCreatePollRequest(request: CreatePollRequest): String? {
    if (request.translations.isEmpty()) return "At least one translation is required"
    if (request.duration !in 1..168) return "Duration must be between 1 and 168 hours"
    for (t in request.translations) {
        if (t.language !in ALLOWED_LANGUAGES) return "Unsupported language: ${t.language}"
        if (t.question.isBlank()) return "Question cannot be empty"
        if (t.question.length > 500) return "Question must be at most 500 characters"
        if (t.options.size < 2) return "At least 2 options are required"
        if (t.options.size > 10) return "At most 10 options are allowed"
        for (opt in t.options) {
            if (opt.isBlank()) return "Option text cannot be empty"
            if (opt.length > 200) return "Option must be at most 200 characters"
        }
        if ((t.otherLabel?.length ?: 0) > 200) return "Other label must be at most 200 characters"
    }
    return null
}

/**
 * Validates a [PollResponse] (vote submission).
 *
 * @return A human-readable error message, or `null` if the response is valid.
 */
fun validatePollResponse(response: PollResponse): String? {
    if (response.answer.isBlank()) return "Answer cannot be empty"
    if (response.answer.length > 200) return "Answer must be at most 200 characters"
    if (response.language !in ALLOWED_LANGUAGES) return "Unsupported language: ${response.language}"
    return null
}
