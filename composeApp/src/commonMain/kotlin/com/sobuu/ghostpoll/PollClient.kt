package com.sobuu.ghostpoll

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable

@Serializable
data class Poll(val id: String, val question: String, val options: List<String>)

class PollClient(engine: HttpClientEngine) {
    private val client = HttpClient(engine) {
        install(ContentNegotiation) { json() }
    }

    suspend fun fetchPolls(): List<Poll> {
        return client.get("http://10.0.2.2:8080/polls").body()
    }

    suspend fun submitResponse(pollId: String, answer: String) {
        client.post("http://10.0.2.2:8080/polls/$pollId/responses") {
            setBody(mapOf("pollId" to pollId, "answer" to answer))
        }
    }
}