package com.example.myapplication.data.repo

import android.content.Context
import android.net.Uri
import com.example.myapplication.data.local.SessionStore
import com.example.myapplication.data.model.*
import com.example.myapplication.data.remote.*
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.Request
import retrofit2.HttpException
import java.io.IOException

/** Error "de negocio" con el mensaje que mostramos al usuario y el código HTTP. */
class ApiError(message: String, val code: Int = 0) : Exception(message)

internal suspend fun <T> safeCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: HttpException) {
    Result.failure(ApiError(parseError(e), e.code()))
} catch (e: IOException) {
    Result.failure(ApiError("No hay conexión con el servidor"))
}

private fun parseError(e: HttpException): String = try {
    val body = e.response()?.errorBody()?.string().orEmpty()
    JsonParser.parseString(body).asJsonObject.get("error")?.asString ?: "Error ${e.code()}"
} catch (_: Exception) {
    when (e.code()) { 401 -> "Sesión no válida"; 403 -> "No tienes permiso"; else -> "Error ${e.code()}" }
}

class AuthRepository(private val api: AuthApi, private val session: SessionStore) {
    val user: Flow<UserDto?> = session.userFlow

    suspend fun register(name: String, email: String, password: String) =
        safeCall { api.register(RegisterRequest(email.trim(), password, name.trim())) }

    suspend fun verify(email: String, code: String) = safeCall { api.verify(VerifyRequest(email.trim(), code.trim())).also { session.save(it) } }
    suspend fun resend(email: String) = safeCall { api.resend(ResendRequest(email.trim())) }
    suspend fun login(email: String, password: String) = safeCall { api.login(LoginRequest(email.trim(), password)).also { session.save(it) } }
    suspend fun logout() = session.clear()

    suspend fun updateName(name: String) = safeCall { api.updateProfile(UpdateProfileRequest(name.trim())).also { session.save(it) } }
    suspend fun uploadAvatar(part: MultipartBody.Part) = safeCall { api.uploadAvatar(part).also { session.save(it) } }
    suspend fun changePassword(current: String, new: String) = safeCall { api.changePassword(ChangePasswordRequest(current, new)) }
    suspend fun requestEmailChange(newEmail: String, password: String) = safeCall { api.requestEmailChange(EmailChangeRequest(newEmail.trim(), password)) }
    suspend fun confirmEmailChange(code: String) = safeCall { api.confirmEmailChange(CodeRequest(code.trim())).also { session.save(it) } }

    val darkMode: Flow<Boolean?> = session.darkMode
    suspend fun setDarkMode(dark: Boolean?) = session.setDarkMode(dark)
}

class WorkshopRepository(private val api: WorkshopApi) {
    suspend fun list() = safeCall { api.list() }
    suspend fun detail(id: Long) = safeCall { api.detail(id) }
    suspend fun streamUrl(videoId: Long) = safeCall { api.streamUrl(videoId).url }
    suspend fun complete(videoId: Long) = safeCall { api.complete(videoId) }
    suspend fun submit(workshopId: Long, photo: MultipartBody.Part) = safeCall { api.submit(workshopId, photo) }
    suspend fun submissions(workshopId: Long) = safeCall { api.submissions(workshopId) }
    suspend fun medals() = safeCall { api.medals() }

    suspend fun pendingSubmissions() = safeCall { api.pendingSubmissions() }
    suspend fun approveSubmission(id: Long) = safeCall { api.approveSubmission(id) }
    suspend fun rejectSubmission(id: Long) = safeCall { api.rejectSubmission(id) }

    suspend fun create(r: WorkshopRequest) = safeCall { api.create(r) }
    suspend fun update(id: Long, r: WorkshopRequest) = safeCall { api.update(id, r) }
    suspend fun delete(id: Long) = safeCall { api.delete(id) }
    suspend fun uploadCover(id: Long, photo: MultipartBody.Part) = safeCall { api.uploadCover(id, photo) }
    suspend fun deleteVideo(id: Long) = safeCall { api.deleteVideo(id) }
}

/** Sube un video al bucket S3 con una URL prefirmada y lo registra en el taller. */
class VideoUploader(private val context: Context, private val api: WorkshopApi, private val network: Network) {
    suspend fun upload(workshopId: Long, title: String, uri: Uri): Result<VideoDto> = safeCall {
        val mime = UriFiles.mime(context, uri, "video/mp4")
        val presigned = api.videoUploadUrl(UploadUrlRequest(UriFiles.displayName(context, uri), mime))
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(presigned.uploadUrl).put(UriRequestBody(context, uri, mime)).build()
            network.plainClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw IOException("S3 respondió ${res.code}")
            }
        }
        api.addVideo(workshopId, VideoRequest(title.trim(), presigned.key))
    }
}

class CatalogRepository(private val api: CatalogApi) {
    suspend fun list(q: String? = null) = safeCall { api.list(q?.takeIf { it.isNotBlank() }) }
    suspend fun create(r: ProductRequest) = safeCall { api.create(r) }
    suspend fun update(id: Long, r: ProductRequest) = safeCall { api.update(id, r) }
    suspend fun delete(id: Long) = safeCall { api.delete(id) }
    suspend fun uploadImage(id: Long, part: MultipartBody.Part) = safeCall { api.uploadImage(id, part) }
}

/** API externa: postres de TheMealDB, solo para inspirar al usuario. No toca datos de los microservicios. */
class InspirationRepository(private val api: MealApi) {
    suspend fun desserts() = safeCall { api.byCategory("Dessert").meals.orEmpty().take(12) }
}