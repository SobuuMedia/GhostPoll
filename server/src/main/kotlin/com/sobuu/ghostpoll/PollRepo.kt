package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.db.Polls
import com.sobuu.ghostpoll.db.Responses
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.UUID

object PollRepo {
    fun getAll(): List<Poll> = transaction {
        Polls.selectAll().map {
            Poll(
                id = it[Polls.id],
                question = it[Polls.question],
                options = Json.decodeFromString(it[Polls.options])
            )
        }
    }

    fun create(question: String, options: List<String>): Poll = transaction {
        val id = UUID.randomUUID().toString()
        Polls.insert {
            it[Polls.id] = id
            it[Polls.question] = question
            it[Polls.options] = Json.encodeToString(options)
        }
        Poll(id, question, options)
    }

    fun saveResponse(response: PollResponse) = transaction {
        Responses.insert {
            it[pollId] = response.pollId
            it[answer] = response.answer
            it[timestamp] = System.currentTimeMillis()
        }
    }
}
