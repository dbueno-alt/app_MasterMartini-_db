package com.example.myapplication.data.remote

import com.example.myapplication.data.model.*
import okhttp3.MultipartBody
import retrofit2.http.*

interface AuthApi {
    @POST("api/auth/register") suspend fun register(@Body r: RegisterRequest): MessageResponse
    @POST("api/auth/verify") suspend fun verify(@Body r: VerifyRequest): AuthResponse
    @POST("api/auth/resend") suspend fun resend(@Body r: ResendRequest): MessageResponse
    @POST("api/auth/login") suspend fun login(@Body r: LoginRequest): AuthResponse

    @PUT("api/users/me") suspend fun updateProfile(@Body r: UpdateProfileRequest): AuthResponse
    @Multipart @POST("api/users/me/avatar") suspend fun uploadAvatar(@Part photo: MultipartBody.Part): AuthResponse
    @POST("api/users/me/password") suspend fun changePassword(@Body r: ChangePasswordRequest): MessageResponse
    @POST("api/users/me/email/request") suspend fun requestEmailChange(@Body r: EmailChangeRequest): MessageResponse
    @POST("api/users/me/email/confirm") suspend fun confirmEmailChange(@Body r: CodeRequest): AuthResponse
}

interface WorkshopApi {
    @GET("api/workshops") suspend fun list(): List<WorkshopSummary>
    @GET("api/workshops/{id}") suspend fun detail(@Path("id") id: Long): WorkshopDetail
    @GET("api/videos/{id}/stream") suspend fun streamUrl(@Path("id") id: Long): StreamUrl
    @POST("api/videos/{id}/complete") suspend fun complete(@Path("id") id: Long)
    @Multipart @POST("api/workshops/{id}/submission")
    suspend fun submit(@Path("id") id: Long, @Part photo: MultipartBody.Part): SubmissionResult
    @GET("api/workshops/{id}/submissions") suspend fun submissions(@Path("id") id: Long): List<SubmissionDto>
    @GET("api/me/medals") suspend fun medals(): List<MedalDto>

    // Administrador
    @GET("api/admin/submissions/pending") suspend fun pendingSubmissions(): List<SubmissionDto>
    @POST("api/admin/submissions/{id}/approve") suspend fun approveSubmission(@Path("id") id: Long): SubmissionDto
    @POST("api/admin/submissions/{id}/reject") suspend fun rejectSubmission(@Path("id") id: Long): SubmissionDto

    @POST("api/admin/workshops") suspend fun create(@Body r: WorkshopRequest): WorkshopDetail
    @PUT("api/admin/workshops/{id}") suspend fun update(@Path("id") id: Long, @Body r: WorkshopRequest): WorkshopDetail
    @DELETE("api/admin/workshops/{id}") suspend fun delete(@Path("id") id: Long)
    @Multipart @POST("api/admin/workshops/{id}/cover") suspend fun uploadCover(@Path("id") id: Long, @Part photo: MultipartBody.Part)
    @POST("api/admin/uploads/video-url") suspend fun videoUploadUrl(@Body r: UploadUrlRequest): PresignedUpload
    @POST("api/admin/workshops/{id}/videos") suspend fun addVideo(@Path("id") id: Long, @Body r: VideoRequest): VideoDto
    @DELETE("api/admin/videos/{id}") suspend fun deleteVideo(@Path("id") id: Long)
}

interface CatalogApi {
    @GET("api/products") suspend fun list(@Query("q") q: String?): List<ProductDto>
    @POST("api/admin/products") suspend fun create(@Body r: ProductRequest): ProductDto
    @PUT("api/admin/products/{id}") suspend fun update(@Path("id") id: Long, @Body r: ProductRequest): ProductDto
    @DELETE("api/admin/products/{id}") suspend fun delete(@Path("id") id: Long)
    @Multipart @POST("api/admin/products/{id}/image") suspend fun uploadImage(@Path("id") id: Long, @Part photo: MultipartBody.Part): ProductDto
}

/** API externa pública (sin autenticación): https://www.themealdb.com */
interface MealApi {
    @GET("api/json/v1/1/filter.php") suspend fun byCategory(@Query("c") category: String): MealsResponse
}
