package com.sobuu.ghostpoll.db

import com.sobuu.ghostpoll.db.Responses.answer
import com.sobuu.ghostpoll.db.Responses.isFreeText
import org.jetbrains.exposed.sql.ReferenceOption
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

    /** Whether respondents may add a free-text ("Other") write-in answer. */
    val allowOther = bool("allow_other").default(false)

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

    /** Optional custom label for the "Other" write-in option in this language. */
    val otherLabel = text("other_label").nullable()
    override val primaryKey = PrimaryKey(id)
}

/** Individual vote submissions. */
object Responses : Table() {
    val id = integer("id").autoIncrement()

    /** FK → [Polls.id]. */
    val pollId = varchar("poll_id", 36).references(Polls.id)

    /** The exact text of the chosen option, or the voter's free-text when [isFreeText]. */
    val answer = text("answer")

    /** Whether [answer] is a free-text ("Other") write-in rather than a fixed option. */
    val isFreeText = bool("is_free_text").default(false)

    /** IETF language tag of the respondent's device. */
    val language = varchar("language", 10).default("en")

    /** Unix epoch milliseconds of submission. */
    val timestamp = long("timestamp")
    override val primaryKey = PrimaryKey(id)
}

/**
 * A registered SDK client app. Each app gets exactly one active API key (issued at
 * create time, replaced on rotate, removed on delete-cascade).
 */
object Apps : Table("apps") {
    /** UUID primary key. */
    val id = varchar("id", 36)

    /** Human-readable, unique name shown in the dashboard. */
    val name = varchar("name", 64).uniqueIndex()

    /** Unix epoch milliseconds when this app was created. */
    val createdAt = long("created_at")

    /** Username of the admin who created the app. */
    val createdBy = varchar("created_by", 64).nullable()

    override val primaryKey = PrimaryKey(id)
}

/**
 * API key issued for an [Apps] row. One active key per app — rotation is implemented
 * as delete-then-insert; deleting the parent app cascades and removes the key.
 */
object AppApiKeys : Table("app_api_keys") {
    /** The key value — format: "gp_" + 64 hex chars. */
    val keyValue = varchar("key_value", 67)

    /** FK → [Apps.id]. CASCADE so deleting an app drops its key. */
    val appId = varchar("app_id", 36)
        .references(Apps.id, onDelete = ReferenceOption.CASCADE)
        .uniqueIndex()

    /** Unix epoch milliseconds when this key was generated. */
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(keyValue)
}

/**
 * Maps which users can see a given app in the admin dashboard.
 * An admin-role user always sees every app; non-admin users only see
 * apps listed in this table for their username.
 */
object AppAssignments : Table("app_assignments") {
    /** FK → [Apps.id]. CASCADE so deleting an app removes all assignments. */
    val appId = varchar("app_id", 36)
        .references(Apps.id, onDelete = ReferenceOption.CASCADE)

    /** FK → [AppUsers.username]. CASCADE so deleting a user removes their assignments. */
    val username = varchar("username", 64)
        .references(AppUsers.username, onDelete = ReferenceOption.CASCADE)

    override val primaryKey = PrimaryKey(appId, username)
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
