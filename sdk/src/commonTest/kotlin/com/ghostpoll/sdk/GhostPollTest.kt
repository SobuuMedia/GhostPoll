package com.ghostpoll.sdk

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GhostPollTest {

    private val fakeStore = FakeSeenPollsStore()

    @BeforeTest
    fun setup() {
        GhostPoll.seenPolls = fakeStore
        fakeStore.reset()
    }

    @AfterTest
    fun teardown() {
        GhostPoll.serverUrl = ""
        GhostPoll.language = "en"
        GhostPoll.seenPolls = FakeSeenPollsStore()
        GhostPoll.errorReporter = null
        GhostPollSdkClient.resetClient()
    }

    // -------------------------------------------------------------------------
    // init()
    // -------------------------------------------------------------------------

    @Test
    fun init_storesServerUrlTrimmingTrailingSlash() {
        GhostPoll.init("https://example.com/")
        assertEquals("https://example.com", GhostPoll.serverUrl)
    }

    @Test
    fun init_storesServerUrlWithoutTrailingSlashUnchanged() {
        GhostPoll.init("https://example.com")
        assertEquals("https://example.com", GhostPoll.serverUrl)
    }

    @Test
    fun init_storesSupportedLanguageAsLowercase() {
        GhostPoll.init("https://example.com", language = "ES")
        assertEquals("es", GhostPoll.language)
    }

    @Test
    fun init_fallsBackToEnForUnsupportedLanguage() {
        GhostPoll.init("https://example.com", language = "xx")
        assertEquals("en", GhostPoll.language)
    }

    @Test
    fun init_storesAllSupportedLanguages() {
        val supported = listOf("en", "es", "fr", "de", "pt", "it", "zh", "ja", "ko", "ar")
        for (lang in supported) {
            GhostPoll.init("https://example.com", language = lang)
            assertEquals(lang, GhostPoll.language, "Expected $lang to be stored as-is")
        }
    }

    @Test
    fun init_nullLanguageDoesNotThrow() {
        // Should auto-detect; just must not crash
        GhostPoll.init("https://example.com", language = null)
        assertTrue(GhostPoll.language in SUPPORTED_LANGUAGES)
    }

    // -------------------------------------------------------------------------
    // fetchActivePoll()
    // -------------------------------------------------------------------------

    @Test
    fun fetchActivePoll_throwsWhenNotInitialized() = runTest {
        GhostPoll.serverUrl = ""
        assertFailsWith<IllegalStateException> {
            GhostPoll.fetchActivePoll()
        }
    }

    @Test
    fun fetchActivePoll_returnsNullWhenServerReturnsEmptyList() = runTest {
        GhostPoll.init("http://test")
        GhostPollSdkClient.client = mockClientWith("[]")
        assertNull(GhostPoll.fetchActivePoll())
    }

    @Test
    fun fetchActivePoll_returnsNullWhenNoPollIsActive() = runTest {
        GhostPoll.init("http://test")
        GhostPollSdkClient.client = mockClientWith(
            pollsJson(scheduledPoll("p1"), finishedPoll("p2"))
        )
        assertNull(GhostPoll.fetchActivePoll())
    }

    @Test
    fun fetchActivePoll_returnsFirstActivePoll() = runTest {
        GhostPoll.init("http://test")
        GhostPollSdkClient.client = mockClientWith(
            pollsJson(
                activePoll("poll-1", question = "First?"),
                activePoll("poll-2", question = "Second?")
            )
        )
        val result = GhostPoll.fetchActivePoll()
        assertNotNull(result)
        assertEquals("poll-1", result.id)
        assertEquals("First?", result.question)
    }

    @Test
    fun fetchActivePoll_skipsSeenPolls() = runTest {
        GhostPoll.init("http://test")
        fakeStore.markAsSeen("poll-1")
        GhostPollSdkClient.client = mockClientWith(
            pollsJson(activePoll("poll-1"), activePoll("poll-2", question = "Visible"))
        )
        val result = GhostPoll.fetchActivePoll()
        assertNotNull(result)
        assertEquals("poll-2", result.id)
    }

    @Test
    fun fetchActivePoll_returnsNullWhenAllActivePollsAreSeen() = runTest {
        GhostPoll.init("http://test")
        fakeStore.markAsSeen("poll-1")
        fakeStore.markAsSeen("poll-2")
        GhostPollSdkClient.client = mockClientWith(
            pollsJson(activePoll("poll-1"), activePoll("poll-2"))
        )
        assertNull(GhostPoll.fetchActivePoll())
    }

    @Test
    fun fetchActivePoll_returnsNullOnNetworkErrorWithoutThrowing() = runTest {
        GhostPoll.init("http://test")
        GhostPollSdkClient.client = mockClientThrowing(RuntimeException("Network error"))
        assertNull(GhostPoll.fetchActivePoll())
    }

    @Test
    fun fetchActivePoll_returnsNullOnHttpErrorWithoutThrowing() = runTest {
        GhostPoll.init("http://test")
        GhostPollSdkClient.client = mockClientWith(
            body = "Internal Server Error",
            status = HttpStatusCode.InternalServerError,
            contentType = "text/plain"
        )
        assertNull(GhostPoll.fetchActivePoll())
    }

    @Test
    fun fetchActivePoll_rethrowsCancellationException() = runTest {
        // A cancelled composition/scope must propagate — never be swallowed as a "failed fetch".
        GhostPoll.init("http://test")
        GhostPollSdkClient.client =
            mockClientThrowing(CancellationException("scope left the composition"))
        assertFailsWith<CancellationException> {
            GhostPoll.fetchActivePoll()
        }
    }

    @Test
    fun fetchActivePoll_reportsGenuineErrorToReporter() = runTest {
        // Real failures (network/parse) are reported to the host reporter (e.g. CrashWatch) but
        // still return null so nothing surfaces to the user.
        GhostPoll.init("http://test")
        val reported = mutableListOf<Throwable>()
        GhostPoll.errorReporter = { reported.add(it) }
        GhostPollSdkClient.client = mockClientThrowing(RuntimeException("boom"))
        val result = GhostPoll.fetchActivePoll()
        assertNull(result)
        assertEquals(1, reported.size)
        assertEquals("boom", reported.first().message)
    }

    @Test
    fun fetchActivePoll_doesNotReportCancellationToReporter() = runTest {
        // Cancellation is normal lifecycle, not an error — it must not be reported to CrashWatch.
        GhostPoll.init("http://test")
        val reported = mutableListOf<Throwable>()
        GhostPoll.errorReporter = { reported.add(it) }
        GhostPollSdkClient.client = mockClientThrowing(CancellationException("cancel"))
        assertFailsWith<CancellationException> {
            GhostPoll.fetchActivePoll()
        }
        assertTrue(reported.isEmpty())
    }

    @Test
    fun fetchActivePoll_mapsOptionsCorrectly() = runTest {
        GhostPoll.init("http://test")
        GhostPollSdkClient.client = mockClientWith(
            pollsJson(activePoll("p1", options = listOf("Red", "Green", "Blue")))
        )
        val result = GhostPoll.fetchActivePoll()
        assertNotNull(result)
        assertEquals(listOf("Red", "Green", "Blue"), result.options)
    }

    @Test
    fun fetchActivePoll_mapsMultipleChoiceFlag() = runTest {
        GhostPoll.init("http://test")
        GhostPollSdkClient.client = mockClientWith(
            pollsJson(activePoll("p1", multipleChoice = true))
        )
        val result = GhostPoll.fetchActivePoll()
        assertNotNull(result)
        assertTrue(result.multipleChoice)
    }

    // -------------------------------------------------------------------------
    // submit()
    // -------------------------------------------------------------------------

    @Test
    fun submit_throwsWhenNotInitialized() = runTest {
        GhostPoll.serverUrl = ""
        assertFailsWith<IllegalStateException> {
            GhostPoll.submit("poll-1", listOf("A"))
        }
    }

    @Test
    fun submit_marksPollAsSeen() = runTest {
        GhostPoll.init("http://test")
        GhostPollSdkClient.client = mockCapturingClient()
        GhostPoll.submit("poll-1", listOf("Yes"))
        assertTrue(fakeStore.hasSeenPoll("poll-1"))
    }

    @Test
    fun submit_sendsSingleRequestForSingleAnswer() = runTest {
        GhostPoll.init("http://test")
        val urls = mutableListOf<String>()
        GhostPollSdkClient.client = mockCapturingClient(urls)
        GhostPoll.submit("poll-1", listOf("Yes"))
        assertEquals(1, urls.size)
    }

    @Test
    fun submit_sendsOneRequestPerAnswerForMultiChoice() = runTest {
        GhostPoll.init("http://test")
        val urls = mutableListOf<String>()
        GhostPollSdkClient.client = mockCapturingClient(urls)
        GhostPoll.submit("poll-1", listOf("A", "B", "C"))
        assertEquals(3, urls.size)
    }

    @Test
    fun submit_sendsRequestsToCorrectUrl() = runTest {
        GhostPoll.init("http://test.server")
        val urls = mutableListOf<String>()
        GhostPollSdkClient.client = mockCapturingClient(urls)
        GhostPoll.submit("poll-abc", listOf("Yes"))
        assertEquals("http://test.server/polls/poll-abc/responses", urls.first())
    }

    @Test
    fun submit_marksPollAsSeenEvenWithEmptyAnswerList() = runTest {
        GhostPoll.init("http://test")
        val urls = mutableListOf<String>()
        GhostPollSdkClient.client = mockCapturingClient(urls)
        GhostPoll.submit("poll-1", emptyList())
        assertTrue(fakeStore.hasSeenPoll("poll-1"))
        assertEquals(0, urls.size)
    }

    @Test
    fun submit_sendsWriteInAsFreeTextResponse() = runTest {
        GhostPoll.init("http://test")
        val bodies = mutableListOf<kotlinx.serialization.json.JsonObject>()
        GhostPollSdkClient.client = HttpClient(MockEngine { request ->
            val bytes = request.body.toByteArray()
            bodies.add(Json.parseToJsonElement(bytes.decodeToString()).jsonObject)
            respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        // One fixed option plus a write-in "Other" answer.
        GhostPoll.submit("poll-1", listOf("A"), otherText = "My own answer")
        assertEquals(2, bodies.size)
        val fixed = bodies.first { it["answer"]?.jsonPrimitive?.content == "A" }
        val writeIn = bodies.first { it["answer"]?.jsonPrimitive?.content == "My own answer" }
        // Default false is omitted from JSON, so the fixed answer must not be true.
        assertTrue(fixed["isFreeText"]?.jsonPrimitive?.content?.toBoolean() != true)
        assertEquals(true, writeIn["isFreeText"]?.jsonPrimitive?.content?.toBoolean())
    }

    @Test
    fun submit_ignoresBlankOtherText() = runTest {
        GhostPoll.init("http://test")
        val urls = mutableListOf<String>()
        GhostPollSdkClient.client = mockCapturingClient(urls)
        GhostPoll.submit("poll-1", listOf("A"), otherText = "   ")
        // Blank write-in is not submitted; only the fixed answer.
        assertEquals(1, urls.size)
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun mockClientWith(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        contentType: String = "application/json"
    ) = HttpClient(MockEngine {
        respond(body, status, headersOf(HttpHeaders.ContentType, contentType))
    }) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }

    private fun mockClientThrowing(ex: Throwable) = HttpClient(MockEngine { throw ex }) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }

    private fun mockCapturingClient(urls: MutableList<String> = mutableListOf()) =
        HttpClient(MockEngine { request ->
            urls.add(request.url.toString())
            respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }

    private fun pollsJson(vararg polls: String) = "[${polls.joinToString(",")}]"

    private fun activePoll(
        id: String,
        question: String = "Test question?",
        options: List<String> = listOf("A", "B"),
        multipleChoice: Boolean = false,
        language: String = "en"
    ) = """
        {
          "id": "$id",
          "translations": [{"language": "$language", "question": "$question", "options": ${options.toJsonArray()}}],
          "status": "active",
          "multipleChoice": $multipleChoice
        }
    """.trimIndent()

    private fun scheduledPoll(id: String) = """
        {"id":"$id","translations":[{"language":"en","question":"Q?","options":["A","B"]}],"status":"scheduled","multipleChoice":false}
    """.trimIndent()

    private fun finishedPoll(id: String) = """
        {"id":"$id","translations":[{"language":"en","question":"Q?","options":["A","B"]}],"status":"finished","multipleChoice":false}
    """.trimIndent()

    private fun List<String>.toJsonArray() = "[${joinToString(",") { "\"$it\"" }}]"
}
