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
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GhostPollSdkClientTest {

    @AfterTest
    fun teardown() {
        GhostPollSdkClient.resetClient()
    }

    // -------------------------------------------------------------------------
    // fetchActivePolls — status filtering
    // -------------------------------------------------------------------------

    @Test
    fun fetchActivePolls_returnsOnlyActivePolls() = runTest {
        setupMockEngine(
            """[
              {"id":"p1","translations":[{"language":"en","question":"Q1","options":["A","B"]}],"status":"active","multipleChoice":false},
              {"id":"p2","translations":[{"language":"en","question":"Q2","options":["A","B"]}],"status":"scheduled","multipleChoice":false},
              {"id":"p3","translations":[{"language":"en","question":"Q3","options":["A","B"]}],"status":"finished","multipleChoice":false}
            ]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertEquals(1, result.size)
        assertEquals("p1", result[0].id)
    }

    @Test
    fun fetchActivePolls_returnsEmptyListWhenNoActivePolls() = runTest {
        setupMockEngine(
            """[
              {"id":"p1","translations":[{"language":"en","question":"Q","options":["A"]}],"status":"scheduled","multipleChoice":false}
            ]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertTrue(result.isEmpty())
    }

    @Test
    fun fetchActivePolls_returnsEmptyListWhenServerReturnsEmptyArray() = runTest {
        setupMockEngine("[]")
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertTrue(result.isEmpty())
    }

    // -------------------------------------------------------------------------
    // fetchActivePolls — translation resolution
    // -------------------------------------------------------------------------

    @Test
    fun fetchActivePolls_usesRequestedLanguageTranslation() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[
              {"language":"en","question":"English","options":["A"]},
              {"language":"es","question":"Español","options":["B"]}
            ],"status":"active","multipleChoice":false}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "es")
        assertEquals("Español", result[0].question)
        assertEquals(listOf("B"), result[0].options)
    }

    @Test
    fun fetchActivePolls_fallsBackToEnWhenRequestedLanguageAbsent() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[
              {"language":"en","question":"English","options":["A"]}
            ],"status":"active","multipleChoice":false}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "de")
        assertEquals("English", result[0].question)
    }

    @Test
    fun fetchActivePolls_fallsBackToFirstTranslationWhenEnAbsent() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[
              {"language":"fr","question":"Français","options":["A"]}
            ],"status":"active","multipleChoice":false}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "de")
        assertEquals("Français", result[0].question)
    }

    @Test
    fun fetchActivePolls_skipsActivePolls_withNoTranslations() = runTest {
        setupMockEngine(
            """[
              {"id":"p1","translations":[],"status":"active","multipleChoice":false},
              {"id":"p2","translations":[{"language":"en","question":"Valid","options":["A","B"]}],"status":"active","multipleChoice":false}
            ]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertEquals(1, result.size)
        assertEquals("p2", result[0].id)
    }

    @Test
    fun fetchActivePolls_preferRequestedLanguageOverEn() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[
              {"language":"en","question":"English","options":["A"]},
              {"language":"fr","question":"Français","options":["B"]}
            ],"status":"active","multipleChoice":false}]"""
        )
        // When requesting "fr", should prefer "fr" over "en"
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "fr")
        assertEquals("Français", result[0].question)
    }

    // -------------------------------------------------------------------------
    // fetchActivePolls — data mapping
    // -------------------------------------------------------------------------

    @Test
    fun fetchActivePolls_mapsMultipleChoiceTrueCorrectly() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[{"language":"en","question":"Q","options":["A","B"]}],
               "status":"active","multipleChoice":true}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertTrue(result[0].multipleChoice)
    }

    @Test
    fun fetchActivePolls_mapsMultipleChoiceFalseCorrectly() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[{"language":"en","question":"Q","options":["A","B"]}],
               "status":"active","multipleChoice":false}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertFalse(result[0].multipleChoice)
    }

    @Test
    fun fetchActivePolls_mapsAllOptionsCorrectly() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[{"language":"en","question":"Q",
               "options":["Red","Green","Blue","Yellow"]}],
               "status":"active","multipleChoice":false}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertEquals(listOf("Red", "Green", "Blue", "Yellow"), result[0].options)
    }

    @Test
    fun fetchActivePolls_returnsMultipleActivePolls() = runTest {
        setupMockEngine(
            """[
              {"id":"p1","translations":[{"language":"en","question":"Q1","options":["A"]}],"status":"active","multipleChoice":false},
              {"id":"p2","translations":[{"language":"en","question":"Q2","options":["B"]}],"status":"active","multipleChoice":false}
            ]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertEquals(2, result.size)
        assertEquals("p1", result[0].id)
        assertEquals("p2", result[1].id)
    }

    @Test
    fun fetchActivePolls_ignoresUnknownFieldsFromServer() = runTest {
        // The real server returns duration, scheduledAt, expiresAt — these must not crash
        setupMockEngine(
            """[{"id":"p1","translations":[{"language":"en","question":"Q","options":["A","B"]}],
               "status":"active","multipleChoice":false,
               "duration":24,"scheduledAt":1000000,"expiresAt":87400000}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertEquals(1, result.size)
        assertEquals("p1", result[0].id)
    }

    // -------------------------------------------------------------------------
    // fetchActivePolls — request shape
    // -------------------------------------------------------------------------

    @Test
    fun fetchActivePolls_hitsCorrectUrlWithLanguageParam() = runTest {
        var capturedUrl = ""
        GhostPollSdkClient.client = capturingClient { req -> capturedUrl = req }
        GhostPollSdkClient.fetchActivePolls("http://my.server", "es")
        assertEquals("http://my.server/polls?lang=es", capturedUrl)
    }

    @Test
    fun fetchActivePolls_usesGetMethod() = runTest {
        var capturedMethod = ""
        GhostPollSdkClient.client = HttpClient(MockEngine { request ->
            capturedMethod = request.method.value
            respond("[]", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertEquals("GET", capturedMethod)
    }

    @Test
    fun fetchActivePolls_mapsAllowOtherTrue() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[{"language":"en","question":"Q","options":["A","B"]}],
               "status":"active","multipleChoice":false,"allowOther":true}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertTrue(result[0].allowOther)
    }

    @Test
    fun fetchActivePolls_defaultsAllowOtherFalseWhenAbsent() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[{"language":"en","question":"Q","options":["A","B"]}],
               "status":"active","multipleChoice":false}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertFalse(result[0].allowOther)
    }

    @Test
    fun fetchActivePolls_mapsOtherLabelFromChosenTranslation() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[{"language":"en","question":"Q","options":["A","B"],"otherLabel":"Something else"}],
               "status":"active","multipleChoice":false,"allowOther":true}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertEquals("Something else", result[0].otherLabel)
    }

    @Test
    fun fetchActivePolls_defaultsOtherLabelNullWhenAbsent() = runTest {
        setupMockEngine(
            """[{"id":"p1","translations":[{"language":"en","question":"Q","options":["A","B"]}],
               "status":"active","multipleChoice":false,"allowOther":true}]"""
        )
        val result = GhostPollSdkClient.fetchActivePolls("http://test", "en")
        assertNull(result[0].otherLabel)
    }

    // -------------------------------------------------------------------------
    // submitResponse — request shape
    // -------------------------------------------------------------------------

    @Test
    fun submitResponse_hitsCorrectUrl() = runTest {
        var capturedUrl = ""
        GhostPollSdkClient.client = capturingClient { req -> capturedUrl = req }
        GhostPollSdkClient.submitResponse("http://my.server", "poll-xyz", "Yes", "en")
        assertEquals("http://my.server/polls/poll-xyz/responses", capturedUrl)
    }

    @Test
    fun submitResponse_usesPostMethod() = runTest {
        var capturedMethod = ""
        GhostPollSdkClient.client = HttpClient(MockEngine { request ->
            capturedMethod = request.method.value
            respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        GhostPollSdkClient.submitResponse("http://test", "p1", "Yes", "en")
        assertEquals("POST", capturedMethod)
    }

    @Test
    fun submitResponse_sendsCorrectJsonBody() = runTest {
        var bodyJson: kotlinx.serialization.json.JsonObject? = null
        GhostPollSdkClient.client = HttpClient(MockEngine { request ->
            val bodyBytes = request.body.toByteArray()
            bodyJson = Json.parseToJsonElement(bodyBytes.decodeToString()).jsonObject
            respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        GhostPollSdkClient.submitResponse("http://test", "poll-99", "Option C", "fr")
        val body = checkNotNull(bodyJson)
        assertEquals("poll-99", body["pollId"]?.jsonPrimitive?.content)
        assertEquals("Option C", body["answer"]?.jsonPrimitive?.content)
        assertEquals("fr", body["language"]?.jsonPrimitive?.content)
        // Fixed-option answers are not free-text write-ins. The default value is
        // omitted from the JSON by kotlinx.serialization, so it must not be true.
        assertTrue(body["isFreeText"]?.jsonPrimitive?.content?.toBoolean() != true)
    }

    @Test
    fun submitResponse_sendsIsFreeTextTrueForWriteIn() = runTest {
        var bodyJson: kotlinx.serialization.json.JsonObject? = null
        GhostPollSdkClient.client = HttpClient(MockEngine { request ->
            val bodyBytes = request.body.toByteArray()
            bodyJson = Json.parseToJsonElement(bodyBytes.decodeToString()).jsonObject
            respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        GhostPollSdkClient.submitResponse(
            "http://test",
            "poll-99",
            "My own answer",
            "en",
            isFreeText = true
        )
        val body = checkNotNull(bodyJson)
        assertEquals("My own answer", body["answer"]?.jsonPrimitive?.content)
        assertTrue(body["isFreeText"]?.jsonPrimitive?.content?.toBoolean() == true)
    }

    @Test
    fun submitResponse_sendsContentTypeApplicationJson() = runTest {
        var capturedContentType = ""
        GhostPollSdkClient.client = HttpClient(MockEngine { request ->
            // For outgoing requests the body's Content-Type lives on the OutgoingContent,
            // not in request.headers, so read it from request.body.contentType.
            capturedContentType = request.body.contentType?.toString()
                ?: request.headers[HttpHeaders.ContentType] ?: ""
            respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        GhostPollSdkClient.submitResponse("http://test", "p1", "Yes", "en")
        assertTrue(capturedContentType.startsWith("application/json"))
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun setupMockEngine(json: String) {
        GhostPollSdkClient.client = HttpClient(MockEngine {
            respond(json, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
    }

    private fun capturingClient(onUrl: (String) -> Unit) =
        HttpClient(MockEngine { request ->
            onUrl(request.url.toString())
            respond("[]", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
}
