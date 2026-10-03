package com.rtiqa.core.data.repository

import com.rtiqa.core.data.datasource.GradebookDataSource
import com.rtiqa.core.domain.error.RtiqaError
import com.rtiqa.core.domain.model.ClassGradebook
import com.rtiqa.core.domain.model.GradebookAssessment
import com.rtiqa.core.domain.model.GradebookScore
import com.rtiqa.core.domain.model.GradebookStudent
import com.rtiqa.core.domain.result.RtiqaResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class GradebookRepositoryImplTest {

    @Test
    fun realData_isReturnedUnchanged_withNullableValuesAndZerosPreserved() = runTest {
        val realGradebook = ClassGradebook(
            classId = "cls_real_777",
            students = listOf(
                GradebookStudent(
                    studentId = "std_real_01",
                    displayName = "فهد العتيبي",
                    studentNumber = null // nullable studentNumber
                ),
                GradebookStudent(
                    studentId = "std_real_02",
                    displayName = "سعد الدوسري",
                    studentNumber = "442002"
                )
            ),
            assessments = listOf(
                GradebookAssessment(
                    assessmentId = "asm_quiz_1",
                    title = "اختبار قصير 1",
                    maxScore = 15.0,
                    weight = null // nullable weight
                ),
                GradebookAssessment(
                    assessmentId = "asm_exam_final",
                    title = "الاختبار النهائي",
                    maxScore = 50.0,
                    weight = 0.5
                )
            ),
            scores = listOf(
                GradebookScore(
                    studentId = "std_real_01",
                    assessmentId = "asm_quiz_1",
                    score = null // nullable score
                ),
                GradebookScore(
                    studentId = "std_real_01",
                    assessmentId = "asm_exam_final",
                    score = 0.0 // explicit 0.0 score
                ),
                GradebookScore(
                    studentId = "std_real_02",
                    assessmentId = "asm_exam_final",
                    score = 45.0
                )
            )
        )

        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                return realGradebook
            }
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("cls_real_777")

        assertTrue("Expected RtiqaResult.Success", result is RtiqaResult.Success)
        val data = (result as RtiqaResult.Success).data
        assertEquals("cls_real_777", data.classId)

        // Preserved nullable studentNumber
        assertEquals(2, data.students.size)
        assertNull(data.students[0].studentNumber)
        assertEquals("442002", data.students[1].studentNumber)

        // Preserved nullable weight
        assertEquals(2, data.assessments.size)
        assertNull(data.assessments[0].weight)
        assertEquals(0.5, data.assessments[1].weight ?: 0.0, 0.001)

        // Preserved nullable score and explicit 0.0
        assertEquals(3, data.scores.size)
        assertNull("Score null must remain null", data.scores[0].score)
        assertEquals("Score 0.0 must remain 0.0", 0.0, data.scores[1].score ?: -1.0, 0.001)
        assertEquals(45.0, data.scores[2].score ?: 0.0, 0.001)
    }

    @Test
    fun successfulEmptyResponse_returnsSuccessWithEmptyArrays() = runTest {
        val emptyGradebook = ClassGradebook(
            classId = "cls_legit_empty",
            students = emptyList(),
            assessments = emptyList(),
            scores = emptyList()
        )

        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook = emptyGradebook
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("cls_legit_empty")

        assertTrue(result is RtiqaResult.Success)
        val data = (result as RtiqaResult.Success).data
        assertEquals("cls_legit_empty", data.classId)
        assertTrue(data.students.isEmpty())
        assertTrue(data.assessments.isEmpty())
        assertTrue(data.scores.isEmpty())
    }

    @Test
    fun realClassId_isPassedToDataSource() = runTest {
        var queriedClassId: String? = null
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                queriedClassId = classId
                return ClassGradebook(classId, emptyList(), emptyList(), emptyList())
            }
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        repository.getClassGradebook("cls_specific_999")

        assertEquals("cls_specific_999", queriedClassId)
    }

    @Test
    fun blankClassId_returnsValidationError() = runTest {
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook =
                ClassGradebook(classId, emptyList(), emptyList(), emptyList())
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("   ")

        assertTrue("Blank classId should return ValidationError", result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue(error is RtiqaError.ValidationError)
    }

    @Test
    fun nullResponseBody_mapsToError_neverReturnsEmptySuccess() = runTest {
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                throw IOException("Empty response body received from server")
            }
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("cls_null_body")

        assertTrue("Expected RtiqaResult.Error on null response body", result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Error should be NetworkError", error is RtiqaError.NetworkError)
    }

    @Test
    fun http404NotFound_mapsToNetworkErrorWithStatusCode404_neverReturnsEmptySuccess() = runTest {
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                throw HttpException(Response.error<Any>(404, "Class not found".toResponseBody(null)))
            }
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("cls_missing_404")

        assertTrue("404 must return RtiqaResult.Error, never empty Success", result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Error should be NetworkError", error is RtiqaError.NetworkError)
        assertEquals(404, (error as RtiqaError.NetworkError).statusCode)
    }

    @Test
    fun http401Unauthorized_mapsToAuthError_neverReturnsEmptySuccess() = runTest {
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                throw HttpException(Response.error<Any>(401, "Unauthorized".toResponseBody(null)))
            }
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("cls_unauthorized")

        assertTrue(result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Should be AuthError", error is RtiqaError.AuthError)
        assertEquals("401", (error as RtiqaError.AuthError).errorCode)
    }

    @Test
    fun http403Forbidden_mapsToAuthError_neverReturnsEmptySuccess() = runTest {
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                throw HttpException(Response.error<Any>(403, "Forbidden".toResponseBody(null)))
            }
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("cls_forbidden")

        assertTrue(result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Should be AuthError", error is RtiqaError.AuthError)
        assertEquals("403", (error as RtiqaError.AuthError).errorCode)
    }

    @Test
    fun http500ServerError_mapsToNetworkError_neverReturnsEmptySuccess() = runTest {
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                throw HttpException(Response.error<Any>(500, "Internal Server Error".toResponseBody(null)))
            }
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("cls_internal_error")

        assertTrue(result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Should be NetworkError", error is RtiqaError.NetworkError)
        assertEquals(500, (error as RtiqaError.NetworkError).statusCode)
    }

    @Test
    fun ioException_mapsToNetworkError_neverReturnsEmptySuccess() = runTest {
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                throw IOException("Connection timed out")
            }
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("cls_timeout")

        assertTrue(result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Should be NetworkError", error is RtiqaError.NetworkError)
        assertTrue(error.message.contains("timed out") || error.message.contains("Network error"))
    }

    @Test
    fun cancellationException_isRethrown_neverSwallowed() = runTest {
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                throw CancellationException("Coroutine scope cancelled")
            }
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        try {
            repository.getClassGradebook("cls_cancelled")
            fail("Expected CancellationException to be rethrown")
        } catch (e: CancellationException) {
            assertEquals("Coroutine scope cancelled", e.message)
        }
    }

    @Test
    fun genericException_mapsToDatabaseError() = runTest {
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                throw IllegalStateException("Database I/O failure")
            }
        }

        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("cls_generic_error")

        assertTrue("Expected RtiqaResult.Error", result is RtiqaResult.Error)
        val error = (result as RtiqaResult.Error).error
        assertTrue("Error should be DatabaseError", error is RtiqaError.DatabaseError)
        assertTrue(error.message.contains("Database I/O failure"))
    }

    @Test
    fun noFabricatedIdentityIsIntroduced() = runTest {
        val fakeDataSource = object : GradebookDataSource {
            override suspend fun getClassGradebook(classId: String): ClassGradebook {
                return ClassGradebook(classId, emptyList(), emptyList(), emptyList())
            }
        }
        val repository = GradebookRepositoryImpl(fakeDataSource)
        val result = repository.getClassGradebook("cls_arbitrary_123")

        assertTrue(result is RtiqaResult.Success)
        val data = (result as RtiqaResult.Success).data
        assertFalse(data.classId == "cls-101")
        assertFalse(data.classId == "school_001")
        assertFalse(data.classId == "org_001")
        assertEquals("cls_arbitrary_123", data.classId)
    }
}
