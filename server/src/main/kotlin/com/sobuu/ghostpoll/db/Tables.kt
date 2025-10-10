package com.sobuu.ghostpoll.db

import org.jetbrains.exposed.sql.Table

object Polls : Table() {
    val id = varchar("id", 36)
    val question = text("question")
    val options = text("options_json") // store as JSON
    override val primaryKey = PrimaryKey(id)
}

object Responses : Table() {
    val id = integer("id").autoIncrement()
    val pollId = varchar("poll_id", 36).references(Polls.id)
    val answer = text("answer")
    val timestamp = long("timestamp")
    override val primaryKey = PrimaryKey(id)
}