package com.ghostpoll.sdk

import com.ghostpoll.sdk.GhostPollSdkClient.createDefaultClient
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal object GhostPollSdkClient {

    /**
     * HTTP client used for all SDK requests. Exposed as `internal var` so tests
     * can inject a [io.ktor.client.engine.mock.MockEngine] without touching
     * production code paths.
     *
     * Reset to [createDefaultClient] in test teardown.
     */
    internal var client: HttpClient = createDefaultClient()

    internal fun createDefaultClient(): HttpClient = HttpClient {
        install(ContentNegotiation) {
            // ignoreUnknownKeys = true: the server returns extra fields (duration,
            // scheduledAt, expiresAt) that the SDK does not need. Without this flag
            // kotlinx.serialization would throw on those unknown keys.
            json(Json { ignoreUnknownKeys = true })
        }
    }

    internal fun resetClient() {
        client.close()
        client = createDefaultClient()
    }

    @Serializable
    private data class ServerPoll(
        val id: String,
        val translations: List<ServerTranslation>,
        val status: String,
        val multipleChoice: Boolean = true
    )

    @Serializable
    private data class ServerTranslation(
        val language: String,
        val question: String,
        val options: List<String>
    )

    @Serializable
    private data class SubmitRequest(
        val pollId: String,
        val answer: String,
        val language: String
    )

    /**
     * Fetches all active polls from the server, mapped to [ActivePoll] using the
     * best available translation for [language] (falls back to "en", then any).
     */
    suspend fun fetchActivePolls(serverUrl: String, language: String): List<ActivePoll> {
        val polls: List<ServerPoll> = client
            .get("$serverUrl/polls?lang=$language")
            .body()
        return polls
            .filter { it.status == "active" }
            .mapNotNull { poll ->
                val translation = poll.translations.firstOrNull { it.language == language }
                    ?: poll.translations.firstOrNull { it.language == "en" }
                    ?: poll.translations.firstOrNull()
                    ?: return@mapNotNull null
                ActivePoll(
                    id = poll.id,
                    question = translation.question,
                    options = translation.options,
                    multipleChoice = poll.multipleChoice
                )
            }
    }

    /** Submits a single answer for a poll response. */
    suspend fun submitResponse(
        serverUrl: String,
        pollId: String,
        answer: String,
        language: String
    ) {
        client.post("$serverUrl/polls/$pollId/responses") {
            contentType(ContentType.Application.Json)
            setBody(SubmitRequest(pollId, answer, language))
        }
    }
}
