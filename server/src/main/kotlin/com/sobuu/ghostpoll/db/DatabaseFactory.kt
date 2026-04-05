package com.sobuu.ghostpoll.db

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.security.SecureRandom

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
            SchemaUtils.create(Polls, PollTranslations, Responses, ApiKeys)
            // Seed one API key on first startup if none exists yet.
            if (ApiKeys.selectAll().count() == 0L) {
                ApiKeys.insert {
                    it[keyValue] = generateApiKey()
                    it[createdAt] = System.currentTimeMillis()
                }
            }
        }
    }

    /** Generates a new API key: "gp_" prefix + 64 hex chars (32 random bytes). */
    fun generateApiKey(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return "gp_" + bytes.joinToString("") { "%02x".format(it) }
    }
}
