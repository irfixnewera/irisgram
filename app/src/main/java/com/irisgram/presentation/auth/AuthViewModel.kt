package com.irisgram.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.irisgram.domain.model.AuthState
import com.irisgram.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUi(val input: String = "", val loading: Boolean = false, val error: String? = null)

class AuthViewModel(private val repo: AuthRepository) : ViewModel() {

    private val _ui = MutableStateFlow(AuthUi())
    val ui: StateFlow<AuthUi> = _ui.asStateFlow()

    init {
        // каждый новый шаг входа — чистое поле
        viewModelScope.launch { repo.state.collect { _ui.value = AuthUi() } }
    }

    fun onInput(raw: String) {
        val v = if (repo.state.value is AuthState.WaitPhone) raw.filter { it.isDigit() || it == '+' || it == ' ' } else raw
        _ui.update { it.copy(input = v, error = null) }
    }

    fun submit() {
        val step = repo.state.value
        val v = _ui.value.input
        if (v.isBlank() || _ui.value.loading) return
        _ui.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val r: Result<Unit>? = when (step) {
                is AuthState.WaitPhone -> repo.submitPhone(v)
                is AuthState.WaitCode -> repo.submitCode(v)
                is AuthState.WaitPassword -> repo.submitPassword(v)
                else -> null
            }
            if (r == null) { _ui.update { it.copy(loading = false) }; return@launch }
            r.onFailure { e -> _ui.update { it.copy(loading = false, error = e.message ?: "Ошибка") } }
            r.onSuccess { _ui.update { it.copy(loading = false) } }
        }
    }
}
