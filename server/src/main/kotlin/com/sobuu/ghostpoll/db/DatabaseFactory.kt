package com.sobuu.ghostpoll.db

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.Transaction
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.mindrot.jbcrypt.BCrypt
import java.security.SecureRandom

/** Manages the database connection and schema initialisation. */
object DatabaseFactory {

    /**
     * Initialises the database connection and creates missing tables.
     *
     * @param url JDBC connection URL. Defaults to the SQLite file `survey.db`
     *   in the working directory. Pass `"jdbc:sqlite::memory:"` for an isolated
     *   in-memory database during tests.
     * @param adminUser Optional admin username from environment (used to seed on first run).
     * @param adminPass Optional admin password from environment (used to seed on first run).
     */
    fun init(
        url: String = "jdbc:sqlite:survey.db",
        adminUser: String? = null,
        adminPass: String? = null
    ) {
        Database.connect(url, driver = "org.sqlite.JDBC")
        transaction {
            SchemaUtils.create(Polls, PollTranslations, Responses, ApiKeys, AppUsers)
            migratePollsTable()

            // Seed one API key on first startup if none exists yet.
            if (ApiKeys.selectAll().count() == 0L) {
                ApiKeys.insert {
                    it[keyValue] = generateApiKey()
                    it[createdAt] = System.currentTimeMillis()
                }
            }

            // Seed admin user from environment variables on first startup.
            if (AppUsers.selectAll().count() == 0L &&
                !adminUser.isNullOrBlank() && !adminPass.isNullOrBlank()
            ) {
                AppUsers.insert {
                    it[username] = adminUser
                    it[passwordHash] = BCrypt.hashpw(adminPass, BCrypt.gensalt())
                    it[role] = "admin"
                    it[createdAt] = System.currentTimeMillis()
                }
            }
        }
    }

    /**
     * Migrates the Polls table by adding missing columns for polls created
     * before the audit-trail fields were introduced.
     */
    private fun Transaction.migratePollsTable() {
        val hasCreatedAt = try {
            exec("SELECT created_at FROM polls LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasCreatedAt) {
            exec("ALTER TABLE polls ADD COLUMN created_at INTEGER DEFAULT 0")
            exec("ALTER TABLE polls ADD COLUMN finished_at INTEGER")
            exec("ALTER TABLE polls ADD COLUMN archived_at INTEGER")
            exec("ALTER TABLE polls ADD COLUMN created_by TEXT")
        }
    }

    /** Generates a new API key: "gp_" prefix + 64 hex chars (32 random bytes). */
    fun generateApiKey(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return "gp_" + bytes.joinToString("") { "%02x".format(it) }
    }
}
