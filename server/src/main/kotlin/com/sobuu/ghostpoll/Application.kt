package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.db.AppApiKeys
import com.sobuu.ghostpoll.db.AppApiKeysPrevious
import com.sobuu.ghostpoll.db.AppAssignments
import com.sobuu.ghostpoll.db.AppUsers
import com.sobuu.ghostpoll.db.Apps
import com.sobuu.ghostpoll.db.AuditLog
import com.sobuu.ghostpoll.db.DatabaseFactory
import com.sobuu.ghostpoll.db.InstallMeta
import com.sobuu.ghostpoll.db.Polls
import com.sobuu.ghostpoll.db.Responses
import com.sobuu.ghostpoll.db.ResponsesQuarantine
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
import org.jetbrains.exposed.sql.update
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
    val createdBy: String? = null,
    /** ID of the app this poll belongs to; null for legacy polls with no app. */
    val appId: String? = null,
    /** Number of quarantined responses for this poll (admin view only). */
    val quarantineCount: Int = 0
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
    val allowOther: Boolean = false,
    /** ID of the app this poll belongs to. Required (validated non-blank). */
    val appId: String = ""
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
internal fun maskApiKey(keyLast4: String): String =
    if (keyLast4.length <= 4) "••••••••••••••••••••••••" + keyLast4
    else "•".repeat(keyLast4.length - 4) + keyLast4.takeLast(4)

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
 * Returns `true` if [key] matches a registered API key.
 */
internal fun isValidApiKey(key: String?): Boolean = keyInfoForKey(key) != null

/**
 * Key resolution result — contains the app_id, whether the key is in its
 * 12-hour rotation grace period, and the last 4 characters for auditing.
 */
internal data class KeyInfo(
    val appId: String,
    val grace: Boolean,
    val keyLast4: String
)

/**
 * Resolves the app_id that owns [key], or `null` if the key is unknown/blank.
 * Checks active keys first, then falls back to the 12-hour rotation-grace table.
 */
internal fun keyInfoForKey(key: String?): KeyInfo? {
    if (key.isNullOrBlank()) return null
    val sha256 = DatabaseFactory.keySha256(key)
    return transaction {
        AppApiKeys.selectAll()
            .where { AppApiKeys.keySha256 eq sha256 }
            .firstOrNull()
            ?.let { row ->
                KeyInfo(
                    appId = row[AppApiKeys.appId],
                    grace = false,
                    keyLast4 = row[AppApiKeys.keyLast4]
                )
            }
            ?: AppApiKeysPrevious.selectAll()
                .where {
                    (AppApiKeysPrevious.keySha256 eq sha256) and
                            (AppApiKeysPrevious.revokesAt greater System.currentTimeMillis())
                }
                .firstOrNull()
                ?.let { row ->
                    KeyInfo(
                        appId = row[AppApiKeysPrevious.appId],
                        grace = true,
                        keyLast4 = row[AppApiKeysPrevious.keyLast4]
                    )
                }
    }
}

internal fun appIdForKey(key: String?): String? = keyInfoForKey(key)?.appId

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

/**
 * Per-app origin allowlist check. When apps.allowed_origins is set for the
 * key's app, the request's Origin (or Referer, parsed to origin) must match.
 * Mobile app requests (no Origin/Referer) are permitted by default.
 */
private suspend fun checkOrigin(
    call: io.ktor.server.application.ApplicationCall,
    appId: String
): Boolean {
    val origins = transaction {
        Apps.selectAll()
            .where { Apps.id eq appId }
            .firstOrNull()
            ?.get(Apps.allowedOrigins)
    }
    if (origins.isNullOrBlank()) return true

    val allowed = origins.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    if (allowed.isEmpty()) return true

    var origin: String? = call.request.headers["Origin"]
    if (origin == null) {
        val referer = call.request.headers["Referer"]
        if (referer != null) {
            try {
                val parsed = java.net.URI(referer)
                val port = if (parsed.port > 0) ":${parsed.port}" else ""
                origin = "${parsed.scheme}://${parsed.host}$port"
            } catch (_: Exception) {
                // malformed Referer — ignore
            }
        }
    }
    if (origin == null) return true // mobile path
    if (origin !in allowed) {
        call.respond(HttpStatusCode.Forbidden, ErrorResponse("origin_forbidden"))
        return false
    }
    return true
}

