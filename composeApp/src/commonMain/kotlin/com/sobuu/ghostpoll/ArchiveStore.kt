package com.sobuu.ghostpoll

import androidx.compose.runtime.mutableStateListOf
import com.sobuu.ghostpoll.ArchiveStore.entries

/** A poll together with its full vote results, kept in the archive. */
data class ArchivedEntry(val poll: Poll, val results: PollResults)

/**
 * In-memory store for archived finished polls.
 *
 * Backed by [mutableStateListOf] so any composable that reads [entries] will
 * automatically recompose when the list changes.
 */
object ArchiveStore {
    val entries = mutableStateListOf<ArchivedEntry>()

    fun archive(poll: Poll, results: PollResults) {
        if (entries.none { it.poll.id == poll.id }) {
            entries.add(ArchivedEntry(poll, results))
        }
    }

    fun isArchived(pollId: String) = entries.any { it.poll.id == pollId }
}
