package com.sobuu.ghostpoll.db

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.Transaction
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.mindrot.jbcrypt.BCrypt
import java.security.SecureRandom

object DatabaseFactory {

    /**
     * Selects the JDBC driver class for a connection [url] by its scheme.
     * Supports SQLite (default/local) and PostgreSQL (Docker/production).
     */
    fun driverFor(url: String): String = when {
        isSqlite(url) -> "org.sqlite.JDBC"
        url.startsWith("jdbc:postgresql", ignoreCase = true) -> "org.postgresql.Driver"
        else -> throw IllegalArgumentException("Unsupported JDBC url: $url")
    }

    /** True when [url] targets SQLite. Drives which legacy migrations run. */
    fun isSqlite(url: String): Boolean = url.startsWith("jdbc:sqlite", ignoreCase = true)

    fun init(
        url: String = "jdbc:sqlite:survey.db",
        adminUser: String? = null,
        adminPass: String? = null
    ) {
        Database.connect(url, driver = driverFor(url))
        // The legacy migrations below use try/SELECT/catch column probes and
        // SQLite-specific SQL (RANDOMBLOB/HEX/SUBSTR). A failed statement aborts
        // the whole transaction on Postgres, so they only run for SQLite. Fresh
        // Postgres deployments get their full schema from SchemaUtils.create.
        val sqlite = isSqlite(url)
        transaction {
            val droppedLegacy = if (sqlite) {
                try {
                    exec("DROP TABLE IF EXISTS api_keys")
                    true
                } catch (_: Exception) {
                    false
                }
            } else false

            SchemaUtils.create(
                Polls,
                PollTranslations,
                Responses,
                ResponsesQuarantine,
                Apps,
                AppApiKeys,
                AppApiKeysPrevious,
                AppAssignments,
                AppUsers,
                InstallMeta,
                AuditLog
            )
            if (sqlite) {
                migratePollsTable()
                migrateResponsesTable()
                migrateRateLimitsTable()
                migrateAppApiKeysToHashed()
                migrateAppsHardening()
            }

            if (droppedLegacy) {
                println(
                    "Migrated to multi-app schema. Old single-key dropped — " +
                            "create at least one App via the admin UI."
                )
            }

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

        val hasAllowOther = try {
            exec("SELECT allow_other FROM polls LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasAllowOther) {
            exec("ALTER TABLE polls ADD COLUMN allow_other INTEGER DEFAULT 0")
        }

        val hasMaxResponses = try {
            exec("SELECT max_responses FROM polls LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasMaxResponses) {
            exec("ALTER TABLE polls ADD COLUMN max_responses INTEGER")
        }
    }

    private fun Transaction.migrateResponsesTable() {
        val hasIsFreeText = try {
            exec("SELECT is_free_text FROM responses LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasIsFreeText) {
            exec("ALTER TABLE responses ADD COLUMN is_free_text INTEGER DEFAULT 0")
        }

        val hasOccurrenceCount = try {
            exec("SELECT occurrence_count FROM responses LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasOccurrenceCount) {
            exec("ALTER TABLE responses ADD COLUMN occurrence_count INTEGER DEFAULT 1")
        }

        val hasInstallHash = try {
            exec("SELECT install_hash FROM responses LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasInstallHash) {
            exec("ALTER TABLE responses ADD COLUMN install_hash TEXT")
        }

        val hasFirstSeenAt = try {
            exec("SELECT first_seen_at FROM responses LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasFirstSeenAt) {
            exec("ALTER TABLE responses ADD COLUMN first_seen_at INTEGER")
            exec("UPDATE responses SET first_seen_at = timestamp WHERE first_seen_at IS NULL OR first_seen_at = 0")
        }
    }

    private fun Transaction.migrateRateLimitsTable() {
        // If rate_limits exists with an 'ip' column, migrate to ip_hash.
        val hasRateLimits = try {
            exec("SELECT 1 FROM rate_limits LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasRateLimits) return

        val hasIp = try {
            exec("SELECT ip FROM rate_limits LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (hasIp) {
            // Drop the old ip column; add ip_hash and bucket_key.
            try {
                exec("ALTER TABLE rate_limits RENAME TO rate_limits_old")
            } catch (_: Exception) {
            }
            exec(
                """CREATE TABLE IF NOT EXISTS rate_limits (
                   ip_hash TEXT NOT NULL DEFAULT '',
                   action TEXT NOT NULL,
                   bucket_key TEXT,
                   attempted_at INTEGER NOT NULL)
                """.trimMargin()
            )
            exec("INSERT INTO rate_limits (ip_hash, action, attempted_at) SELECT '', action, attempted_at FROM rate_limits_old")
            exec("DROP TABLE IF EXISTS rate_limits_old")
        }

        val hasIpHash = try {
            exec("SELECT ip_hash FROM rate_limits LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasIpHash) {
            exec("ALTER TABLE rate_limits ADD COLUMN ip_hash TEXT NOT NULL DEFAULT ''")
        }

        val hasBucketKey = try {
            exec("SELECT bucket_key FROM rate_limits LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasBucketKey) {
            exec("ALTER TABLE rate_limits ADD COLUMN bucket_key TEXT")
        }
    }

    private fun Transaction.migrateAppApiKeysToHashed() {
        val hasKeyValue = try {
            exec("SELECT key_value FROM app_api_keys LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (hasKeyValue) {
            // Migrate from raw key_value to hashed storage.
            // This is lossy — after migration, rotate every key.
            exec("ALTER TABLE app_api_keys ADD COLUMN key_sha256 TEXT NOT NULL DEFAULT ''")
            exec("ALTER TABLE app_api_keys ADD COLUMN key_last4 TEXT NOT NULL DEFAULT ''")
            exec("UPDATE app_api_keys SET key_sha256 = key_value, key_last4 = SUBSTR(key_value, -4, 4)")
            exec("ALTER TABLE app_api_keys DROP COLUMN key_value")
        }

        val hasKeySha256 = try {
            exec("SELECT key_sha256 FROM app_api_keys LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasKeySha256) {
            // fresh schema — Table object handles creation
        }
    }

    private fun Transaction.migrateAppsHardening() {
        val hasInstallSalt = try {
            exec("SELECT install_salt FROM apps LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasInstallSalt) {
            exec("ALTER TABLE apps ADD COLUMN install_salt TEXT NOT NULL DEFAULT ''")
            // Backfill install_salt for existing apps
            exec("UPDATE apps SET install_salt = LOWER(HEX(RANDOMBLOB(32))) WHERE install_salt = ''")
        }

        val hasDailyQuota = try {
            exec("SELECT daily_quota FROM apps LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasDailyQuota) {
            exec("ALTER TABLE apps ADD COLUMN daily_quota INTEGER NOT NULL DEFAULT 10000")
        }

        val hasAllowedOrigins = try {
            exec("SELECT allowed_origins FROM apps LIMIT 1")
            true
        } catch (_: Exception) {
            false
        }
        if (!hasAllowedOrigins) {
            exec("ALTER TABLE apps ADD COLUMN allowed_origins TEXT")
        }
    }

    fun generateApiKey(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return "gp_" + bytes.joinToString("") { "%02x".format(it) }
    }

    fun generateInstallSalt(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun keySha256(rawKey: String): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        return md.digest(rawKey.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    fun keyLast4(rawKey: String): String {
        return if (rawKey.length >= 4) rawKey.substring(rawKey.length - 4) else rawKey
    }
}
