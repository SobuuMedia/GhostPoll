package com.sobuu.ghostpoll.features.results

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.PollClient
import com.sobuu.ghostpoll.PollResults
import kotlinx.coroutines.launch

class PollResultsViewModel(private val pollId: String) : ViewModel() {

    var results by mutableStateOf<PollResults?>(null)
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    init {
        loadResults()
    }

    fun loadResults() {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                results = PollClient.getPollResults(pollId)
            } catch (e: Exception) {
                error = e.message ?: "Failed to load results"
            } finally {
                isLoading = false
            }
        }
    }
}