private fun auditResponse(
    appId: String,
    keyLast4: String,
    installHash: String?,
    disposition: String
) {
    transaction {
        AuditLog.insert {
            it[AuditLog.appId] = appId
            it[AuditLog.keyLast4] = keyLast4
            it[AuditLog.anonymousIdHash] = installHash
            it[AuditLog.action] = "response"
            it[AuditLog.disposition] = disposition
            it[AuditLog.ts] = System.currentTimeMillis()
        }
    }
}

private data class InstallResult(val hash: String, val revoked: Boolean)

private fun enforceInstallLimits(appId: String, rawInstallId: String): InstallResult? {
    if (rawInstallId.isBlank()) return null
    return transaction {
        val salt = Apps.selectAll().where { Apps.id eq appId }.firstOrNull()
            ?.get(Apps.installSalt) ?: return@transaction null
        val hash = DatabaseFactory.keySha256("$salt:$rawInstallId")

        val existing = InstallMeta.selectAll()
            .where { (InstallMeta.appId eq appId) and (InstallMeta.anonymousIdHash eq hash) }
            .firstOrNull()
        val now = System.currentTimeMillis()
        if (existing == null) {
            InstallMeta.insert {
                it[InstallMeta.appId] = appId
                it[InstallMeta.anonymousIdHash] = hash
                it[InstallMeta.firstSeenAt] = now
                it[InstallMeta.lastSeenAt] = now
                it[InstallMeta.eventCount] = 1
                it[InstallMeta.revoked] = false
            }
            InstallResult(hash, revoked = false)
        } else {
            val newCount = existing[InstallMeta.eventCount] + 1
            val firstSeen = existing[InstallMeta.firstSeenAt]
            val threshold = 500
            val windowMs = 10 * 60_000L
            val withinWindow = (now - firstSeen) < windowMs
            val shouldRevoke =
                !existing[InstallMeta.revoked] && withinWindow && newCount >= threshold
            val revoked = shouldRevoke || existing[InstallMeta.revoked]
            InstallMeta.update(
                { (InstallMeta.appId eq appId) and (InstallMeta.anonymousIdHash eq hash) }
            ) {
                it[InstallMeta.lastSeenAt] = now
                it[InstallMeta.eventCount] = newCount
                it[InstallMeta.revoked] = revoked
            }
            InstallResult(hash, revoked)
        }
    }
}

private fun quarantineResponse(
    pollId: String, answer: String, language: String,
    isFreeText: Boolean, installHash: String?, reason: String
) {
    val now = System.currentTimeMillis()
    transaction {
        ResponsesQuarantine.insert {
            it[ResponsesQuarantine.pollId] = pollId
            it[ResponsesQuarantine.answer] = answer
            it[ResponsesQuarantine.isFreeText] = isFreeText
            it[ResponsesQuarantine.language] = language
            it[ResponsesQuarantine.timestamp] = now
            it[ResponsesQuarantine.occurrenceCount] = 1
            it[ResponsesQuarantine.installHash] = installHash
            it[ResponsesQuarantine.firstSeenAt] = now
            it[ResponsesQuarantine.reason] = reason
            it[ResponsesQuarantine.quarantinedAt] = now
        }
    }
}

// ---------------------------------------------------------------------------
// Entry point
// ---------------------------------------------------------------------------

/**
 * Splits an ALLOWED_ORIGIN value into the bare host (with optional port) and its
 * scheme list, as required by Ktor's CORS `allowHost`. A value without a scheme
 * defaults to https; a trailing slash is ignored.
 */
