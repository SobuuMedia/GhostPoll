package com.sobuu.ghostpoll.features.apps

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.AppWithKey
import com.sobuu.ghostpoll.AppWithMaskedKey
import com.sobuu.ghostpoll.PollClient
import com.sobuu.ghostpoll.UserInfo
import com.sobuu.ghostpoll.copyToClipboard
import kotlinx.coroutines.launch

sealed class AppsError {
    data object Load : AppsError()
    data object Create : AppsError()
    data object Rotate : AppsError()
    data object Delete : AppsError()
    data object DuplicateName : AppsError()
    data object InvalidName : AppsError()
    data object RevealKey : AppsError()
    data object Assign : AppsError()
    data object LoadUsers : AppsError()
}

class AppsViewModel : ViewModel() {
    var apps by mutableStateOf<List<AppWithMaskedKey>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var error by mutableStateOf<AppsError?>(null)
        private set

    var createdAppKey by mutableStateOf<AppWithKey?>(null)
        private set

    var copyingAppId by mutableStateOf<String?>(null)
        private set

    var copiedAppId by mutableStateOf<String?>(null)
        private set

    var availableUsers by mutableStateOf<List<UserInfo>>(emptyList())
        private set

    var usersLoading by mutableStateOf(false)
        private set

    var assigningAppId by mutableStateOf<String?>(null)
        private set

    fun loadApps() {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                apps = PollClient.listApps()
            } catch (e: Exception) {
                error = AppsError.Load
            } finally {
                isLoading = false
            }
        }
    }

    fun createApp(name: String, assignedTo: List<String> = emptyList()) {
        val trimmedName = name.trim()
        when {
            trimmedName.length < 3 || trimmedName.length > 64 -> {
                error = AppsError.InvalidName
                return
            }
        }

        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                val newApp = PollClient.createApp(trimmedName, assignedTo)
                createdAppKey = newApp
                loadApps()
            } catch (e: Exception) {
                error =
                    if (e.message?.contains("409") == true || e.message?.contains("already exists") == true) {
                        AppsError.DuplicateName
                    } else {
                        AppsError.Create
                    }
            } finally {
                isLoading = false
            }
        }
    }

    fun rotateKey(appId: String) {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                val newKey = PollClient.rotateAppKey(appId)
                createdAppKey = apps.find { it.id == appId }?.let {
                    AppWithKey(
                        it.id,
                        it.name,
                        it.createdAt,
                        it.createdBy,
                        newKey.key,
                        it.assignedTo
                    )
                }
                loadApps()
            } catch (e: Exception) {
                error = AppsError.Rotate
            } finally {
                isLoading = false
            }
        }
    }

    fun deleteApp(appId: String) {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                PollClient.deleteApp(appId)
                loadApps()
            } catch (e: Exception) {
                error = AppsError.Delete
            } finally {
                isLoading = false
            }
        }
    }

    fun clearCreatedKey() {
        createdAppKey = null
    }

    fun loadUsers() {
        viewModelScope.launch {
            usersLoading = true
            try {
                availableUsers = PollClient.fetchUsers()
            } catch (_: Exception) {
                error = AppsError.LoadUsers
            } finally {
                usersLoading = false
            }
        }
    }

    fun assignUser(appId: String, username: String) {
        viewModelScope.launch {
            assigningAppId = appId
            try {
                PollClient.assignApp(appId, username)
                loadApps()
            } catch (_: Exception) {
                error = AppsError.Assign
            } finally {
                assigningAppId = null
            }
        }
    }

    fun unassignUser(appId: String, username: String) {
        viewModelScope.launch {
            assigningAppId = appId
            try {
                PollClient.unassignApp(appId, username)
                loadApps()
            } catch (_: Exception) {
                error = AppsError.Assign
            } finally {
                assigningAppId = null
            }
        }
    }

    fun copyFullKey(appId: String) {
        viewModelScope.launch {
            copyingAppId = appId
            try {
                val key = PollClient.revealAppKey(appId)
                copyToClipboard(key.key)
                copiedAppId = appId
            } catch (_: Exception) {
                error = AppsError.RevealKey
            } finally {
                copyingAppId = null
            }
        }
    }

    fun clearCopiedMarker(appId: String) {
        if (copiedAppId == appId) copiedAppId = null
    }

    fun clearError() {
        error = null
    }
}