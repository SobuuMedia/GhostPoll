package com.sobuu.ghostpoll.features.archive

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.ArchiveStore
import com.sobuu.ghostpoll.ArchivedEntry
import com.sobuu.ghostpoll.PollClient
import com.sobuu.ghostpoll.PollResults
import kotlinx.coroutines.launch

val PAGE_SIZE_OPTIONS = listOf(5, 10, 25)

class ArchiveViewModel : ViewModel() {

    var pageSize by mutableStateOf(PAGE_SIZE_OPTIONS.first())
        private set

    var currentPage by mutableStateOf(0)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    /** Live list from the store — SnapshotStateList triggers recomposition automatically. */
    val entries: List<ArchivedEntry>
        get() {
            val serverEntries = serverArchivedPolls.map { poll ->
                ArchivedEntry(poll, PollResults(poll.id, emptyMap()))
            }
            val localEntries = ArchiveStore.entries.filter { local ->
                serverEntries.none { it.poll.id == local.poll.id }
            }
            return serverEntries + localEntries
        }

    private var serverArchivedPolls by mutableStateOf<List<com.sobuu.ghostpoll.Poll>>(emptyList())

    val pageCount get() = maxOf(1, (entries.size + pageSize - 1) / pageSize)

    val currentPageEntries: List<ArchivedEntry>
        get() = entries.drop(currentPage * pageSize).take(pageSize)

    init {
        loadArchivedPolls()
    }

    fun loadArchivedPolls() {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                serverArchivedPolls = PollClient.fetchArchivedPolls()
            } catch (e: Exception) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }

    fun changePageSize(size: Int) {
        pageSize = size
        currentPage = 0
    }

    fun previousPage() {
        if (currentPage > 0) currentPage--
    }

    fun nextPage() {
        if (currentPage < pageCount - 1) currentPage++
    }
}
