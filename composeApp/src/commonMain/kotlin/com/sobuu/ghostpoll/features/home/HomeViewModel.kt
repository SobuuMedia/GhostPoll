package com.sobuu.ghostpoll.features.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.ApiException
import com.sobuu.ghostpoll.AppWithMaskedKey
import com.sobuu.ghostpoll.ArchiveStore
import com.sobuu.ghostpoll.FakeData
import com.sobuu.ghostpoll.Poll
import com.sobuu.ghostpoll.PollClient
import com.sobuu.ghostpoll.PollResults
import com.sobuu.ghostpoll.SessionManager
import com.sobuu.ghostpoll.SimulationConfig
import com.sobuu.ghostpoll.TokenStorage
import com.sobuu.ghostpoll.TokenStorageGateway
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.time.Clock

sealed class TimeLabel {
    object Finished : TimeLabel()
    object StartingNow : TimeLabel()
    data class StartsIn(val amount: String) : TimeLabel()
    data class Left(val amount: String) : TimeLabel()
}

class HomeViewModel(
    private val fetchPolls: suspend () -> List<Poll> = { PollClient.fetchAdminPolls() },
    private val tokenStorage: TokenStorage = TokenStorageGateway,
    private val listApps: suspend () -> List<AppWithMaskedKey> = { PollClient.listApps() },
) : ViewModel() {

    var polls by mutableStateOf<List<Poll>>(emptyList())
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    /** Apps available to filter by; loaded from the backend on init. */
    var apps by mutableStateOf<List<AppWithMaskedKey>>(emptyList())
        private set

    /** Currently selected app filter; null means "All apps" (show every poll). */
    var selectedAppId by mutableStateOf<String?>(null)
        private set

    // pollId → full PollResults (includes byLanguage and resultsByLanguage breakdowns)
    val results = mutableStateMapOf<String, PollResults>()

    /** Polls matching the active app filter; "All apps" (null) keeps legacy unassigned polls. */
    private val visiblePolls get() = polls.filter { selectedAppId == null || it.appId == selectedAppId }

    val scheduledPolls get() = visiblePolls.filter { it.status == "scheduled" }
    val activePolls get() = visiblePolls.filter { it.status == "active" }
    val finishedPolls
        get() = visiblePolls.filter {
            it.status == "finished" && !ArchiveStore.isArchived(
                it.id
            )
        }

    /** Sets the app filter; null selects "All apps". */
    fun onAppFilterChanged(appId: String?) {
        selectedAppId = appId
    }

    fun archivePoll(poll: Poll) {
        viewModelScope.launch {
            try {
                PollClient.archivePoll(poll.id)
            } catch (_: Exception) {
                // If server call fails, still archive locally for UX responsiveness
            }
        }
        ArchiveStore.archive(poll, results[poll.id] ?: PollResults(poll.id, emptyMap()))
    }

    init {
        loadPolls()
        loadApps()
        // Re-load whenever simulation mode is toggled while this VM is alive.
        viewModelScope.launch {
            snapshotFlow { SimulationConfig.isEnabled }
                .drop(1) // skip the initial emission — loadPolls() already ran above
                .collect { loadPolls() }
        }
    }

    /** Loads the apps available for filtering. Failures leave the list empty. */
    private fun loadApps() {
        viewModelScope.launch {
            try {
                apps = listApps()
            } catch (_: Exception) {
                // Leave apps empty; the filter simply shows "All apps".
            }
        }
    }

    fun loadPolls() {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                if (SimulationConfig.isEnabled) {
                    polls = FakeData.polls
                    results.clear()
                    results.putAll(FakeData.results)  // Map<String, PollResults>
                } else {
                    polls = fetchPolls()
                    results.clear()
                    polls.filter { it.status != "scheduled" }.forEach { poll ->
                        launch {
                            try {
                                results[poll.id] = PollClient.getPollResults(poll.id)
                            } catch (_: Exception) {
                            }
                        }
                    }
                }
            } catch (e: ApiException) {
                if (e.statusCode == 401) {
                    // Session expired — clear the token and signal App to log out.
                    tokenStorage.clear()
                    PollClient.clearToken()
                    SessionManager.signalExpiry()
                } else {
                    error = e.message ?: "error"
                }
            } catch (e: Exception) {
                error = e.message ?: "error"
            } finally {
                isLoading = false
            }
        }
    }

    fun getTimeLabel(poll: Poll): TimeLabel {
        if (poll.status == "finished") return TimeLabel.Finished
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val targetMs = if (poll.status == "scheduled") poll.scheduledAt else poll.expiresAt
        val diffMs = targetMs - nowMs
        if (diffMs <= 0) return if (poll.status == "scheduled") TimeLabel.StartingNow else TimeLabel.Finished
        val diffMin = diffMs / 60_000
        val diffHours = diffMin / 60
        val diffDays = diffHours / 24
        return when {
            poll.status == "scheduled" -> when {
                diffDays >= 1 -> TimeLabel.StartsIn("${diffDays}d")
                diffHours >= 1 -> TimeLabel.StartsIn("${diffHours}h")
                else -> TimeLabel.StartsIn("${diffMin}m")
            }

            else -> when {
                diffDays >= 1 -> TimeLabel.Left("${diffDays}d")
                diffHours >= 1 -> TimeLabel.Left("${diffHours}h")
                else -> TimeLabel.Left("${diffMin}m")
            }
        }
    }
}
