package com.sobuu.ghostpoll.db

import org.jetbrains.exposed.sql.Table

/** Core poll record: identity, duration, schedule, audit trail. */
object Polls : Table() {
    /** UUID primary key. */
    val id = varchar("id", 36)

    /** Active duration in hours (1–168). */
    val duration = integer("duration").default(24)

    /** Unix epoch milliseconds when the poll transitions from scheduled → active. */
    val scheduledAt = long("scheduled_at")

    /** Whether respondents can select multiple answers. */
    val multipleChoice = bool("multiple_choice").default(true)

    /** Unix epoch milliseconds when the poll was created. */
    val createdAt = long("created_at").default(0)

    /** Unix epoch milliseconds when the poll finished (status → "finished"). */
    val finishedAt = long("finished_at").nullable()

    /** Unix epoch milliseconds when the poll was archived. */
    val archivedAt = long("archived_at").nullable()

    /** Username of the user who created this poll. */
    val createdBy = varchar("created_by", 64).nullable()

    override val primaryKey = PrimaryKey(id)
}

/** Per-language content for a poll (one row per language per poll). */
object PollTranslations : Table("poll_translations") {
    val id = integer("id").autoIncrement()

    /** FK → [Polls.id]. */
    val pollId = varchar("poll_id", 36).references(Polls.id)

    /** IETF language tag, e.g. "en", "es". */
    val language = varchar("language", 10)

    /** The question text. */
    val question = text("question")

    /** JSON-encoded list of option strings. */
    val options = text("options_json")
    override val primaryKey = PrimaryKey(id)
}

/** Individual vote submissions. */
object Responses : Table() {
    val id = integer("id").autoIncrement()

    /** FK → [Polls.id]. */
    val pollId = varchar("poll_id", 36).references(Polls.id)

    /** The exact text of the chosen option. */
    val answer = text("answer")

    /** IETF language tag of the respondent's device. */
    val language = varchar("language", 10).default("en")

    /** Unix epoch milliseconds of submission. */
    val timestamp = long("timestamp")
    override val primaryKey = PrimaryKey(id)
}

/**
 *  Stores the single project API key used by SDK clients to authenticate requests.
 *  Seeded automatically on first startup. Rotatable via the admin endpoint.
 */
object ApiKeys : Table("api_keys") {
    /** The key value — format: "gp_" + 64 hex chars. */
    val keyValue = varchar("key_value", 67)

    /** Unix epoch milliseconds when this key was generated. */
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(keyValue)
}

/**
 * User accounts for the admin dashboard.
 *
 * On first startup the admin user is seeded from the ADMIN_USERNAME /
 * ADMIN_PASSWORD environment variables. Subsequent users are created
 * through the admin UI by users with the "admin" role.
 */
object AppUsers : Table("users") {
    /** Unique username for login. */
    val username = varchar("username", 64)

    /** bcrypt hash of the user's password. */
    val passwordHash = varchar("password_hash", 256)

    /** Role: "admin", "editor", or "viewer". */
    val role = varchar("role", 16)

    /** Unix epoch milliseconds when this user was created. */
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(username)
}
