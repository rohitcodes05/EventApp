package com.example.eventapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventapp.data.model.User
import com.example.eventapp.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    val users: StateFlow<List<User>> = MutableStateFlow<List<User>>(emptyList()).also { flow ->
        viewModelScope.launch { userRepository.usersFlow.collect { flow.value = it } }
    }.asStateFlow()

    private val _searchResults = MutableStateFlow<List<User>>(emptyList())
    val searchResults: StateFlow<List<User>> = _searchResults.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun searchUsers(query: String) = viewModelScope.launch {
        _searchResults.value = if (query.isBlank()) emptyList() else userRepository.searchUsers(query)
    }

    fun updateRole(uid: String, role: String) = viewModelScope.launch {
        val success = userRepository.updateUserRole(uid, role)
        _message.value = if (success) "Role updated to $role" else "Failed to update role"
    }

    fun deleteUser(uid: String) = viewModelScope.launch {
        val success = userRepository.deleteUser(uid)
        _message.value = if (success) "User removed" else "Failed to remove user"
    }

    fun clearMessage() { _message.value = null }
}