internal fun corsHostAndSchemes(origin: String): Pair<String, List<String>> {
    val trimmed = origin.trim().removeSuffix("/")
    val scheme = if (trimmed.contains("://")) trimmed.substringBefore("://") else "https"
    val host = trimmed.substringAfter("://")
    return host to listOf(scheme)
}

fun main() {
    val adminUser = System.getenv("ADMIN_USERNAME")
    val adminPass = System.getenv("ADMIN_PASSWORD")
    // DATABASE_URL selects the backend (e.g. jdbc:postgresql://db:5432/ghostpoll
    // in Docker); falls back to a local SQLite file when unset.
    val databaseUrl = System.getenv("DATABASE_URL")?.takeIf { it.isNotBlank() }
    if (databaseUrl != null) {
        DatabaseFactory.init(url = databaseUrl, adminUser = adminUser, adminPass = adminPass)
    } else {
        DatabaseFactory.init(adminUser = adminUser, adminPass = adminPass)
    }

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
        if (!allowedOrigin.isNullOrBlank()) {
            val (host, schemes) = corsHostAndSchemes(allowedOrigin)
            allowHost(host, schemes = schemes)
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
            val keyInfo = keyInfoForKey(apiKey)
            if (keyInfo == null) {
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ErrorResponse("Invalid or missing API key")
                )
                return@get
            }
            checkOrigin(call, keyInfo.appId)
            val lang = call.request.queryParameters["lang"]
            if (lang != null && lang !in ALLOWED_LANGUAGES) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Unsupported language: $lang")
                )
                return@get
            }
            call.respond(PollRepo.getAll(lang, keyInfo.appId, activeOnly = true))
        }

        rateLimit(RateLimitName("responses")) {
            post("/polls/{id}/responses") {
                val apiKey = call.request.headers["X-GhostPoll-Key"]
                val keyInfo = keyInfoForKey(apiKey)
                if (keyInfo == null) {
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        ErrorResponse("Invalid or missing API key")
                    )
                    return@post
                }
                if (!checkOrigin(call, keyInfo.appId)) return@post

                val pollId = call.parameters["id"]
                    ?: return@post call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse("Missing poll id")
                    )
                val response = call.receive<PollResponse>()
                validatePollResponse(response)?.let { msg ->
                    auditResponse(keyInfo.appId, keyInfo.keyLast4, null, "rejected_schema")
                    call.respond(HttpStatusCode.BadRequest, ErrorResponse(msg))
                    return@post
                }

                // Verify poll exists, belongs to app, and is active
                val now = System.currentTimeMillis()
                val pollRow = transaction {
                    Polls.selectAll().where { Polls.id eq pollId }.firstOrNull()
                }
                if (pollRow == null || pollRow[Polls.appId] != keyInfo.appId) {
                    auditResponse(keyInfo.appId, keyInfo.keyLast4, null, "rejected_cross_app")
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Poll not found"))
                    return@post
                }
                val expiresAt = pollRow[Polls.scheduledAt] + pollRow[Polls.duration] * 3_600_000L
                if (now < pollRow[Polls.scheduledAt] || now >= expiresAt) {
                    auditResponse(keyInfo.appId, keyInfo.keyLast4, null, "rejected_non_active")
                    call.respond(HttpStatusCode.Conflict, ErrorResponse("Poll is not active"))
                    return@post
                }

                // Per-install check
                val installIdRaw = call.request.headers["X-GhostPoll-Install"]
                var installHash: String? = null
                if (!installIdRaw.isNullOrBlank()) {
                    val installResult = enforceInstallLimits(keyInfo.appId, installIdRaw)
                    if (installResult != null) {
                        installHash = installResult.hash
                        if (installResult.revoked) {
                            quarantineResponse(
                                pollId, response.answer, response.language,
                                response.isFreeText, installHash, "install_revoked"
                            )
                            auditResponse(
                                keyInfo.appId,
                                keyInfo.keyLast4,
                                installHash,
                                "quarantined_install_revoked"
                            )
                            call.respond(
                                HttpStatusCode.Forbidden,
                                ErrorResponse("Install has been revoked due to anomalous activity.")
                            )
                            return@post
                        }
                    }
                }

                // Daily quota check
                val quota = transaction {
                    Apps.selectAll().where { Apps.id eq keyInfo.appId }.firstOrNull()
                        ?.get(Apps.dailyQuota) ?: 0
                }
                if (quota > 0) {
                    val count = transaction {
                        Responses.selectAll().count().toLong()
                    }
                    if (count >= quota.toLong()) {
                        quarantineResponse(
                            pollId, response.answer, response.language,
                            response.isFreeText, installHash, "quota_exceeded"
                        )
                        auditResponse(
                            keyInfo.appId,
                            keyInfo.keyLast4,
                            installHash,
                            "quarantined_quota"
                        )
                        call.respond(mapOf("status" to "ok"))
                        return@post
                    }
                }

                // Per-poll cap
                val maxResponses = pollRow[Polls.maxResponses]
                if (maxResponses != null) {
                    val capCount = transaction {
                        Responses.selectAll()
                            .where { Responses.pollId eq pollId }
                            .count().toLong()
                    }
                    if (capCount >= maxResponses.toLong()) {
                        quarantineResponse(
                            pollId, response.answer, response.language,
                            response.isFreeText, installHash, "poll_cap_exceeded"
                        )
                        auditResponse(
                            keyInfo.appId,
                            keyInfo.keyLast4,
                            installHash,
                            "quarantined_poll_cap"
                        )
                        call.respond(mapOf("status" to "ok"))
                        return@post
                    }
                }

                auditResponse(keyInfo.appId, keyInfo.keyLast4, installHash, "accepted")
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
            // The poll must belong to a real app so app-scoped fetching can find it.
            val appExists = transaction {
                Apps.selectAll().where { Apps.id eq request.appId }.count() > 0
            }
            if (!appExists) {
                call.respond(HttpStatusCode.BadRequest, ErrorResponse("Unknown appId"))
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

        get("/admin/quarantine/{pollId}") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin", "editor", "viewer")) return@get
            val pollId = call.parameters["pollId"]
                ?: return@get call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing poll id")
                )
            val rows = transaction {
                ResponsesQuarantine.selectAll()
                    .where { ResponsesQuarantine.pollId eq pollId }
                    .orderBy(ResponsesQuarantine.quarantinedAt to org.jetbrains.exposed.sql.SortOrder.DESC)
                    .map { row ->
                        mapOf(
                            "id" to row[ResponsesQuarantine.id],
                            "answer" to row[ResponsesQuarantine.answer],
                            "language" to row[ResponsesQuarantine.language],
                            "isFreeText" to row[ResponsesQuarantine.isFreeText],
                            "timestamp" to row[ResponsesQuarantine.timestamp],
                            "installHashTruncated" to (row[ResponsesQuarantine.installHash]?.take(8)),
                            "reason" to row[ResponsesQuarantine.reason],
                            "quarantinedAt" to row[ResponsesQuarantine.quarantinedAt]
                        )
                    }
            }
            call.respond(mapOf("pollId" to pollId, "responses" to rows))
        }

        post("/admin/quarantine/{id}/release") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin", "editor")) return@post
            val qid = call.parameters["id"]?.toIntOrNull()
                ?: return@post call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing quarantine id")
                )
            val moved = transaction {
                val row = ResponsesQuarantine.selectAll()
                    .where { ResponsesQuarantine.id eq qid }.firstOrNull()
                    ?: return@transaction false
                Responses.insert {
                    it[Responses.pollId] = row[ResponsesQuarantine.pollId]
                    it[Responses.answer] = row[ResponsesQuarantine.answer]
                    it[Responses.isFreeText] = row[ResponsesQuarantine.isFreeText]
                    it[Responses.language] = row[ResponsesQuarantine.language]
                    it[Responses.timestamp] = row[ResponsesQuarantine.timestamp]
                    it[Responses.occurrenceCount] = row[ResponsesQuarantine.occurrenceCount]
                    it[Responses.installHash] = row[ResponsesQuarantine.installHash]
                    it[Responses.firstSeenAt] = row[ResponsesQuarantine.firstSeenAt]
                }
                ResponsesQuarantine.deleteWhere { ResponsesQuarantine.id eq qid }
                true
            }
            if (moved) call.respond(mapOf("status" to "ok"))
            else call.respond(HttpStatusCode.NotFound, ErrorResponse("Quarantine entry not found"))
        }

        post("/admin/quarantine/{id}/discard") {
            val token = bearerToken(call.request.headers[HttpHeaders.Authorization])
            if (!requireRole(call, token, "admin")) return@post
            val qid = call.parameters["id"]?.toIntOrNull()
                ?: return@post call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("Missing quarantine id")
                )
            val deleted = transaction {
                ResponsesQuarantine.deleteWhere { ResponsesQuarantine.id eq qid } > 0
            }
            if (deleted) call.respond(mapOf("status" to "ok"))
            else call.respond(HttpStatusCode.NotFound, ErrorResponse("Quarantine entry not found"))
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
                    val keyLast4 = AppApiKeys
                        .selectAll()
                        .where { AppApiKeys.appId eq appRow[Apps.id] }
                        .firstOrNull()
                        ?.get(AppApiKeys.keyLast4)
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
                        maskedKey = maskApiKey(keyLast4),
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
            val salt = DatabaseFactory.generateInstallSalt()
            transaction {
                Apps.insert {
                    it[id] = newAppId
                    it[Apps.name] = name
                    it[createdAt] = now
                    it[createdBy] = session?.username
                    it[Apps.installSalt] = salt
                }
                AppApiKeys.insert {
                    it[keySha256] = DatabaseFactory.keySha256(newKey)
                    it[keyLast4] = DatabaseFactory.keyLast4(newKey)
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
            val keyLast4 = transaction {
                AppApiKeys
                    .selectAll()
                    .where { AppApiKeys.appId eq targetAppId }
                    .firstOrNull()
                    ?.get(AppApiKeys.keyLast4)
            }
            if (keyLast4 == null) {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("App not found"))
                return@get
            }
            call.respond(
                mapOf(
                    "keyLast4" to keyLast4,
                    "note" to "Full key shown only at creation/rotation time"
                )
            )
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
            val now = System.currentTimeMillis()
            val graceExpiry = now + 12L * 60 * 60 * 1_000
            val newSalt = DatabaseFactory.generateInstallSalt()
            transaction {
                val oldRow = AppApiKeys
                    .selectAll()
                    .where { AppApiKeys.appId eq targetAppId }
                    .firstOrNull()
                if (oldRow != null) {
                    AppApiKeysPrevious.insert {
                        it[keySha256] = oldRow[AppApiKeys.keySha256]
                        it[AppApiKeysPrevious.appId] = targetAppId
                        it[AppApiKeysPrevious.keyLast4] = oldRow[AppApiKeys.keyLast4]
                        it[AppApiKeysPrevious.createdAt] = oldRow[AppApiKeys.createdAt]
                        it[AppApiKeysPrevious.revokesAt] = graceExpiry
                    }
                    AppApiKeys.deleteWhere { AppApiKeys.appId eq targetAppId }
                }
                AppApiKeys.insert {
                    it[keySha256] = DatabaseFactory.keySha256(newKey)
                    it[AppApiKeys.keyLast4] = DatabaseFactory.keyLast4(newKey)
                    it[AppApiKeys.appId] = targetAppId
                    it[AppApiKeys.createdAt] = now
                }
                // Rotate install_salt so old install hashes are invalidated
                exec("UPDATE apps SET install_salt = '$newSalt' WHERE id = '$targetAppId'")
                exec("DELETE FROM install_meta WHERE app_id = '$targetAppId'")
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
                AppApiKeysPrevious.deleteWhere { AppApiKeysPrevious.appId eq targetAppId }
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
    if (request.appId.isBlank()) return "appId is required"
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
