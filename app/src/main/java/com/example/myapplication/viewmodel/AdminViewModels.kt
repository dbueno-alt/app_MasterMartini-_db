package com.example.myapplication.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.*
import com.example.myapplication.data.repo.CatalogRepository
import com.example.myapplication.data.repo.VideoUploader
import com.example.myapplication.data.repo.WorkshopRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MultipartBody

data class AdminUiState(
    val loading: Boolean = true,
    val workshops: List<WorkshopSummary> = emptyList(),
    val products: List<ProductDto> = emptyList(),
    val pendingSubmissions: List<SubmissionDto> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

/** Lista de talleres, productos y fotos pendientes de moderación para el administrador. */
class AdminViewModel(
    private val workshops: WorkshopRepository,
    private val catalog: CatalogRepository
) : ViewModel() {
    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val wResult = workshops.list()
            val pResult = catalog.list()
            val sResult = workshops.pendingSubmissions()
            val err = wResult.exceptionOrNull()?.message
                ?: pResult.exceptionOrNull()?.message
                ?: sResult.exceptionOrNull()?.message

            _state.update {
                it.copy(
                    loading = false,
                    workshops = wResult.getOrElse { emptyList() },
                    products = pResult.getOrElse { emptyList() },
                    pendingSubmissions = sResult.getOrElse { emptyList() },
                    error = err
                )
            }
        }
    }

    fun approveSubmission(id: Long) = op("Foto aprobada y medalla asignada") { workshops.approveSubmission(id) }

    fun rejectSubmission(id: Long) = op("Foto rechazada") { workshops.rejectSubmission(id) }

    fun deleteWorkshop(id: Long) = op("Taller eliminado") { workshops.delete(id) }

    fun deleteProduct(id: Long) = op("Producto eliminado") { catalog.delete(id) }

    /** Crea (id == null) o edita un producto; si hay imagen la sube después de guardar. */
    fun saveProduct(
        id: Long?,
        name: String,
        description: String,
        category: String,
        image: MultipartBody.Part?
    ) {
        if (name.isBlank()) {
            _state.update { it.copy(error = "El nombre es obligatorio") }
            return
        }
        op(if (id == null) "Producto creado" else "Producto actualizado") {
            val req = ProductRequest(name.trim(), description.trim(), category.trim())
            val saved = if (id == null) catalog.create(req) else catalog.update(id, req)
            saved.fold(
                onSuccess = { product ->
                    if (image != null) catalog.uploadImage(product.id, image) else Result.success(product)
                },
                onFailure = { e -> Result.failure(e) }
            )
        }
    }

    fun clearMessages() = _state.update { it.copy(message = null, error = null) }

    private fun op(success: String, block: suspend () -> Result<*>) {
        _state.update { it.copy(busy = true, error = null, message = null) }
        viewModelScope.launch {
            block().fold(
                onSuccess = {
                    _state.update { s -> s.copy(busy = false, message = success) }
                    load()
                },
                onFailure = { e ->
                    _state.update { s -> s.copy(busy = false, error = e.message) }
                }
            )
        }
    }
}

data class WorkshopEditUiState(
    val id: Long? = null,
    val loading: Boolean = false,
    val busy: Boolean = false,
    val detail: WorkshopDetail? = null,
    val message: String? = null,
    val error: String? = null,
    val saved: Boolean = false
)

/** Crear/editar un taller, subir su portada y administrar sus videos. */
class AdminWorkshopEditViewModel(
    workshopId: Long?,
    private val repo: WorkshopRepository,
    private val uploader: VideoUploader
) : ViewModel() {
    private val _state = MutableStateFlow(WorkshopEditUiState(id = workshopId, loading = workshopId != null))
    val state: StateFlow<WorkshopEditUiState> = _state.asStateFlow()

    init {
        if (workshopId != null) reload()
    }

    private fun reload() {
        val id = _state.value.id ?: return
        viewModelScope.launch {
            repo.detail(id).fold(
                onSuccess = { d -> _state.update { it.copy(loading = false, detail = d) } },
                onFailure = { e -> _state.update { it.copy(loading = false, error = e.message) } }
            )
        }
    }

    fun save(
        title: String,
        description: String,
        ingredientsText: String,
        medalName: String,
        cover: MultipartBody.Part?
    ) {
        if (title.isBlank() || medalName.isBlank()) {
            _state.update { it.copy(error = "Título y nombre de medalla son obligatorios") }
            return
        }
        val req = WorkshopRequest(
            title = title.trim(),
            description = description.trim(),
            ingredients = ingredientsText.lines().map { it.trim() }.filter { it.isNotEmpty() },
            medalName = medalName.trim()
        )
        _state.update { it.copy(busy = true, error = null, message = null, saved = false) }
        viewModelScope.launch {
            val id = _state.value.id
            val result = if (id == null) repo.create(req) else repo.update(id, req)
            result.fold(
                onSuccess = { d ->
                    val coverError = cover?.let { part ->
                        repo.uploadCover(d.id, part).exceptionOrNull()?.message
                    }
                    _state.update {
                        it.copy(
                            id = d.id,
                            busy = false,
                            saved = coverError == null,
                            message = if (coverError == null) "Taller guardado" else null,
                            error = coverError
                        )
                    }
                    reload()
                },
                onFailure = { e ->
                    _state.update { it.copy(busy = false, error = e.message) }
                }
            )
        }
    }

    fun uploadVideo(title: String, uri: Uri) {
        val id = _state.value.id
        if (id == null) {
            _state.update { it.copy(error = "Guarda el taller antes de subir videos") }
            return
        }
        if (title.isBlank()) {
            _state.update { it.copy(error = "Ponle un título al video") }
            return
        }
        _state.update { it.copy(busy = true, error = null, message = null) }
        viewModelScope.launch {
            uploader.upload(id, title, uri).fold(
                onSuccess = {
                    _state.update { s -> s.copy(busy = false, message = "Video subido") }
                    reload()
                },
                onFailure = { e ->
                    _state.update { s -> s.copy(busy = false, error = e.message) }
                }
            )
        }
    }

    fun deleteVideo(videoId: Long) {
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            repo.deleteVideo(videoId).fold(
                onSuccess = {
                    _state.update { s -> s.copy(busy = false, message = "Video eliminado") }
                    reload()
                },
                onFailure = { e ->
                    _state.update { s -> s.copy(busy = false, error = e.message) }
                }
            )
        }
    }

    fun clearMessages() = _state.update { it.copy(message = null, error = null) }
}