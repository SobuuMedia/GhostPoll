package com.sobuu.ghostpoll.db

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction

object DatabaseFactory {
    fun init() {
        Database.Companion.connect("jdbc:sqlite:survey.db", driver = "org.sqlite.JDBC")
        transaction {
            SchemaUtils.create(Polls, Responses)
        }
    }
}