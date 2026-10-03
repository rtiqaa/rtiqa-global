package com.rtiqa.core.data.datasource

import com.rtiqa.core.data.mapper.toDomain
import com.rtiqa.core.domain.model.ClassGradebook
import com.rtiqa.core.network.api.RtiqaApiService
import retrofit2.HttpException
import java.io.IOException

/**
 * Remote data source contract for Gradebook academic operations.
 */
interface GradebookRemoteDataSource : GradebookDataSource

/**
 * Production implementation of [GradebookRemoteDataSource] backed by [RtiqaApiService].
 */
open class GradebookRemoteDataSourceImpl(
    private val apiService: RtiqaApiService
) : GradebookRemoteDataSource {

    override suspend fun getClassGradebook(classId: String): ClassGradebook {
        val response = apiService.getClassGradebook(classId)
        if (response.isSuccessful) {
            val body = response.body()
                ?: throw IOException("Empty response body received from server for class $classId")
            return body.toDomain()
        }
        throw HttpException(response)
    }
}

/**
 * Convenience factory function creating a [GradebookRemoteDataSource] from [RtiqaApiService].
 */
fun GradebookRemoteDataSource(apiService: RtiqaApiService): GradebookRemoteDataSource =
    GradebookRemoteDataSourceImpl(apiService)
