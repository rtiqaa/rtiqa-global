package com.rtiqa.core.data.repository

import com.rtiqa.core.data.datasource.GradebookDataSource
import com.rtiqa.core.data.datasource.GradebookRemoteDataSource
import com.rtiqa.core.domain.error.RtiqaError
import com.rtiqa.core.domain.model.ClassGradebook
import com.rtiqa.core.domain.repository.GradebookRepository
import com.rtiqa.core.domain.result.RtiqaResult
import com.rtiqa.core.network.api.RtiqaApiService
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

class GradebookRepositoryImpl(
    private val gradebookDataSource: GradebookDataSource
) : GradebookRepository {

    constructor(apiService: RtiqaApiService) : this(
        gradebookDataSource = GradebookRemoteDataSource(apiService)
    )

    override suspend fun getClassGradebook(classId: String): RtiqaResult<ClassGradebook> {
        if (classId.isBlank()) {
            return RtiqaResult.Error(
                RtiqaError.ValidationError(listOf("Invalid or blank classId"))
            )
        }
        return try {
            val gradebook = gradebookDataSource.getClassGradebook(classId)
            RtiqaResult.Success(gradebook)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            val code = e.code()
            val error = when (code) {
                401, 403 -> RtiqaError.AuthError(
                    message = e.message ?: "Authentication required for class $classId",
                    errorCode = code.toString(),
                    cause = e
                )
                404 -> RtiqaError.NetworkError(
                    message = e.message ?: "Gradebook not found for class $classId",
                    statusCode = 404,
                    cause = e
                )
                else -> RtiqaError.NetworkError(
                    message = e.message ?: "HTTP $code error loading gradebook",
                    statusCode = code,
                    cause = e
                )
            }
            RtiqaResult.Error(error)
        } catch (e: IOException) {
            RtiqaResult.Error(
                RtiqaError.NetworkError(
                    message = e.message ?: "Network error loading gradebook for class $classId",
                    cause = e
                )
            )
        } catch (e: Exception) {
            RtiqaResult.Error(
                RtiqaError.DatabaseError(
                    message = e.message ?: "Failed to load gradebook for class $classId",
                    cause = e
                )
            )
        }
    }
}
