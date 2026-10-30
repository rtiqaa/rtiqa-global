package com.rtiqa.core.network.api

import com.squareup.moshi.Json
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class NetworkUserDto(
    val id: String,
    val email: String,
    val name: String,
    val streakCount: Int,
    val totalXp: Int
)

data class LoginRequestDto(
    val email: String,
    val passwordHash: String
)

data class RegisterRequestDto(
    val name: String,
    val email: String,
    val passwordHash: String
)

data class AuthResponseDto(
    val token: String,
    val user: NetworkUserDto,
    @Json(name = "organization_id") val organizationId: String? = null
)

data class NetworkCourseDto(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val difficulty: String,
    val totalModules: Int,
    val completedModules: Int,
    val progressPercent: Float
)

data class NetworkLessonDto(
    val id: String,
    val courseId: String,
    val title: String,
    val content: String,
    val moduleOrder: Int,
    val estimatedMinutes: Int = 10,
    val isCompleted: Boolean = false,
    val audioUrl: String? = null
)

data class LessonCompletionResponseDto(
    val success: Boolean,
    val lessonId: String,
    val courseId: String,
    val completed: Boolean,
    val courseProgressPercent: Float,
    val completedLessons: Int,
    val totalLessons: Int
)

typealias LessonProgressResponseDto = LessonCompletionResponseDto

data class LessonProgressRequestDto(
    val completed: Boolean? = true,
    val score: Int? = null
)

data class NetworkSyncPayloadDto(
    val userId: String,
    val progressUpdates: List<Map<String, String>>,
    val lastSyncedTimestamp: Long
)

data class NetworkSyncResponseDto(
    val success: Boolean,
    val syncedAt: Long,
    val serverMessage: String
)

data class GradebookStudentDto(
    val studentId: String,
    val displayName: String,
    val studentNumber: String? = null
)

data class GradebookAssessmentDto(
    val assessmentId: String,
    val title: String,
    val maxScore: Double,
    val weight: Double? = null
)

data class GradebookScoreDto(
    val studentId: String,
    val assessmentId: String,
    val score: Double? = null
)

data class ClassGradebookDto(
    val classId: String,
    val students: List<GradebookStudentDto>,
    val assessments: List<GradebookAssessmentDto>,
    val scores: List<GradebookScoreDto>
)

data class AcademicClassDto(
    val id: String,
    val name: String,
    val academicYear: String? = null,
    val term: String? = null
)

/**
 * Production Retrofit interface for Rtiqa remote backend services.
 */
interface RtiqaApiService {

    @GET("api/v1/classes")
    suspend fun getAcademicClasses(): Response<List<AcademicClassDto>>

    @POST("api/v1/auth/login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): Response<AuthResponseDto>

    @POST("api/v1/auth/register")
    suspend fun register(
        @Body request: RegisterRequestDto
    ): Response<AuthResponseDto>

    @GET("api/v1/user/profile")
    suspend fun getUserProfile(): Response<NetworkUserDto>

    @GET("api/v1/courses")
    suspend fun getCourses(
        @Query("category") category: String? = null
    ): Response<List<NetworkCourseDto>>

    @GET("api/v1/courses/{courseId}")
    suspend fun getCourse(
        @Path("courseId") courseId: String
    ): Response<NetworkCourseDto>

    @GET("api/v1/courses/{courseId}/lessons")
    suspend fun getCourseLessons(
        @Path("courseId") courseId: String
    ): Response<List<NetworkLessonDto>>

    @GET("api/v1/courses/{courseId}/lessons/{lessonId}")
    suspend fun getLesson(
        @Path("courseId") courseId: String,
        @Path("lessonId") lessonId: String
    ): Response<NetworkLessonDto>

    @POST("api/v1/courses/{courseId}/lessons/{lessonId}/complete")
    suspend fun completeLesson(
        @Path("courseId") courseId: String,
        @Path("lessonId") lessonId: String
    ): Response<LessonCompletionResponseDto>

    @POST("api/v1/courses/{courseId}/lessons/{lessonId}/progress")
    suspend fun updateLessonProgress(
        @Path("courseId") courseId: String,
        @Path("lessonId") lessonId: String,
        @Body request: LessonProgressRequestDto = LessonProgressRequestDto()
    ): Response<LessonProgressResponseDto>

    @POST("api/v1/sync")
    suspend fun syncOfflineData(
        @Body payload: NetworkSyncPayloadDto
    ): Response<NetworkSyncResponseDto>

    @GET("api/v1/classes/{classId}/gradebook")
    suspend fun getClassGradebook(
        @Path("classId") classId: String
    ): Response<ClassGradebookDto>

    @GET("api/v1/classes")
    suspend fun getAcademicClasses(): Response<List<AcademicClassDto>>
}
