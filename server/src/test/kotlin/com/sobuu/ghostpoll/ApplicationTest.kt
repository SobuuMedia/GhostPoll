package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.db.AppApiKeys
import com.sobuu.ghostpoll.db.AppUsers
import com.sobuu.ghostpoll.db.Apps
import com.sobuu.ghostpoll.db.DatabaseFactory
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.transactions.transaction
import org.mindrot.jbcrypt.BCrypt
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Integration tests for all HTTP routes.
 *
 * Each test uses an isolated in-memory SQLite database so tests are fully
 * independent and leave no state on disk.
 */
class ApplicationTest {

    // -----------------------------------------------------------------------
    // Infrastructure helpers
    // -----------------------------------------------------------------------

    /** A valid API key seeded into every test DB, for the public (SDK) endpoints. */
    private val testApiKey = "gp_" + "a".repeat(64)

    /** The app that [testApiKey] belongs to; polls are created against this app. */
    private val testAppId = "11111111-1111-1111-1111-111111111111"

    /**
     * Runs [block] inside a [testApplication] with an in-memory SQLite
     * database and the full server configuration installed.
     */
    private fun withTestApp(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        // Use a unique temp file per test for complete isolation. SQLite :memory: databases
        // create a separate DB per pool connection, causing tables to be invisible across
        // connections in the same test. A temp file gives one shared database to all connections.
        val dbFile = java.io.File.createTempFile("ghostpoll_test_", ".db")
        dbFile.deleteOnExit()
        application {
            DatabaseFactory.init("jdbc:sqlite:${dbFile.absolutePath}")
            // Seed a test admin user so login tests work
            transaction {
                AppUsers.insert {
                    it[AppUsers.username] = "admin"
                    it[passwordHash] = BCrypt.hashpw("ghostpoll", BCrypt.gensalt())
                    it[AppUsers.role] = "admin"
                    it[createdAt] = System.currentTimeMillis()
                }
                // Seed an app + API key so the public (SDK) endpoints accept requests.
                Apps.insert {
                    it[Apps.id] = testAppId
                    it[Apps.name] = "test-app"
                    it[Apps.createdAt] = System.currentTimeMillis()
                    it[Apps.installSalt] = "00".repeat(32)
                }
                AppApiKeys.insert {
                    it[AppApiKeys.keySha256] = DatabaseFactory.keySha256(testApiKey)
                    it[AppApiKeys.keyLast4] = DatabaseFactory.keyLast4(testApiKey)
                    it[AppApiKeys.appId] = testAppId
                    it[AppApiKeys.createdAt] = System.currentTimeMillis()
                }
            }
            configureServer()
        }
        block()
    }

    /**
     * Returns an HTTP client pre-configured with JSON content negotiation,
     * suitable for sending and receiving JSON bodies in tests.
     */
    private fun ApplicationTestBuilder.jsonClient() = createClient {
        install(ContentNegotiation) { json() }
        install(io.ktor.client.plugins.DefaultRequest) {
            // Public (SDK) endpoints require a valid API key; admin endpoints ignore it.
            header("X-GhostPoll-Key", testApiKey)
        }
    }

