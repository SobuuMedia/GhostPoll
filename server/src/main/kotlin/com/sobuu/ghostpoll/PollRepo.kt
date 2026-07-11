package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.db.PollTranslations
import com.sobuu.ghostpoll.db.Polls
import com.sobuu.ghostpoll.db.Responses
import com.sobuu.ghostpoll.db.ResponsesQuarantine
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import java.util.UUID

/**
 * Data-access layer for polls, translations, and vote responses.
 *
 * All database operations are executed inside Exposed [transaction] blocks
 * to ensure consistency. The computed [Poll.status] and [Poll.expiresAt]
 * fields are derived on read so they are always current.
 */
object PollRepo {

    /**
     * Derives the immutable expiry time and the current status from stored fields.
     *
     * Status rules:
     * - `"scheduled"` — current time is before [scheduledAt]
     * - `"active"`    — current time is between [scheduledAt] and `expiresAt`
     * - `"finished"`  — current time is past `expiresAt`
     */
    private fun buildPoll(
        id: String,
        duration: Int,
        scheduledAt: Long,
        translations: List<PollTranslation>,
        multipleChoice: Boolean,
        allowOther: Boolean,
        createdAt: Long,
        finishedAt: Long?,
        archivedAt: Long?,
        createdBy: String?,
        appId: String?,
        quarantineCount: Int = 0
    ): Poll {
        val expiresAt = scheduledAt + duration * 3_600_000L
        val now = System.currentTimeMillis()
        val status = when {
            archivedAt != null -> "archived"
            now < scheduledAt -> "scheduled"
            now < expiresAt -> "active"
            else -> "finished"
        }
        // Auto-set finishedAt the first time a poll transitions to finished
        val effectiveFinishedAt = finishedAt ?: if (status == "finished") {
            val ft = now
            transaction {
                Polls.update({ Polls.id eq id }) {
                    it[Polls.finishedAt] = ft
                }
            }
            ft
        } else null
        return Poll(
            id,
            translations,
            duration,
            scheduledAt,
            expiresAt,
            status,
            multipleChoice,
            allowOther,
            createdAt,
            effectiveFinishedAt,
            archivedAt,
            createdBy,
            appId,
            quarantineCount
        )
    }

    /**
     * Returns all polls, optionally filtered to a single language and app.
     *
     * When [language] is non-null, only translations matching that language
     * are included in the result. Polls with no matching translation still
     * appear in the list but with an empty [Poll.translations] list.
     *
     * When [activeOnly] is true, only polls with computed status "active" are
     * returned. Public SDK routes set this to true to hide scheduled/finished
     * polls. Admin routes set it to false.
     *
     * @param language   IETF language tag to filter by, or `null` for all languages.
     * @param appId      Owning app id to scope to, or `null` for all apps (admin view).
     * @param activeOnly When true, filter to active polls only.
     */
    fun getAll(
        language: String? = null,
        appId: String? = null,
        activeOnly: Boolean = false
    ): List<Poll> = transaction {
        val now = System.currentTimeMillis()
        val allRows = (
                if (appId != null) Polls.selectAll().where { Polls.appId eq appId }
                else Polls.selectAll()
                ).toList()
        val pollRows = if (activeOnly) {
            allRows.filter { row ->
                val expires = row[Polls.scheduledAt] + row[Polls.duration] * 3_600_000L
                row[Polls.scheduledAt] <= now && expires > now
            }
        } else allRows
        pollRows.mapNotNull { pollRow ->
            val id = pollRow[Polls.id]
            val translationRows = PollTranslations
                .selectAll()
                .where { PollTranslations.pollId eq id }
                .toList()
                .let { rows ->
                    if (language != null) rows.filter { it[PollTranslations.language] == language }
                    else rows
                }
            // When filtering by language, exclude polls with no matching translation
            if (language != null && translationRows.isEmpty()) return@mapNotNull null
            val translations = translationRows.map {
                PollTranslation(
                    language = it[PollTranslations.language],
                    question = it[PollTranslations.question],
                    options = Json.decodeFromString(it[PollTranslations.options]),
                    otherLabel = it[PollTranslations.otherLabel]
                )
            }
            buildPoll(
                id = id,
                duration = pollRow[Polls.duration],
                scheduledAt = pollRow[Polls.scheduledAt],
                translations = translations,
                multipleChoice = pollRow[Polls.multipleChoice],
                allowOther = pollRow[Polls.allowOther],
                createdAt = pollRow[Polls.createdAt],
                finishedAt = pollRow[Polls.finishedAt],
                archivedAt = pollRow[Polls.archivedAt],
                createdBy = pollRow[Polls.createdBy],
                appId = pollRow[Polls.appId],
                quarantineCount = ResponsesQuarantine.selectAll()
                    .where { ResponsesQuarantine.pollId eq id }.count().toInt()
            )
        }
    }

