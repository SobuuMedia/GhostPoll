package com.sobuu.ghostpoll.db

import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.Table

object Polls : Table() {
    val id = varchar("id", 36)
    val duration = integer("duration").default(24)
    val scheduledAt = long("scheduled_at")
    val multipleChoice = bool("multiple_choice").default(true)
    val allowOther = bool("allow_other").default(false)
    val maxResponses = integer("max_responses").nullable()
    val createdAt = long("created_at").default(0)
    val finishedAt = long("finished_at").nullable()
    val archivedAt = long("archived_at").nullable()
    val createdBy = varchar("created_by", 64).nullable()
    val appId = varchar("app_id", 36)
        .references(Apps.id, onDelete = ReferenceOption.CASCADE)
        .nullable()
    override val primaryKey = PrimaryKey(id)
}

object PollTranslations : Table("poll_translations") {
    val id = integer("id").autoIncrement()
    val pollId = varchar("poll_id", 36).references(Polls.id)
    val language = varchar("language", 10)
    val question = text("question")
    val options = text("options_json")
    val otherLabel = text("other_label").nullable()
    override val primaryKey = PrimaryKey(id)
}

object Responses : Table() {
    val id = integer("id").autoIncrement()
    val pollId = varchar("poll_id", 36).references(Polls.id)
    val answer = text("answer")
    val isFreeText = bool("is_free_text").default(false)
    val language = varchar("language", 10).default("en")
    val timestamp = long("timestamp")
    val occurrenceCount = integer("occurrence_count").default(1)
    val installHash = varchar("install_hash", 64).nullable()
    val firstSeenAt = long("first_seen_at")
    override val primaryKey = PrimaryKey(id)
}

object ResponsesQuarantine : Table("responses_quarantine") {
    val id = integer("id").autoIncrement()
    val pollId = varchar("poll_id", 36).references(Polls.id)
    val answer = text("answer")
    val isFreeText = bool("is_free_text").default(false)
    val language = varchar("language", 10).default("en")
    val timestamp = long("timestamp")
    val occurrenceCount = integer("occurrence_count").default(1)
    val installHash = varchar("install_hash", 64).nullable()
    val firstSeenAt = long("first_seen_at")
    val reason = varchar("reason", 32)
    val quarantinedAt = long("quarantined_at")
    override val primaryKey = PrimaryKey(id)
}

object Apps : Table("apps") {
    val id = varchar("id", 36)
    val name = varchar("name", 64).uniqueIndex()
    val createdAt = long("created_at")
    val createdBy = varchar("created_by", 64).nullable()
    val installSalt = varchar("install_salt", 64)
    val dailyQuota = integer("daily_quota").default(10000)
    val allowedOrigins = text("allowed_origins").nullable()
    override val primaryKey = PrimaryKey(id)
}

object AppApiKeys : Table("app_api_keys") {
    val keySha256 = varchar("key_sha256", 64)
    val appId = varchar("app_id", 36)
        .references(Apps.id, onDelete = ReferenceOption.CASCADE)
        .uniqueIndex()
    val keyLast4 = varchar("key_last4", 4)
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(keySha256)
}

object AppApiKeysPrevious : Table("app_api_keys_previous") {
    val keySha256 = varchar("key_sha256", 64)
    val appId = varchar("app_id", 36)
        .references(Apps.id, onDelete = ReferenceOption.CASCADE)
    val keyLast4 = varchar("key_last4", 4)
    val createdAt = long("created_at")
    val revokesAt = long("revokes_at")
    override val primaryKey = PrimaryKey(keySha256)
}

object AppAssignments : Table("app_assignments") {
    val appId = varchar("app_id", 36)
        .references(Apps.id, onDelete = ReferenceOption.CASCADE)
    val username = varchar("username", 64)
        .references(AppUsers.username, onDelete = ReferenceOption.CASCADE)
    override val primaryKey = PrimaryKey(appId, username)
}

object AppUsers : Table("users") {
    val username = varchar("username", 64)
    val passwordHash = varchar("password_hash", 256)
    val role = varchar("role", 16)
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(username)
}

object InstallMeta : Table("install_meta") {
    val appId = varchar("app_id", 36)
    val anonymousIdHash = varchar("anonymous_id_hash", 64)
    val firstSeenAt = long("first_seen_at")
    val lastSeenAt = long("last_seen_at")
    val eventCount = integer("event_count").default(0)
    val revoked = bool("revoked").default(false)
    override val primaryKey = PrimaryKey(appId, anonymousIdHash)
}

object AuditLog : Table("audit_log") {
    val id = long("id").autoIncrement()
    val appId = varchar("app_id", 36)
    val keyLast4 = varchar("key_last4", 4)
    val anonymousIdHash = varchar("anonymous_id_hash", 64).nullable()
    val action = varchar("action", 32)
    val disposition = varchar("disposition", 32)
    val ts = long("ts")
    override val primaryKey = PrimaryKey(id)
}
