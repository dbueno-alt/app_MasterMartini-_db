package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.MedalDto
import com.example.myapplication.data.repo.AuthRepository
import com.example.myapplication.data.repo.WorkshopRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MultipartBody

data class AccountUiState(
    val medals: List<MedalDto> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val emailCodeSent: Boolean = false
)

/** Perfil, medallas y configuración de cuenta. */
class AccountViewModel(private val auth: AuthRepository, private val workshops: WorkshopRepository) : ViewModel() {
    private val _state = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = _state.asStateFlow()
    val user = auth.user
    val darkMode = auth.darkMode

    init { loadMedals() }

    fun loadMedals() {
        viewModelScope.launch { workshops.medals().onSuccess { m -> _state.update { it.copy(medals = m) } } }
    }

    fun setDarkMode(dark: Boolean?) { viewModelScope.launch { auth.setDarkMode(dark) } }
    fun logout(onDone: () -> Unit) { viewModelScope.launch { auth.logout(); onDone() } }
    fun clearMessages() = _state.update { it.copy(message = null, error = null) }

    fun updateName(name: String) {
        if (name.isBlank()) return setError("El nombre no puede estar vacío")
        launchOp("Nombre actualizado") { auth.updateName(name) }
    }

    fun uploadAvatar(part: MultipartBody.Part) = launchOp("Foto actualizada") { auth.uploadAvatar(part) }

    fun changePassword(current: String, new: String, confirm: String) {
        if (!Validators.isPasswordValid(new)) return setError("La nueva contraseña debe tener 8+ caracteres, letras y números")
        if (new != confirm) return setError("Las contraseñas no coinciden")
        launchOp("Contraseña actualizada") { auth.changePassword(current, new) }
    }

    fun requestEmailChange(newEmail: String, password: String) {
        if (!Validators.isEmailValid(newEmail)) return setError("Ingresa un correo válido")
        _state.update { it.copy(busy = true, error = null, message = null) }
        viewModelScope.launch {
            auth.requestEmailChange(newEmail, password).fold(
                onSuccess = { _state.update { s -> s.copy(busy = false, emailCodeSent = true, message = "Enviamos un código al nuevo correo") } },
                onFailure = { e -> _state.update { s -> s.copy(busy = false, error = e.message) } }
            )
        }
    }

    fun confirmEmailChange(code: String) {
        if (!Validators.isCodeValid(code)) return setError("El código tiene 6 dígitos")
        launchOp("Correo actualizado") { auth.confirmEmailChange(code) }
        _state.update { it.copy(emailCodeSent = false) }
    }

    private fun setError(msg: String) = _state.update { it.copy(error = msg, message = null) }

    private fun launchOp(success: String, op: suspend () -> Result<*>) {
        _state.update { it.copy(busy = true, error = null, message = null) }
        viewModelScope.launch {
            op().fold(
                onSuccess = { _state.update { s -> s.copy(busy = false, message = success) } },
                onFailure = { e -> _state.update { s -> s.copy(busy = false, error = e.message) } }
            )
        }
    }
}