    /**
     * Persists a new poll and all its language translations.
     *
     * The [request] must have already been validated via
     * [validateCreatePollRequest] before calling this function.
     *
     * @return The fully constructed [Poll] including the generated ID.
     */
    fun create(request: CreatePollRequest, createdBy: String? = null): Poll = transaction {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        Polls.insert {
            it[Polls.id] = id
            it[Polls.duration] = request.duration
            it[Polls.scheduledAt] = request.scheduledAt
            it[Polls.multipleChoice] = request.multipleChoice
            it[Polls.allowOther] = request.allowOther
            it[Polls.createdAt] = now
            it[Polls.createdBy] = createdBy
            it[Polls.appId] = request.appId.takeIf { id -> id.isNotBlank() }
        }
        request.translations.forEach { translation ->
            PollTranslations.insert {
                it[pollId] = id
                it[language] = translation.language
                it[question] = translation.question
                it[options] = Json.encodeToString(translation.options)
                it[otherLabel] = translation.otherLabel?.takeIf { label -> label.isNotBlank() }
            }
        }
        buildPoll(
            id,
            request.duration,
            request.scheduledAt,
            request.translations,
            request.multipleChoice,
            request.allowOther,
            now,
            null,
            null,
            createdBy,
            request.appId.takeIf { id -> id.isNotBlank() }
        )
    }

    /**
     * Records a single vote for a poll.
     *
     * Duplicate votes from the same respondent are not deduplicated at the
     * data layer; rate limiting at the API layer is the primary guard.
     */
    fun saveResponse(response: PollResponse) = transaction {
        val now = System.currentTimeMillis()
        Responses.insert {
            it[pollId] = response.pollId
            it[answer] = response.answer
            it[isFreeText] = response.isFreeText
            it[language] = response.language
            it[timestamp] = now
            it[firstSeenAt] = now
        }
    }

    /**
     * Returns the aggregated vote counts for a poll, including per-language breakdown.
     *
     * - [PollResults.results] — total count per option text (all languages combined)
     * - [PollResults.byLanguage] — total responses per language code
     * - [PollResults.resultsByLanguage] — for each option text: count per language code
     *
     * @param pollId The UUID of the poll to aggregate.
     */
    fun getResults(pollId: String): PollResults = transaction {
        val rows = Responses.selectAll()
            .where { Responses.pollId eq pollId }
            .toList()

        // Free-text ("Other") write-ins are collected separately so each unique typed
        // answer does not fragment the fixed-option aggregation.
        val (writeInRows, fixedRows) = rows.partition { it[Responses.isFreeText] }
        val writeIns = writeInRows.map { it[Responses.answer] }

        val results = fixedRows.groupBy { it[Responses.answer] }
            .mapValues { it.value.size }

        // Per-language totals still count every response, write-ins included.
        val byLanguage = rows.groupBy { it[Responses.language] }
            .mapValues { it.value.size }

        val resultsByLanguage = fixedRows.groupBy { it[Responses.answer] }
            .mapValues { (_, answerRows) ->
                answerRows.groupBy { it[Responses.language] }
                    .mapValues { it.value.size }
            }

        PollResults(pollId, results, byLanguage, resultsByLanguage, writeIns)
    }

    /**
     * Deletes a poll and all its associated translations and responses (via FK CASCADE).
     *
     * @param pollId UUID of the poll to delete.
     * @return `true` if a poll was deleted, `false` if no poll with that ID exists.
     */
    fun deletePoll(pollId: String): Boolean = transaction {
        val exists = Polls.selectAll().where { Polls.id eq pollId }.count() > 0L
        if (exists) {
            Polls.deleteWhere { Polls.id eq pollId }
        }
        exists
    }

    /**
     * Archives a finished poll by setting [archivedAt].
     *
     * @param pollId UUID of the poll to archive.
     * @return `true` if the poll was archived, `false` if not found or already archived.
     */
    fun archivePoll(pollId: String): Boolean = transaction {
        val row =
            Polls.selectAll().where { Polls.id eq pollId }.firstOrNull() ?: return@transaction false
        if (row[Polls.archivedAt] != null) return@transaction false
        Polls.update({ Polls.id eq pollId }) {
            it[archivedAt] = System.currentTimeMillis()
        }
        true
    }

    /**
     * Returns all archived polls.
     */
    fun getArchived(): List<Poll> = transaction {
        Polls.selectAll()
            .where { Polls.archivedAt.isNotNull() }
            .toList()
            .map { pollRow ->
                val id = pollRow[Polls.id]
                val translations = PollTranslations
                    .selectAll()
                    .where { PollTranslations.pollId eq id }
                    .toList()
                    .map {
                        PollTranslation(
                            language = it[PollTranslations.language],
                            question = it[PollTranslations.question],
                            options = Json.decodeFromString(it[PollTranslations.options]),
                            otherLabel = it[PollTranslations.otherLabel]
                        )
                    }
                buildPoll(
                    id = id,
                    duration = pollRow[Polls.duration],
                    scheduledAt = pollRow[Polls.scheduledAt],
                    translations = translations,
                    multipleChoice = pollRow[Polls.multipleChoice],
                    allowOther = pollRow[Polls.allowOther],
                    createdAt = pollRow[Polls.createdAt],
                    finishedAt = pollRow[Polls.finishedAt],
                    archivedAt = pollRow[Polls.archivedAt],
                    createdBy = pollRow[Polls.createdBy],
                    appId = pollRow[Polls.appId]
                )
            }
    }
}
