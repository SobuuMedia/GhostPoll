package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.db.DatabaseFactory
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable

@Serializable
data class Poll(val id: String, val question: String, val options: List<String>)

@Serializable
data class PollResponse(val pollId: String, val answer: String)

@Serializable
data class CreatePollRequest(val question: String, val options: List<String>)

val fakePolls = listOf(
    Poll("1", "What is your favorite color?", listOf("Red", "Blue", "Green"))
)

fun main() {
    DatabaseFactory.init()
    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        install(ContentNegotiation) { json() }
        routing {
            get("/polls") {
                call.respond(PollRepo.getAll())
            }

            post("/polls/{id}/responses") {
                val response = call.receive<PollResponse>()
                PollRepo.saveResponse(response)
                call.respond(mapOf("status" to "ok"))
            }

            post("/admin/polls") {
                val request = call.receive<CreatePollRequest>()
                val created = PollRepo.create(request.question, request.options)
                call.respond(created)
            }
        }
    }.start(wait = true)
}


fun Application.module() {
    routing {
        get("/") {
            call.respondText("Ktor: ${Greeting().greet()}")
        }
    }
}