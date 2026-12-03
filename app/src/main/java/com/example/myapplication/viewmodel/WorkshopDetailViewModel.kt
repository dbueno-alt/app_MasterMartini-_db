package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.MedalDto
import com.example.myapplication.data.model.SubmissionDto
import com.example.myapplication.data.model.WorkshopDetail
import com.example.myapplication.data.repo.WorkshopRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MultipartBody

data class WorkshopDetailUiState(
    val loading: Boolean = true,
    val detail: WorkshopDetail? = null,
    val submissions: List<SubmissionDto> = emptyList(),
    val selectedVideoId: Long? = null,
    val streamUrl: String? = null,
    val uploading: Boolean = false,
    val newMedal: MedalDto? = null,
    val error: String? = null
)

class WorkshopDetailViewModel(private val workshopId: Long, private val repo: WorkshopRepository) : ViewModel() {
    private val _state = MutableStateFlow(WorkshopDetailUiState())
    val state: StateFlow<WorkshopDetailUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            repo.detail(workshopId).fold(
                onSuccess = { d -> _state.update { it.copy(loading = false, detail = d, error = null) } },
                onFailure = { e -> _state.update { it.copy(loading = false, error = e.message) } }
            )
            repo.submissions(workshopId).onSuccess { list -> _state.update { it.copy(submissions = list) } }
        }
    }

    fun selectVideo(videoId: Long) {
        _state.update { it.copy(selectedVideoId = videoId, streamUrl = null, error = null) }
        viewModelScope.launch {
            repo.streamUrl(videoId).fold(
                onSuccess = { url -> _state.update { s -> if (s.selectedVideoId == videoId) s.copy(streamUrl = url) else s } },
                onFailure = { e -> _state.update { it.copy(error = e.message) } }
            )
        }
    }

    /** Se llama cuando el reproductor llega al final del video: registra el avance. */
    fun onVideoEnded() {
        val id = _state.value.selectedVideoId ?: return
        viewModelScope.launch {
            repo.complete(id).onSuccess { load() }.onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }

    fun submitPhoto(part: MultipartBody.Part) {
        _state.update { it.copy(uploading = true, error = null) }
        viewModelScope.launch {
            repo.submit(workshopId, part).fold(
                onSuccess = { res ->
                    _state.update { it.copy(uploading = false, newMedal = res.medalAwarded) }
                    load()
                },
                onFailure = { e -> _state.update { it.copy(uploading = false, error = e.message) } }
            )
        }
    }

    fun dismissMedal() = _state.update { it.copy(newMedal = null) }
    fun clearError() = _state.update { it.copy(error = null) }
}
