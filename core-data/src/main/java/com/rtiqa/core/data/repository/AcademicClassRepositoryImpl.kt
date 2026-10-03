package com.rtiqa.core.data.repository

import com.rtiqa.core.data.datasource.AcademicClassDataSource
import com.rtiqa.core.data.datasource.AcademicClassRemoteDataSource
import com.rtiqa.core.domain.error.RtiqaError
import com.rtiqa.core.domain.model.AcademicClass
import com.rtiqa.core.domain.repository.AcademicClassRepository
import com.rtiqa.core.domain.result.RtiqaResult
import com.rtiqa.core.network.api.RtiqaApiService
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

class AcademicClassRepositoryImpl(
    private val academicClassDataSource: AcademicClassDataSource
) : AcademicClassRepository {

    constructor(apiService: RtiqaApiService) : this(
        academicClassDataSource = AcademicClassRemoteDataSource(apiService)
    )

    override suspend fun getAcademicClasses(): RtiqaResult<List<AcademicClass>> {
        return try {
            val classes = academicClassDataSource.getAcademicClasses()
            RtiqaResult.Success(classes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            val code = e.code()
            val error = when (code) {
                401, 403 -> RtiqaError.AuthError(
                    message = e.message ?: "Authentication required to access academic classes",
                    errorCode = code.toString(),
                    cause = e
                )
                404 -> RtiqaError.NetworkError(
                    message = e.message ?: "Academic classes not found",
                    statusCode = 404,
                    cause = e
                )
                else -> RtiqaError.NetworkError(
                    message = e.message ?: "HTTP $code error loading academic classes",
                    statusCode = code,
                    cause = e
                )
            }
            RtiqaResult.Error(error)
        } catch (e: IOException) {
            RtiqaResult.Error(
                RtiqaError.NetworkError(
                    message = e.message ?: "Network error loading academic classes",
                    cause = e
                )
            )
        } catch (e: Exception) {
            RtiqaResult.Error(
                RtiqaError.NetworkError(
                    message = e.message ?: "Failed to load academic classes",
                    cause = e
                )
            )
        }
    }
}
