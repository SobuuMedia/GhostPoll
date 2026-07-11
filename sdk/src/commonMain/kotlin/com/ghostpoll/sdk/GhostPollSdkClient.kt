package com.ghostpoll.sdk

import com.ghostpoll.sdk.GhostPollSdkClient.createDefaultClient
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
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
        val multipleChoice: Boolean = true,
        val allowOther: Boolean = false
    )

    @Serializable
    private data class ServerTranslation(
        val language: String,
        val question: String,
        val options: List<String>,
        val otherLabel: String? = null
    )

    @Serializable
    private data class SubmitRequest(
        val pollId: String,
        val answer: String,
        val language: String,
        val isFreeText: Boolean = false
    )

    /**
     * Fetches all active polls from the server, mapped to [ActivePoll] using the
     * best available translation for [language] (falls back to "en", then any).
     *
     * @throws GhostPollUnauthorizedException if the server returns 401 (bad or missing API key).
     */
    suspend fun fetchActivePolls(
        serverUrl: String,
        language: String,
        apiKey: String? = null
    ): List<ActivePoll> {
        val response = client.get("$serverUrl/polls?lang=$language") {
            apiKey?.let { header("X-GhostPoll-Key", it) }
            header("X-GhostPoll-Install", GhostPoll.seenPolls.installId())
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            throw GhostPollUnauthorizedException(
                "GhostPoll: unauthorized — the API key is missing or invalid. " +
                        "Pass your key via GhostPoll.init(apiKey = \"...\")."
            )
        }
        val polls: List<ServerPoll> = response.body()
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
                    multipleChoice = poll.multipleChoice,
                    allowOther = poll.allowOther,
                    otherLabel = translation.otherLabel
                )
            }
    }

    /**
     * Submits a single answer for a poll response.
     *
     * @throws GhostPollUnauthorizedException if the server returns 401 (bad or missing API key).
     */
    suspend fun submitResponse(
        serverUrl: String,
        pollId: String,
        answer: String,
        language: String,
        apiKey: String? = null,
        isFreeText: Boolean = false
    ) {
        val response = client.post("$serverUrl/polls/$pollId/responses") {
            contentType(ContentType.Application.Json)
            apiKey?.let { header("X-GhostPoll-Key", it) }
            header("X-GhostPoll-Install", GhostPoll.seenPolls.installId())
            setBody(SubmitRequest(pollId, answer, language, isFreeText))
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            throw GhostPollUnauthorizedException(
                "GhostPoll: unauthorized — the API key is missing or invalid. " +
                        "Pass your key via GhostPoll.init(apiKey = \"...\")."
            )
        }
    }
}
