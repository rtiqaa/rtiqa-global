package com.rtiqa.core.data.datasource

import com.rtiqa.core.network.api.RtiqaApiService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException

class GradebookRemoteDataSourceTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var apiService: RtiqaApiService
    private lateinit var remoteDataSource: GradebookRemoteDataSource

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

        val okHttpClient = OkHttpClient.Builder().build()

        apiService = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RtiqaApiService::class.java)

        remoteDataSource = GradebookRemoteDataSource(apiService)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun successfulRealResponse_mapsAllFieldsAndPreservesNullsAndZeros() = runTest {
        val gradebookJson = """
            {
              "classId": "cls-707",
              "students": [
                {
                  "studentId": "std-001",
                  "displayName": "عمر الشمري",
                  "studentNumber": null
                },
                {
                  "studentId": "std-002",
                  "displayName": "فهد العتيبي",
                  "studentNumber": "44102"
                }
              ],
              "assessments": [
                {
                  "assessmentId": "asm-quiz-1",
                  "title": "اختبار قصير 1",
                  "maxScore": 20.0,
                  "weight": null
                },
                {
                  "assessmentId": "asm-midterm",
                  "title": "الاختبار النصفي",
                  "maxScore": 50.0,
                  "weight": 0.3
                }
              ],
              "scores": [
                {
                  "studentId": "std-001",
                  "assessmentId": "asm-quiz-1",
                  "score": null
                },
                {
                  "studentId": "std-001",
                  "assessmentId": "asm-midterm",
                  "score": 0.0
                },
                {
                  "studentId": "std-002",
                  "assessmentId": "asm-midterm",
                  "score": 48.5
                }
              ]
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(gradebookJson)
                .addHeader("Content-Type", "application/json")
        )

        val result = remoteDataSource.getClassGradebook("cls-707")
        val recordedRequest = mockWebServer.takeRequest()

        assertEquals("GET", recordedRequest.method)
        assertEquals("/api/v1/classes/cls-707/gradebook", recordedRequest.path)

        assertNotNull(result)
        assertEquals("cls-707", result.classId)
        assertEquals(2, result.students.size)

        // Nullable studentNumber preserved
        assertEquals("std-001", result.students[0].studentId)
        assertNull("studentNumber null must remain null", result.students[0].studentNumber)
        assertEquals("std-002", result.students[1].studentId)
        assertEquals("44102", result.students[1].studentNumber)

        // Nullable weight preserved
        assertEquals(2, result.assessments.size)
        assertNull("weight null must remain null", result.assessments[0].weight)
        assertEquals(0.3, result.assessments[1].weight ?: 0.0, 0.001)

        // Nullable score preserved and explicit 0.0 preserved
        assertEquals(3, result.scores.size)
        assertNull("score null must remain null", result.scores[0].score)
        assertEquals("explicit 0.0 score must remain 0.0", 0.0, result.scores[1].score ?: -1.0, 0.001)
        assertEquals(48.5, result.scores[2].score ?: 0.0, 0.001)
    }

    @Test
    fun successfulEmptyResponse_returnsValidEmptyGradebook() = runTest {
        val emptyGradebookJson = """
            {
              "classId": "cls-empty",
              "students": [],
              "assessments": [],
              "scores": []
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(emptyGradebookJson)
                .addHeader("Content-Type", "application/json")
        )

        val result = remoteDataSource.getClassGradebook("cls-empty")
        assertNotNull(result)
        assertEquals("cls-empty", result.classId)
        assertTrue(result.students.isEmpty())
        assertTrue(result.assessments.isEmpty())
        assertTrue(result.scores.isEmpty())
    }

    @Test
    fun nullResponseBody_throwsExplicitError() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(204)
        )

        try {
            remoteDataSource.getClassGradebook("cls-empty-body")
            fail("Expected exception for null response body")
        } catch (e: Exception) {
            assertTrue("Expected IOException or IllegalStateException", e is IOException || e is IllegalStateException)
        }
    }

    @Test
    fun http404NotFound_throwsHttpException_neverReturnsEmptySuccess() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(404)
                .setBody("""{"code": 404, "message": "Class not found"}""")
                .addHeader("Content-Type", "application/json")
        )

        try {
            remoteDataSource.getClassGradebook("cls-missing")
            fail("Expected HttpException with status 404")
        } catch (e: HttpException) {
            assertEquals(404, e.code())
        }
    }

    @Test
    fun http401Unauthorized_throwsHttpException() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"code": 401, "message": "Unauthorized"}""")
                .addHeader("Content-Type", "application/json")
        )

        try {
            remoteDataSource.getClassGradebook("cls-unauthorized")
            fail("Expected HttpException with status 401")
        } catch (e: HttpException) {
            assertEquals(401, e.code())
        }
    }

    @Test
    fun http403Forbidden_throwsHttpException() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody("""{"code": 403, "message": "Forbidden"}""")
                .addHeader("Content-Type", "application/json")
        )

        try {
            remoteDataSource.getClassGradebook("cls-forbidden")
            fail("Expected HttpException with status 403")
        } catch (e: HttpException) {
            assertEquals(403, e.code())
        }
    }

    @Test
    fun http500ServerError_throwsHttpException() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(500)
                .setBody("""{"code": 500, "message": "Internal error"}""")
                .addHeader("Content-Type", "application/json")
        )

        try {
            remoteDataSource.getClassGradebook("cls-server-error")
            fail("Expected HttpException with status 500")
        } catch (e: HttpException) {
            assertEquals(500, e.code())
        }
    }

    @Test
    fun networkFailure_throwsIOException() = runTest {
        mockWebServer.shutdown()

        try {
            remoteDataSource.getClassGradebook("cls-net-down")
            fail("Expected IOException on network disconnect")
        } catch (e: IOException) {
            assertNotNull(e)
        }
    }
}
