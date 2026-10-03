package com.rtiqa.core.data.datasource

import com.rtiqa.core.data.mapper.toDomain
import com.rtiqa.core.domain.model.AcademicClass
import com.rtiqa.core.network.api.RtiqaApiService
import retrofit2.HttpException
import java.io.IOException

/**
 * Remote data source contract for canonical academic classes read operations.
 */
interface AcademicClassRemoteDataSource : AcademicClassDataSource

/**
 * Production implementation of [AcademicClassRemoteDataSource] backed by [RtiqaApiService].
 */
open class AcademicClassRemoteDataSourceImpl(
    private val apiService: RtiqaApiService
) : AcademicClassRemoteDataSource {

    override suspend fun getAcademicClasses(): List<AcademicClass> {
        val response = apiService.getAcademicClasses()
        if (response.isSuccessful) {
            val body = response.body()
                ?: throw IOException("Empty response body received from server for academic classes")
            return body.map { it.toDomain() }
        }
        throw HttpException(response)
    }
}

/**
 * Convenience factory function creating an [AcademicClassRemoteDataSource] from [RtiqaApiService].
 */
fun AcademicClassRemoteDataSource(apiService: RtiqaApiService): AcademicClassRemoteDataSource =
    AcademicClassRemoteDataSourceImpl(apiService)
