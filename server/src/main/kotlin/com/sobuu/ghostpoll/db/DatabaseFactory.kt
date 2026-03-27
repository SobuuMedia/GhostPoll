package com.sobuu.ghostpoll.db

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction

/** Manages the database connection and schema initialisation. */
object DatabaseFactory {

    /**
     * Initialises the database connection and creates missing tables.
     *
     * @param url JDBC connection URL. Defaults to the SQLite file `survey.db`
     *   in the working directory. Pass `"jdbc:sqlite::memory:"` for an isolated
     *   in-memory database during tests.
     */
    fun init(url: String = "jdbc:sqlite:survey.db") {
        Database.connect(url, driver = "org.sqlite.JDBC")
        transaction {
            SchemaUtils.createMissingTablesAndColumns(Polls, PollTranslations, Responses)
        }
    }
}