    /** Logs in as admin and returns the session token. */
    private suspend fun ApplicationTestBuilder.loginAsAdmin(): String {
        val resp = jsonClient().post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("admin", "ghostpoll"))
        }
        assertEquals(HttpStatusCode.OK, resp.status, "Login must succeed before test proceeds")
        return Json.decodeFromString<LoginResponse>(resp.bodyAsText()).token
    }

    /** Creates a minimal valid poll and returns its ID. */
    private suspend fun ApplicationTestBuilder.createTestPoll(token: String): String {
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    translations = listOf(
                        PollTranslation(
                            "en",
                            "Favourite colour?",
                            listOf("Red", "Blue")
                        )
                    ),
                    duration = 24,
                    scheduledAt = System.currentTimeMillis(),
                    appId = testAppId
                )
            )
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        return Json.decodeFromString<Poll>(resp.bodyAsText()).id
    }

    // -----------------------------------------------------------------------
    // Health
    // -----------------------------------------------------------------------

    @Test
    fun `health endpoint returns ok`() = withTestApp {
        val resp = client.get("/health")
        assertEquals(HttpStatusCode.OK, resp.status)
        assertContains(resp.bodyAsText(), "ok")
    }

    // -----------------------------------------------------------------------
    // Authentication
    // -----------------------------------------------------------------------

    @Test
    fun `login with valid credentials returns a non-empty token`() = withTestApp {
        val resp = jsonClient().post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("admin", "ghostpoll"))
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        val body = Json.decodeFromString<LoginResponse>(resp.bodyAsText())
        assertTrue(body.token.isNotEmpty())
    }

    @Test
    fun `login with wrong password returns 401`() = withTestApp {
        val resp = jsonClient().post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("admin", "wrongpassword"))
        }
        assertEquals(HttpStatusCode.Unauthorized, resp.status)
    }

    @Test
    fun `login with wrong username returns 401`() = withTestApp {
        val resp = jsonClient().post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("nobody", "ghostpoll"))
        }
        assertEquals(HttpStatusCode.Unauthorized, resp.status)
    }

    @Test
    fun `login with blank username returns 400`() = withTestApp {
        val resp = jsonClient().post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("", "ghostpoll"))
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `login with blank password returns 400`() = withTestApp {
        val resp = jsonClient().post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("admin", ""))
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    // -----------------------------------------------------------------------
    // Public poll listing
    // -----------------------------------------------------------------------

    @Test
    fun `GET polls returns empty list when no polls exist`() = withTestApp {
        val resp = jsonClient().get("/polls")
        assertEquals(HttpStatusCode.OK, resp.status)
        assertEquals("[]", resp.bodyAsText().trim())
    }

    @Test
    fun `GET polls with unsupported lang returns 400`() = withTestApp {
        val resp = jsonClient().get("/polls?lang=xx")
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `GET polls with valid lang filter returns matching polls`() = withTestApp {
        val token = loginAsAdmin()
        createTestPoll(token)
        val resp = jsonClient().get("/polls?lang=en")
        assertEquals(HttpStatusCode.OK, resp.status)
        val polls = Json.decodeFromString<List<Poll>>(resp.bodyAsText())
        assertTrue(polls.isNotEmpty())
        assertTrue(polls.all { p -> p.translations.all { it.language == "en" } })
    }

    @Test
    fun `GET polls with lang filter that has no match returns empty list`() = withTestApp {
        val token = loginAsAdmin()
        createTestPoll(token) // English-only poll
        val resp = jsonClient().get("/polls?lang=ja")
        assertEquals(HttpStatusCode.OK, resp.status)
        val polls = Json.decodeFromString<List<Poll>>(resp.bodyAsText())
        assertTrue(polls.all { it.translations.isEmpty() })
    }

    // -----------------------------------------------------------------------
    // Public response submission
    // -----------------------------------------------------------------------

    @Test
    fun `POST response with valid data returns ok`() = withTestApp {
        val token = loginAsAdmin()
        val pollId = createTestPoll(token)
        val resp = jsonClient().post("/polls/$pollId/responses") {
            contentType(ContentType.Application.Json)
            setBody(PollResponse(pollId, "Red", "en"))
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        assertContains(resp.bodyAsText(), "ok")
    }

    @Test
    fun `POST response with blank answer returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val pollId = createTestPoll(token)
        val resp = jsonClient().post("/polls/$pollId/responses") {
            contentType(ContentType.Application.Json)
            setBody(PollResponse(pollId, "", "en"))
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `POST response with unsupported language returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val pollId = createTestPoll(token)
        val resp = jsonClient().post("/polls/$pollId/responses") {
            contentType(ContentType.Application.Json)
            setBody(PollResponse(pollId, "Red", "xx"))
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `POST response with answer exceeding 200 chars returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val pollId = createTestPoll(token)
        val resp = jsonClient().post("/polls/$pollId/responses") {
            contentType(ContentType.Application.Json)
            setBody(PollResponse(pollId, "x".repeat(201), "en"))
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    // -----------------------------------------------------------------------
    // Admin — list polls
    // -----------------------------------------------------------------------

    @Test
    fun `GET admin polls without token returns 401`() = withTestApp {
        val resp = client.get("/admin/polls")
        assertEquals(HttpStatusCode.Unauthorized, resp.status)
    }

    @Test
    fun `GET admin polls with fake token returns 401`() = withTestApp {
        val resp = client.get("/admin/polls") {
            header(HttpHeaders.Authorization, "Bearer not-a-real-token")
        }
        assertEquals(HttpStatusCode.Unauthorized, resp.status)
    }

    @Test
    fun `GET admin polls with valid token returns poll list`() = withTestApp {
        val token = loginAsAdmin()
        createTestPoll(token)
        val resp = jsonClient().get("/admin/polls") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        val polls = Json.decodeFromString<List<Poll>>(resp.bodyAsText())
        assertTrue(polls.isNotEmpty())
    }

    // -----------------------------------------------------------------------
    // Admin — create poll
    // -----------------------------------------------------------------------

    @Test
    fun `POST admin polls creates poll and returns it`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    translations = listOf(
                        PollTranslation(
                            "en",
                            "Best language?",
                            listOf("Kotlin", "Swift", "Rust")
                        )
                    ),
                    duration = 48,
                    scheduledAt = System.currentTimeMillis(),
                    appId = testAppId
                )
            )
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        val poll = Json.decodeFromString<Poll>(resp.bodyAsText())
        assertEquals("Best language?", poll.translations.first().question)
        assertEquals(3, poll.translations.first().options.size)
        assertEquals(48, poll.duration)
        assertEquals(testAppId, poll.appId)
    }

    @Test
    fun `POST admin polls with unknown appId returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    translations = listOf(PollTranslation("en", "Test?", listOf("A", "B"))),
                    duration = 24,
                    scheduledAt = System.currentTimeMillis(),
                    appId = "no-such-app"
                )
            )
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `POST admin polls with blank appId returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    translations = listOf(PollTranslation("en", "Test?", listOf("A", "B"))),
                    duration = 24,
                    scheduledAt = System.currentTimeMillis(),
                    appId = ""
                )
            )
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `GET polls only returns the calling app's polls`() = withTestApp {
        val token = loginAsAdmin()
        // A poll created against the seeded test app...
        createTestPoll(token)

        // ...is visible to that app's key.
        val ownResp = jsonClient().get("/polls")
        assertEquals(HttpStatusCode.OK, ownResp.status)
        assertTrue(Json.decodeFromString<List<Poll>>(ownResp.bodyAsText()).isNotEmpty())

        // A second app with its own key sees none of the first app's polls.
        val otherKey = "gp_" + "b".repeat(64)
        val otherAppId = "22222222-2222-2222-2222-222222222222"
        transaction {
            Apps.insert {
                it[Apps.id] = otherAppId
                it[Apps.name] = "other-app"
                it[Apps.createdAt] = System.currentTimeMillis()
                it[Apps.installSalt] = "11".repeat(32)
            }
            AppApiKeys.insert {
                it[AppApiKeys.keySha256] = DatabaseFactory.keySha256(otherKey)
                it[AppApiKeys.keyLast4] = DatabaseFactory.keyLast4(otherKey)
                it[AppApiKeys.appId] = otherAppId
                it[AppApiKeys.createdAt] = System.currentTimeMillis()
            }
        }
        val otherResp = createClient {
            install(ContentNegotiation) { json() }
        }.get("/polls") { header("X-GhostPoll-Key", otherKey) }
        assertEquals(HttpStatusCode.OK, otherResp.status)
        assertTrue(Json.decodeFromString<List<Poll>>(otherResp.bodyAsText()).isEmpty())
    }

    @Test
    fun `POST admin polls without token returns 401`() = withTestApp {
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            setBody(
                CreatePollRequest(
                    translations = listOf(PollTranslation("en", "Test?", listOf("A", "B"))),
                    duration = 24,
                    scheduledAt = System.currentTimeMillis()
                )
            )
        }
        assertEquals(HttpStatusCode.Unauthorized, resp.status)
    }

    @Test
    fun `POST admin polls with empty translations returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(CreatePollRequest(emptyList(), 24, System.currentTimeMillis()))
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `POST admin polls with only one option returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    listOf(PollTranslation("en", "Test?", listOf("Only one"))),
                    24,
                    System.currentTimeMillis()
                )
            )
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `POST admin polls with more than 10 options returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    listOf(PollTranslation("en", "Test?", List(11) { "opt$it" })),
                    24,
                    System.currentTimeMillis()
                )
            )
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `POST admin polls with duration 0 returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    listOf(PollTranslation("en", "Test?", listOf("A", "B"))),
                    0,
                    System.currentTimeMillis()
                )
            )
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `POST admin polls with duration greater than 168 returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    listOf(PollTranslation("en", "Test?", listOf("A", "B"))),
                    169,
                    System.currentTimeMillis()
                )
            )
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `POST admin polls with unsupported language returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    listOf(PollTranslation("xx", "Test?", listOf("A", "B"))),
                    24,
                    System.currentTimeMillis()
                )
            )
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `POST admin polls with blank question returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    listOf(PollTranslation("en", "", listOf("A", "B"))),
                    24,
                    System.currentTimeMillis()
                )
            )
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `POST admin polls with question exceeding 500 chars returns 400`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    listOf(PollTranslation("en", "x".repeat(501), listOf("A", "B"))),
                    24,
                    System.currentTimeMillis()
                )
            )
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    // -----------------------------------------------------------------------
    // Admin — results
    // -----------------------------------------------------------------------

    @Test
    fun `GET admin results without token returns 401`() = withTestApp {
        val resp = client.get("/admin/polls/any-id/results")
        assertEquals(HttpStatusCode.Unauthorized, resp.status)
    }

    @Test
    fun `GET admin results returns empty map when no votes submitted`() = withTestApp {
        val token = loginAsAdmin()
        val pollId = createTestPoll(token)
        val resp = jsonClient().get("/admin/polls/$pollId/results") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        val results = Json.decodeFromString<PollResults>(resp.bodyAsText())
        assertEquals(pollId, results.pollId)
        assertTrue(results.results.isEmpty())
    }

    @Test
    fun `GET admin results aggregates submitted votes correctly`() = withTestApp {
        val token = loginAsAdmin()
        val pollId = createTestPoll(token)

        // 2× Red, 1× Blue
        repeat(2) {
            jsonClient().post("/polls/$pollId/responses") {
                contentType(ContentType.Application.Json)
                setBody(PollResponse(pollId, "Red", "en"))
            }
        }
        jsonClient().post("/polls/$pollId/responses") {
            contentType(ContentType.Application.Json)
            setBody(PollResponse(pollId, "Blue", "en"))
        }

        val resp = jsonClient().get("/admin/polls/$pollId/results") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        val results = Json.decodeFromString<PollResults>(resp.bodyAsText())
        assertEquals(2, results.results["Red"])
        assertEquals(1, results.results["Blue"])
    }

    // -----------------------------------------------------------------------
    // Write-in ("Other") option
    // -----------------------------------------------------------------------

    @Test
    fun `poll defaults to allowOther false`() = withTestApp {
        val token = loginAsAdmin()
        val pollId = createTestPoll(token)
        val resp = jsonClient().get("/admin/polls") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        val polls = Json.decodeFromString<List<Poll>>(resp.bodyAsText())
        assertEquals(false, polls.first { it.id == pollId }.allowOther)
    }

    @Test
    fun `POST admin polls with allowOther true persists and is returned`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    translations = listOf(
                        PollTranslation("en", "Best language?", listOf("Kotlin", "Swift"))
                    ),
                    duration = 24,
                    scheduledAt = System.currentTimeMillis(),
                    allowOther = true,
                    appId = testAppId
                )
            )
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        val created = Json.decodeFromString<Poll>(resp.bodyAsText())
        assertTrue(created.allowOther)

        // And it survives a round-trip through the public listing.
        val listResp = jsonClient().get("/polls")
        val polls = Json.decodeFromString<List<Poll>>(listResp.bodyAsText())
        assertTrue(polls.first { it.id == created.id }.allowOther)
    }

    @Test
    fun `translation otherLabel defaults to null`() = withTestApp {
        val token = loginAsAdmin()
        val pollId = createTestPoll(token)
        val resp = jsonClient().get("/admin/polls") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        val polls = Json.decodeFromString<List<Poll>>(resp.bodyAsText())
        assertNull(polls.first { it.id == pollId }.translations.first().otherLabel)
    }

    @Test
    fun `POST admin polls persists per-language otherLabel and returns it`() = withTestApp {
        val token = loginAsAdmin()
        val resp = jsonClient().post("/admin/polls") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                CreatePollRequest(
                    translations = listOf(
                        PollTranslation(
                            "en",
                            "Best language?",
                            listOf("Kotlin", "Swift"),
                            otherLabel = "Something else"
                        )
                    ),
                    duration = 24,
                    scheduledAt = System.currentTimeMillis(),
                    allowOther = true,
                    appId = testAppId
                )
            )
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        val created = Json.decodeFromString<Poll>(resp.bodyAsText())
        assertEquals("Something else", created.translations.first().otherLabel)

        // And it survives a round-trip through the public listing.
        val listResp = jsonClient().get("/polls")
        val polls = Json.decodeFromString<List<Poll>>(listResp.bodyAsText())
        assertEquals(
            "Something else",
            polls.first { it.id == created.id }.translations.first().otherLabel
        )
    }

    @Test
    fun `write-in responses are bucketed into writeIns and excluded from results`() = withTestApp {
        val token = loginAsAdmin()
        val pollId = createTestPoll(token) // options Red, Blue

        // Two fixed votes for Red, plus two free-text write-ins.
        repeat(2) {
            jsonClient().post("/polls/$pollId/responses") {
                contentType(ContentType.Application.Json)
                setBody(PollResponse(pollId, "Red", "en"))
            }
        }
        jsonClient().post("/polls/$pollId/responses") {
            contentType(ContentType.Application.Json)
            setBody(PollResponse(pollId, "Green", "en", isFreeText = true))
        }
        jsonClient().post("/polls/$pollId/responses") {
            contentType(ContentType.Application.Json)
            setBody(PollResponse(pollId, "Yellow", "en", isFreeText = true))
        }

        val resp = jsonClient().get("/admin/polls/$pollId/results") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        val results = Json.decodeFromString<PollResults>(resp.bodyAsText())
        // Fixed option counted normally.
        assertEquals(2, results.results["Red"])
        // Free-text answers do NOT appear as their own result buckets.
        assertNull(results.results["Green"])
        assertNull(results.results["Yellow"])
        // They are collected as write-ins.
        assertEquals(2, results.writeIns.size)
        assertContains(results.writeIns, "Green")
        assertContains(results.writeIns, "Yellow")
    }

    // -----------------------------------------------------------------------
    // Security headers
    // -----------------------------------------------------------------------

    @Test
    fun `responses include X-Content-Type-Options nosniff header`() = withTestApp {
        val resp = client.get("/health")
        assertEquals("nosniff", resp.headers["X-Content-Type-Options"])
    }

    @Test
    fun `responses include X-Frame-Options DENY header`() = withTestApp {
        val resp = client.get("/health")
        assertEquals("DENY", resp.headers["X-Frame-Options"])
    }

    @Test
    fun `responses include X-XSS-Protection header`() = withTestApp {
        val resp = client.get("/health")
        assertNotNull(resp.headers["X-XSS-Protection"])
    }

    // -----------------------------------------------------------------------
    // Validation unit tests
    // -----------------------------------------------------------------------

    @Test
    fun `validateCreatePollRequest accepts valid request`() {
        val req = CreatePollRequest(
            listOf(PollTranslation("en", "Valid question?", listOf("A", "B"))),
            duration = 24,
            scheduledAt = System.currentTimeMillis(),
            appId = testAppId
        )
        assertNull(validateCreatePollRequest(req))
    }

    @Test
    fun `validateCreatePollRequest rejects empty translations`() {
        assertNotNull(
            validateCreatePollRequest(
                CreatePollRequest(emptyList(), 24, System.currentTimeMillis())
            )
        )
    }

    @Test
    fun `validateCreatePollRequest rejects duration below 1`() {
        assertNotNull(
            validateCreatePollRequest(
                CreatePollRequest(listOf(PollTranslation("en", "Q?", listOf("A", "B"))), 0, 0L)
            )
        )
    }

    @Test
    fun `validateCreatePollRequest rejects duration above 168`() {
        assertNotNull(
            validateCreatePollRequest(
                CreatePollRequest(listOf(PollTranslation("en", "Q?", listOf("A", "B"))), 169, 0L)
            )
        )
    }

    @Test
    fun `validateCreatePollRequest accepts boundary duration of 1`() {
        assertNull(
            validateCreatePollRequest(
                CreatePollRequest(
                    listOf(PollTranslation("en", "Q?", listOf("A", "B"))),
                    1,
                    0L,
                    appId = testAppId
                )
            )
        )
    }

    @Test
    fun `validateCreatePollRequest accepts boundary duration of 168`() {
        assertNull(
            validateCreatePollRequest(
                CreatePollRequest(
                    listOf(PollTranslation("en", "Q?", listOf("A", "B"))),
                    168,
                    0L,
                    appId = testAppId
                )
            )
        )
    }

    @Test
    fun `validateCreatePollRequest rejects fewer than 2 options`() {
        assertNotNull(
            validateCreatePollRequest(
                CreatePollRequest(listOf(PollTranslation("en", "Q?", listOf("A"))), 24, 0L)
            )
        )
    }

    @Test
    fun `validateCreatePollRequest rejects more than 10 options`() {
        assertNotNull(
            validateCreatePollRequest(
                CreatePollRequest(
                    listOf(PollTranslation("en", "Q?", List(11) { "opt$it" })),
                    24,
                    0L
                )
            )
        )
    }

    @Test
    fun `validateCreatePollRequest rejects unsupported language`() {
        assertNotNull(
            validateCreatePollRequest(
                CreatePollRequest(listOf(PollTranslation("xx", "Q?", listOf("A", "B"))), 24, 0L)
            )
        )
    }

    @Test
    fun `validateCreatePollRequest rejects blank question`() {
        assertNotNull(
            validateCreatePollRequest(
                CreatePollRequest(listOf(PollTranslation("en", "  ", listOf("A", "B"))), 24, 0L)
            )
        )
    }

    @Test
    fun `validateCreatePollRequest rejects question longer than 500 chars`() {
        assertNotNull(
            validateCreatePollRequest(
                CreatePollRequest(
                    listOf(PollTranslation("en", "x".repeat(501), listOf("A", "B"))),
                    24,
                    0L
                )
            )
        )
    }

    @Test
    fun `validateCreatePollRequest rejects option longer than 200 chars`() {
        assertNotNull(
            validateCreatePollRequest(
                CreatePollRequest(
                    listOf(PollTranslation("en", "Q?", listOf("x".repeat(201), "B"))),
                    24,
                    0L
                )
            )
        )
    }

    @Test
    fun `validatePollResponse accepts valid response`() {
        assertNull(validatePollResponse(PollResponse("id", "Red", "en")))
    }

    @Test
    fun `validatePollResponse rejects blank answer`() {
        assertNotNull(validatePollResponse(PollResponse("id", "", "en")))
    }

    @Test
    fun `validatePollResponse rejects unsupported language`() {
        assertNotNull(validatePollResponse(PollResponse("id", "Red", "xx")))
    }

    @Test
    fun `validatePollResponse rejects answer longer than 200 chars`() {
        assertNotNull(validatePollResponse(PollResponse("id", "x".repeat(201), "en")))
    }

    // -----------------------------------------------------------------------
    // Token helper tests
    // -----------------------------------------------------------------------

    @Test
    fun `bearerToken extracts token from valid header`() {
        assertEquals("my-token", bearerToken("Bearer my-token"))
    }

    @Test
    fun `bearerToken returns null for null header`() {
        assertNull(bearerToken(null))
    }

    @Test
    fun `bearerToken returns null for empty bearer`() {
        assertNull(bearerToken("Bearer "))
    }

    @Test
    fun `getSession returns null for null`() {
        assertNull(getSession(null))
    }

    @Test
    fun `getSession returns null for unknown token`() {
        assertNull(getSession("unknown-token"))
    }

    // -----------------------------------------------------------------------
    // maskApiKey tests
    // -----------------------------------------------------------------------

    @Test
    fun `maskApiKey blocks all but last 4 chars`() {
        val masked = maskApiKey("gp_abc123def4567890")
        assertTrue(masked.endsWith("7890"))
        assertEquals(masked.length, "gp_abc123def4567890".length)
        assertTrue(masked.substring(0, masked.length - 4).all { it == '•' })
    }

    @Test
    fun `maskApiKey shows bullets plus last4 for short input`() {
        // With only the last 4 chars available, the mask prepends bullets.
        val masked4 = maskApiKey("abcd")
        assertTrue(masked4.endsWith("abcd"))
        assertTrue(masked4.length > 4)
        val masked2 = maskApiKey("ab")
        assertTrue(masked2.endsWith("ab"))
    }

    @Test
    fun `maskApiKey produces bullet prefix for 5-char key`() {
        val masked = maskApiKey("12345")
        assertEquals(5, masked.length)
        assertEquals("5", masked.last().toString())
        assertTrue(masked.first() == '•')
    }
}
