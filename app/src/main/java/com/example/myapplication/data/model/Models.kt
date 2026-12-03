package com.example.myapplication.data.model

data class UserDto(val id: Long, val email: String, val name: String, val avatarUrl: String?, val role: String, val emailVerified: Boolean) {
    val isAdmin: Boolean get() = role == "ADMIN"
}
data class AuthResponse(val token: String, val user: UserDto)
data class MessageResponse(val message: String)
data class RegisterRequest(val email: String, val password: String, val name: String)
data class LoginRequest(val email: String, val password: String)
data class VerifyRequest(val email: String, val code: String)
data class ResendRequest(val email: String)
data class UpdateProfileRequest(val name: String)
data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)
data class EmailChangeRequest(val newEmail: String, val password: String)
data class CodeRequest(val code: String)

data class WorkshopSummary(
    val id: Long, val title: String, val description: String?, val coverUrl: String?, val medalName: String,
    val totalVideos: Long, val completedVideos: Long, val medalEarned: Boolean
)
data class VideoDto(val id: Long, val title: String, val position: Int, val completed: Boolean)
data class WorkshopDetail(
    val id: Long, val title: String, val description: String?, val ingredients: List<String>, val coverUrl: String?,
    val medalName: String, val videos: List<VideoDto>, val allVideosCompleted: Boolean, val medalEarned: Boolean, val hasSubmission: Boolean
)
data class WorkshopRequest(val title: String, val description: String, val ingredients: List<String>, val medalName: String)
data class VideoRequest(val title: String, val key: String, val position: Int? = null)
data class UploadUrlRequest(val filename: String, val contentType: String)
data class PresignedUpload(val uploadUrl: String, val key: String)
data class StreamUrl(val url: String)
data class SubmissionDto(val id: Long, val userId: Long, val userName: String, val userAvatarUrl: String?, val photoUrl: String, val createdAt: String)
data class MedalDto(val id: Long, val workshopId: Long, val name: String, val awardedAt: String)
data class SubmissionResult(val submission: SubmissionDto, val medalAwarded: MedalDto?)

data class ProductDto(val id: Long, val name: String, val description: String?, val category: String?, val imageUrl: String?)
data class ProductRequest(val name: String, val description: String, val category: String)

// API externa (TheMealDB): postres de inspiración
data class Meal(val idMeal: String, val strMeal: String, val strMealThumb: String)
data class MealsResponse(val meals: List<Meal>?)
