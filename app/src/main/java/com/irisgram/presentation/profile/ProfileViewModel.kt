package com.irisgram.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.irisgram.domain.model.Profile
import com.irisgram.domain.repository.FileRepository
import com.irisgram.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ProfileTarget {
    data class OfChat(val id: Long) : ProfileTarget
    data class OfUser(val id: Long) : ProfileTarget
}

sealed interface ProfileState {
    data object Loading : ProfileState
    data class Error(val message: String) : ProfileState
    data class Loaded(val profile: Profile) : ProfileState
}

class ProfileViewModel(
    target: ProfileTarget,
    repo: ProfileRepository,
    files: FileRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<ProfileState>(ProfileState.Loading)
    val state: StateFlow<ProfileState> = _state.asStateFlow()
    val paths: StateFlow<Map<Int, String>> = files.paths

    init {
        viewModelScope.launch {
            val r = when (target) {
                is ProfileTarget.OfChat -> repo.chatProfile(target.id)
                is ProfileTarget.OfUser -> repo.userProfile(target.id)
            }
            _state.value = r.fold(
                onSuccess = { ProfileState.Loaded(it) },
                onFailure = { ProfileState.Error(it.message ?: "Не удалось загрузить профиль") },
            )
        }
    }
}
