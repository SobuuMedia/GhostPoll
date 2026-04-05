package com.sobuu.ghostpoll.features.archive

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.sobuu.ghostpoll.ArchiveStore
import com.sobuu.ghostpoll.ArchivedEntry

val PAGE_SIZE_OPTIONS = listOf(5, 10, 25)

class ArchiveViewModel : ViewModel() {

    var pageSize by mutableStateOf(PAGE_SIZE_OPTIONS.first())
        private set

    var currentPage by mutableStateOf(0)
        private set

    /** Live list from the store — SnapshotStateList triggers recomposition automatically. */
    val entries: List<ArchivedEntry> get() = ArchiveStore.entries

    val pageCount get() = maxOf(1, (entries.size + pageSize - 1) / pageSize)

    val currentPageEntries: List<ArchivedEntry>
        get() = entries.drop(currentPage * pageSize).take(pageSize)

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
