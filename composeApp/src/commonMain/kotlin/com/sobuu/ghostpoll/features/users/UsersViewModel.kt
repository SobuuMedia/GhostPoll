package com.sobuu.ghostpoll.features.users

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sobuu.ghostpoll.CreateUserRequest
import com.sobuu.ghostpoll.PollClient
import com.sobuu.ghostpoll.UserInfo
import kotlinx.coroutines.launch

sealed class UsersError {
    data class Load(val message: String? = null) : UsersError()
    data class Create(val message: String? = null) : UsersError()
    data class Delete(val message: String? = null) : UsersError()
}

class UsersViewModel : ViewModel() {

    var users by mutableStateOf<List<UserInfo>>(emptyList())
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<UsersError?>(null)

    init {
        loadUsers()
    }

    fun loadUsers() {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                users = PollClient.fetchUsers()
            } catch (e: Exception) {
                error = UsersError.Load(e.message)
            } finally {
                isLoading = false
            }
        }
    }

    fun createUser(username: String, password: String, role: String) {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                PollClient.createUser(CreateUserRequest(username, password, role))
                loadUsers()
            } catch (e: Exception) {
                error = UsersError.Create(e.message)
                isLoading = false
            }
        }
    }

    fun deleteUser(username: String) {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                PollClient.deleteUser(username)
                loadUsers()
            } catch (e: Exception) {
                error = UsersError.Delete(e.message)
                isLoading = false
            }
        }
    }
}
