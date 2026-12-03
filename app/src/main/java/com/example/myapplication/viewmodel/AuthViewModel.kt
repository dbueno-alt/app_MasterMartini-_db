package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.repo.ApiError
import com.example.myapplication.data.repo.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val loggedIn: Boolean = false,
    val pendingVerificationEmail: String? = null
)

class AuthViewModel(private val repo: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(email: String, password: String) {
        if (!Validators.isEmailValid(email)) return fail("Ingresa un correo válido")
        if (password.isBlank()) return fail("Ingresa tu contraseña")
        run {
            repo.login(email, password).fold(
                onSuccess = { _state.update { s -> s.copy(loading = false, loggedIn = true) } },
                onFailure = { e ->
                    // 403 = cuenta sin verificar: lo llevamos a ingresar el código
                    if (e is ApiError && e.code == 403) {
                        repo.resend(email)
                        _state.update { s -> s.copy(loading = false, pendingVerificationEmail = email.trim()) }
                    } else failState(e)
                }
            )
        }
    }

    fun register(name: String, email: String, password: String, confirm: String) {
        if (name.isBlank()) return fail("Ingresa tu nombre")
        if (!Validators.isEmailValid(email)) return fail("Ingresa un correo válido")
        if (!Validators.isPasswordValid(password)) return fail("La contraseña debe tener 8+ caracteres, letras y números")
        if (password != confirm) return fail("Las contraseñas no coinciden")
        run {
            repo.register(name, email, password).fold(
                onSuccess = { _state.update { s -> s.copy(loading = false, pendingVerificationEmail = email.trim()) } },
                onFailure = this::failState
            )
        }
    }

    fun verify(email: String, code: String) {
        if (!Validators.isCodeValid(code)) return fail("El código tiene 6 dígitos")
        run {
            repo.verify(email, code).fold(
                onSuccess = { _state.update { s -> s.copy(loading = false, loggedIn = true) } },
                onFailure = this::failState
            )
        }
    }

    fun resend(email: String) {
        run {
            repo.resend(email).fold(
                onSuccess = { _state.update { s -> s.copy(loading = false, info = "Te enviamos un nuevo código") } },
                onFailure = this::failState
            )
        }
    }

    fun consumeNavigation() = _state.update { it.copy(loggedIn = false, pendingVerificationEmail = null) }
    fun clearMessages() = _state.update { it.copy(error = null, info = null) }

    private fun fail(msg: String) = _state.update { it.copy(error = msg, info = null) }
    private fun failState(e: Throwable) = _state.update { it.copy(loading = false, error = e.message ?: "Error inesperado") }
    private fun run(block: suspend () -> Unit) {
        _state.update { it.copy(loading = true, error = null, info = null) }
        viewModelScope.launch { block() }
    }
}
