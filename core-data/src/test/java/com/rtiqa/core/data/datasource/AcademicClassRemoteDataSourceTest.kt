package com.rtiqa.core.data.datasource

import com.rtiqa.core.network.api.RtiqaApiService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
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

class AcademicClassRemoteDataSourceTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var apiService: RtiqaApiService
    private lateinit var remoteDataSource: AcademicClassRemoteDataSource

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

        remoteDataSource = AcademicClassRemoteDataSource(apiService)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun successfulResponse_mapsRealServerClassIdUnchanged_andPreservesAllFields() = runTest {
        val classesJson = """
            [
              {
                "id": "c_server_uuid_999",
                "name": "الصف الثالث ثانوي - علمي",
                "academicYear": "1446-1447",
                "term": "الفصل الأول"
              },
              {
                "id": "c_server_uuid_888",
                "name": "الصف الأول ثانوي - أ",
                "academicYear": null,
                "term": null
              }
            ]
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(classesJson)
                .addHeader("Content-Type", "application/json")
        )

        val result = remoteDataSource.getAcademicClasses()
        val recordedRequest = mockWebServer.takeRequest()

        assertEquals("GET", recordedRequest.method)
        assertEquals("/api/v1/classes", recordedRequest.path)

        assertEquals(2, result.size)

        // 1. real server class id unchanged
        assertEquals("c_server_uuid_999", result[0].id)
        // 2. name maps unchanged
        assertEquals("الصف الثالث ثانوي - علمي", result[0].name)
        // 5. populated academicYear/term are preserved
        assertEquals("1446-1447", result[0].academicYear)
        assertEquals("الفصل الأول", result[0].term)

        // Second item checks
        assertEquals("c_server_uuid_888", result[1].id)
        assertEquals("الصف الأول ثانوي - أ", result[1].name)
        // 3. nullable academicYear remains null
        assertNull(result[1].academicYear)
        // 4. nullable term remains null
        assertNull(result[1].term)
    }

    @Test
    fun http200EmptyArray_returnsSuccessfulEmptyList() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("[]")
                .addHeader("Content-Type", "application/json")
        )

        val result = remoteDataSource.getAcademicClasses()
        assertTrue("Expected empty list for []", result.isEmpty())
    }

    @Test
    fun http200NullBody_throwsExplicitError_neverConvertsToEmptySuccess() = runTest {
        val fakeApiService = object : RtiqaApiService by apiService {
            override suspend fun getAcademicClasses(): retrofit2.Response<List<com.rtiqa.core.network.api.AcademicClassDto>> {
                return retrofit2.Response.success<List<com.rtiqa.core.network.api.AcademicClassDto>>(200, null)
            }
        }
        val ds = AcademicClassRemoteDataSource(fakeApiService)

        try {
            ds.getAcademicClasses()
            fail("Expected IOException on null body")
        } catch (e: IOException) {
            assertTrue(e.message?.contains("Empty response body") == true)
        }
    }

    @Test
    fun http401_throwsHttpException_notConvertedToEmptySuccess() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"error":"Unauthorized"}""")
                .addHeader("Content-Type", "application/json")
        )

        try {
            remoteDataSource.getAcademicClasses()
            fail("Expected HttpException for 401")
        } catch (e: HttpException) {
            assertEquals(401, e.code())
        }
    }

    @Test
    fun http403_throwsHttpException_notConvertedToEmptySuccess() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody("""{"error":"Forbidden"}""")
                .addHeader("Content-Type", "application/json")
        )

        try {
            remoteDataSource.getAcademicClasses()
            fail("Expected HttpException for 403")
        } catch (e: HttpException) {
            assertEquals(403, e.code())
        }
    }

    @Test
    fun http500_throwsHttpException_notConvertedToEmptySuccess() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(500)
                .setBody("""{"error":"Internal Server Error"}""")
                .addHeader("Content-Type", "application/json")
        )

        try {
            remoteDataSource.getAcademicClasses()
            fail("Expected HttpException for 500")
        } catch (e: HttpException) {
            assertEquals(500, e.code())
        }
    }

    @Test
    fun ioException_throwsIOException_notConvertedToEmptySuccess() = runTest {
        mockWebServer.enqueue(
            MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)
        )

        try {
            remoteDataSource.getAcademicClasses()
            fail("Expected IOException on connection failure")
        } catch (e: IOException) {
            assertNotNull(e)
        }
    }

    @Test(expected = CancellationException::class)
    fun cancellationException_isRethrown() = runTest {
        val fakeApiService = object : RtiqaApiService by apiService {
            override suspend fun getAcademicClasses(): retrofit2.Response<List<com.rtiqa.core.network.api.AcademicClassDto>> {
                throw CancellationException("Job was cancelled")
            }
        }
        val ds = AcademicClassRemoteDataSource(fakeApiService)
        ds.getAcademicClasses()
    }
}
