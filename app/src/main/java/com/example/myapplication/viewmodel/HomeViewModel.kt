package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.Meal
import com.example.myapplication.data.model.WorkshopSummary
import com.example.myapplication.data.repo.InspirationRepository
import com.example.myapplication.data.repo.WorkshopRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val workshops: List<WorkshopSummary> = emptyList(),
    val error: String? = null,
    val inspiration: List<Meal> = emptyList(),
    val inspirationError: Boolean = false
)

class HomeViewModel(private val workshops: WorkshopRepository, private val inspiration: InspirationRepository) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init { load() }

    /** Los dos orígenes se cargan por separado: si la API externa falla, los talleres propios siguen funcionando. */
    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            workshops.list().fold(
                onSuccess = { list -> _state.update { it.copy(loading = false, workshops = list) } },
                onFailure = { e -> _state.update { it.copy(loading = false, error = e.message) } }
            )
        }
        viewModelScope.launch {
            inspiration.desserts().fold(
                onSuccess = { meals -> _state.update { it.copy(inspiration = meals, inspirationError = false) } },
                onFailure = { _state.update { it.copy(inspirationError = true) } }
            )
        }
    }
}
