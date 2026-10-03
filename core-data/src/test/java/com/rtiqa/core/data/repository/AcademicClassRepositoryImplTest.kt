package com.rtiqa.core.data.repository

import com.rtiqa.core.data.datasource.AcademicClassDataSource
import com.rtiqa.core.data.di.AppDiContainer
import com.rtiqa.core.domain.error.RtiqaError
import com.rtiqa.core.domain.model.AcademicClass
import com.rtiqa.core.domain.repository.AcademicClassRepository
import com.rtiqa.core.domain.result.RtiqaResult
import com.rtiqa.core.domain.usecase.GetAcademicClassesUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class AcademicClassRepositoryImplTest {

    @Test
    fun realServerData_isReturnedUnchanged_withAllFieldsAndNullablesPreserved() = runTest {
        val realClasses = listOf(
            AcademicClass(
                id = "c_canonical_uuid_101",
                name = "الصف الأول ثانوي - أ",
                academicYear = "1446-1447",
                term = "الفصل الدراسي الأول"
            ),
            AcademicClass(
                id = "c_canonical_uuid_202",
                name = "الصف الثاني ثانوي - ب",
                academicYear = null,
                term = null
            )
        )

        val fakeDataSource = object : AcademicClassDataSource {
            override suspend fun getAcademicClasses(): List<AcademicClass> = realClasses
        }

        val repository = AcademicClassRepositoryImpl(fakeDataSource)
        val result = repository.getAcademicClasses()

        assertTrue("Expected RtiqaResult.Success", result is RtiqaResult.Success)
        val data = (result as RtiqaResult.Success).data
        assertEquals(2, data.size)

        // 1. real server class id unchanged
        assertEquals("c_canonical_uuid_101", data[0].id)
        // 2. name maps unchanged
        assertEquals("الصف الأول ثانوي - أ", data[0].name)
        // 5. populated academicYear/term preserved
        assertEquals("1446-1447", data[0].academicYear)
        assertEquals("الفصل الدراسي الأول", data[0].term)

        // Second item checks
        assertEquals("c_canonical_uuid_202", data[1].id)
        assertEquals("الصف الثاني ثانوي - ب", data[1].name)
        // 3. nullable academicYear remains null
        assertNull(data[1].academicYear)
        // 4. nullable term remains null
        assertNull(data[1].term)
    }

    @Test
    fun emptyListFromDataSource_returnsSuccessWithEmptyList() = runTest {
        val fakeDataSource = object : AcademicClassDataSource {
            override suspend fun getAcademicClasses(): List<AcademicClass> = emptyList()
        }

        val repository = AcademicClassRepositoryImpl(fakeDataSource)
        val result = repository.getAcademicClasses()

        // 6. HTTP 200 [] -> success with empty list
        assertTrue(result is RtiqaResult.Success)
        assertTrue((result as RtiqaResult.Success).data.isEmpty())
    }

    @Test
    fun nullBodyOrEmptyBodyError_returnsNetworkError_notEmptySuccess() = runTest {
        val fakeDataSource = object : AcademicClassDataSource {
            override suspend fun getAcademicClasses(): List<AcademicClass> {
                throw IOException("Empty response body received from server for academic classes")
            }
        }

        val repository = AcademicClassRepositoryImpl(fakeDataSource)
        val result = repository.getAcademicClasses()

        // 7. HTTP 200 null body is NOT converted to empty success
        assertFalse("Must not return Success for null body", result is RtiqaResult.Success)
        assertTrue("Must return RtiqaResult.Error", result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Expected NetworkError on null body IOException", error is RtiqaError.NetworkError)
    }

    @Test
    fun http401_mapsToAuthError_notEmptySuccess() = runTest {
        val httpException = HttpException(
            Response.error<List<AcademicClass>>(401, "{\"error\":\"Unauthorized\"}".toResponseBody(null))
        )
        val fakeDataSource = object : AcademicClassDataSource {
            override suspend fun getAcademicClasses(): List<AcademicClass> = throw httpException
        }

        val repository = AcademicClassRepositoryImpl(fakeDataSource)
        val result = repository.getAcademicClasses()

        // 8. 401 is not converted to empty success
        assertFalse(result is RtiqaResult.Success)
        assertTrue(result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Expected AuthError on 401", error is RtiqaError.AuthError)
        assertEquals("401", (error as RtiqaError.AuthError).errorCode)
    }

    @Test
    fun http403_mapsToAuthError_notEmptySuccess() = runTest {
        val httpException = HttpException(
            Response.error<List<AcademicClass>>(403, "{\"error\":\"Forbidden\"}".toResponseBody(null))
        )
        val fakeDataSource = object : AcademicClassDataSource {
            override suspend fun getAcademicClasses(): List<AcademicClass> = throw httpException
        }

        val repository = AcademicClassRepositoryImpl(fakeDataSource)
        val result = repository.getAcademicClasses()

        // 9. 403 is not converted to empty success
        assertFalse(result is RtiqaResult.Success)
        assertTrue(result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Expected AuthError on 403", error is RtiqaError.AuthError)
        assertEquals("403", (error as RtiqaError.AuthError).errorCode)
    }

    @Test
    fun http500_mapsToNetworkError_notEmptySuccess() = runTest {
        val httpException = HttpException(
            Response.error<List<AcademicClass>>(500, "{\"error\":\"Server Error\"}".toResponseBody(null))
        )
        val fakeDataSource = object : AcademicClassDataSource {
            override suspend fun getAcademicClasses(): List<AcademicClass> = throw httpException
        }

        val repository = AcademicClassRepositoryImpl(fakeDataSource)
        val result = repository.getAcademicClasses()

        // 10. 500 is not converted to empty success
        assertFalse(result is RtiqaResult.Success)
        assertTrue(result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Expected NetworkError on 500", error is RtiqaError.NetworkError)
        assertEquals(500, (error as RtiqaError.NetworkError).statusCode)
    }

    @Test
    fun ioException_mapsToNetworkError_notEmptySuccess() = runTest {
        val fakeDataSource = object : AcademicClassDataSource {
            override suspend fun getAcademicClasses(): List<AcademicClass> =
                throw IOException("Unable to resolve host")
        }

        val repository = AcademicClassRepositoryImpl(fakeDataSource)
        val result = repository.getAcademicClasses()

        // 11. IOException is not converted to empty success
        assertFalse(result is RtiqaResult.Success)
        assertTrue(result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Expected NetworkError on IOException", error is RtiqaError.NetworkError)
    }

    @Test(expected = CancellationException::class)
    fun cancellationException_isRethrownDirectly() = runTest {
        val fakeDataSource = object : AcademicClassDataSource {
            override suspend fun getAcademicClasses(): List<AcademicClass> =
                throw CancellationException("Coroutine was cancelled")
        }

        val repository = AcademicClassRepositoryImpl(fakeDataSource)
        // 12. CancellationException is rethrown
        repository.getAcademicClasses()
    }

    @Test
    fun useCase_delegatesDirectlyToRepository() = runTest {
        val classes = listOf(AcademicClass("cls_1", "فصل 1", null, null))
        val fakeRepo = object : AcademicClassRepository {
            override suspend fun getAcademicClasses(): RtiqaResult<List<AcademicClass>> {
                return RtiqaResult.Success(classes)
            }
        }
        val useCase = GetAcademicClassesUseCase(fakeRepo)
        // 13. GetAcademicClassesUseCase delegates to repository
        val result = useCase()
        assertTrue(result is RtiqaResult.Success)
        assertEquals(classes, (result as RtiqaResult.Success).data)
    }

    @Test
    fun boundaryCheck_noLegacyClassRepositoryOrDaoUsed() {
        // 16. Verify that AcademicClassRepositoryImpl only references AcademicClassDataSource
        val constructorParamTypes = AcademicClassRepositoryImpl::class.java.constructors
            .flatMap { it.parameterTypes.toList() }

        // Must NOT reference legacy SchoolClassDao or ClassRepository
        val hasLegacyClassRepository = constructorParamTypes.any { it.name.contains("ClassRepository") && !it.name.contains("AcademicClass") }
        val hasSchoolClassDao = constructorParamTypes.any { it.name.contains("SchoolClassDao") }

        assertFalse("Must not reference legacy ClassRepository", hasLegacyClassRepository)
        assertFalse("Must not reference legacy SchoolClassDao", hasSchoolClassDao)
    }
}
