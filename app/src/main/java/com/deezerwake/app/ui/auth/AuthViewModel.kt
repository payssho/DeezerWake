package com.deezerwake.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deezerwake.app.data.local.datastore.TokenDataStore
import com.deezerwake.app.data.remote.dto.UserDto
import com.deezerwake.app.data.repository.DeezerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val errorMessage: String? = null,
    val userName: String? = null,
    val userPictureUrl: String? = null,
    val searchQuery: String = "",
    val searchResults: List<UserDto> = emptyList(),
    val isSearching: Boolean = false,
    val selectedUser: UserDto? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: DeezerRepository,
    private val dataStore: TokenDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        val loggedIn = dataStore.isLoggedIn()
        _uiState.update {
            it.copy(
                isLoggedIn = loggedIn,
                userName = dataStore.getUserName(),
                userPictureUrl = dataStore.getUserPictureUrl()
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, errorMessage = null) }
        searchJob?.cancel()
        if (query.length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(400)
            _uiState.update { it.copy(isSearching = true) }
            repository.searchUsers(query)
                .onSuccess { users ->
                    _uiState.update { it.copy(searchResults = users, isSearching = false) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(
                        isSearching = false,
                        errorMessage = "Erreur de recherche : ${error.localizedMessage}"
                    ) }
                }
        }
    }

    fun selectUser(user: UserDto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getUserProfile(user.id)
                .onSuccess { profile ->
                    repository.saveUserProfile(profile.id, profile.name, profile.picture_medium)
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            userName = profile.name,
                            userPictureUrl = profile.picture_medium,
                            selectedUser = profile
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            errorMessage = "Impossible de charger ce profil : ${error.localizedMessage}"
                        )
                    }
                }
        }
    }

    fun loginWithUserId(userIdText: String) {
        val userId = userIdText.toLongOrNull()
        if (userId == null) {
            _uiState.update { it.copy(errorMessage = "ID invalide. Entre un nombre.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getUserProfile(userId)
                .onSuccess { profile ->
                    repository.saveUserProfile(profile.id, profile.name, profile.picture_medium)
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            userName = profile.name,
                            userPictureUrl = profile.picture_medium
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            errorMessage = "Profil introuvable. Vérifie l'ID."
                        )
                    }
                }
        }
    }

    fun logout() {
        repository.clearSession()
        _uiState.update { AuthUiState(isLoggedIn = false) }
    }
}
