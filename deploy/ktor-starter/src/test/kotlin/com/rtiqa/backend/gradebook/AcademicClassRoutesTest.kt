package com.rtiqa.backend.gradebook

import com.rtiqa.backend.auth.EnterpriseRole
import com.rtiqa.backend.auth.TenantContext
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.routing.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.sql.Connection
import java.sql.SQLException
import java.util.UUID

class AcademicClassRoutesTest {

    private fun Application.testClassesModule(
        mockSubject: String?,
        mockRole: EnterpriseRole?,
        mockRepository: AcademicClassRepository = AcademicClassRepository(),
        mockGradebookRepository: GradebookRepository = GradebookRepository(),
        mockTransactionRunner: (suspend (TenantContext, suspend (Connection) -> Any?) -> Any?)? = null
    ) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        install(Authentication) {
            provider("auth-jwt") {
                authenticate { context ->
                    if (mockSubject != null) {
                        val principal = JWTPrincipal(com.auth0.jwt.interfaces.Payload::class.java.cast(
                            object : java.lang.reflect.InvocationHandler {
                                override fun invoke(proxy: Any?, method: java.lang.reflect.Method?, args: Array<out Any>?): Any? {
                                    if (method?.name == "getSubject") return mockSubject
                                    return null
                                }
                            }.let { java.lang.reflect.Proxy.newProxyInstance(
                                this::class.java.classLoader,
                                arrayOf(com.auth0.jwt.interfaces.Payload::class.java),
                                it
                            ) }
                        ))
                        context.principal(principal)
                    }
                }
            }
        }

        routing {
            gradebookRoutes(
                gradebookRepository = mockGradebookRepository,
                academicClassRepository = mockRepository,
                authProvider = "auth-jwt",
                checkMembership = { _, _ -> mockRole },
                transactionRunner = mockTransactionRunner
            )
        }
    }

    @Test
    fun `GET classes without JWT returns 401 Unauthorized`() = testApplication {
        application {
            testClassesModule(
                mockSubject = null,
                mockRole = null
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun `GET classes without X-Tenant-ID header returns 400 Bad Request`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.TEACHER
            )
        }

        val response = client.get("/api/v1/classes")
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertTrue(response.bodyAsText().contains("Missing or invalid X-Tenant-ID header"))
    }

    @Test
    fun `GET classes with invalid X-Tenant-ID returns 400 Bad Request`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.TEACHER
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", "not-a-valid-uuid")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertTrue(response.bodyAsText().contains("Missing or invalid X-Tenant-ID header"))
    }

    @Test
    fun `GET classes with user not active in tenant returns 403 Forbidden`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = null // No active membership in this tenant
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }
        assertEquals(HttpStatusCode.Forbidden, response.status)
    }

    @Test
    fun `GET classes with unauthorized STUDENT role returns 403 Forbidden`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.STUDENT
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }
        assertEquals(HttpStatusCode.Forbidden, response.status)
        assertTrue(response.bodyAsText().contains("Insufficient permissions"))
    }

    @Test
    fun `GET classes with unauthorized PARENT role returns 403 Forbidden`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.PARENT
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }
        assertEquals(HttpStatusCode.Forbidden, response.status)
        assertTrue(response.bodyAsText().contains("Insufficient permissions"))
    }

    @Test
    fun `GET classes with unauthorized STAFF role returns 403 Forbidden`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.STAFF
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }
        assertEquals(HttpStatusCode.Forbidden, response.status)
        assertTrue(response.bodyAsText().contains("Insufficient permissions"))
    }

    @Test
    fun `GET classes with allowed role ORG_ADMIN returns 200 OK`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.ORG_ADMIN,
                mockTransactionRunner = { _, _ -> emptyList<AcademicClassDto>() }
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }
        assertEquals(HttpStatusCode.OK, response.status)
    }

    @Test
    fun `GET classes with allowed role PRINCIPAL returns 200 OK`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.PRINCIPAL,
                mockTransactionRunner = { _, _ -> emptyList<AcademicClassDto>() }
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }
        assertEquals(HttpStatusCode.OK, response.status)
    }

    @Test
    fun `GET classes with allowed role VICE_PRINCIPAL returns 200 OK`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.VICE_PRINCIPAL,
                mockTransactionRunner = { _, _ -> emptyList<AcademicClassDto>() }
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }
        assertEquals(HttpStatusCode.OK, response.status)
    }

    @Test
    fun `GET classes with TEACHER role returns 200 OK and JSON array of real classes`() = testApplication {
        val classId = UUID.randomUUID().toString()
        val mockClass = AcademicClassDto(
            id = classId,
            name = "لغتي الجميلة",
            academicYear = "2025-2026",
            term = "الفصل الثاني"
        )

        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.TEACHER,
                mockTransactionRunner = { _, _ -> listOf(mockClass) }
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body.contains(classId))
        assertTrue(body.contains("لغتي الجميلة"))
        assertTrue(body.contains("2025-2026"))
        assertTrue(body.contains("الفصل الثاني"))
    }

    @Test
    fun `GET classes tenant with zero classes receives 200 and empty array`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.TEACHER,
                mockTransactionRunner = { _, _ -> emptyList<AcademicClassDto>() }
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("[]", response.bodyAsText().trim())
    }

    @Test
    fun `GET classes strictly enforces tenant isolation from TenantContext`() = testApplication {
        val tenantA = UUID.randomUUID()
        val tenantB = UUID.randomUUID()
        var queriedTenantId: UUID? = null

        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.TEACHER,
                mockTransactionRunner = { ctx, _ ->
                    queriedTenantId = ctx.orgId
                    if (ctx.orgId == tenantA) {
                        listOf(AcademicClassDto("cls_a", "فصل أ"))
                    } else {
                        listOf(AcademicClassDto("cls_b", "فصل ب"))
                    }
                }
            )
        }

        val responseA = client.get("/api/v1/classes") {
            header("X-Tenant-ID", tenantA.toString())
        }
        assertEquals(HttpStatusCode.OK, responseA.status)
        assertEquals(tenantA, queriedTenantId, "Repository must be called strictly with authenticated tenantA")
        assertTrue(responseA.bodyAsText().contains("cls_a"))
        assertFalse(responseA.bodyAsText().contains("cls_b"))

        val responseB = client.get("/api/v1/classes") {
            header("X-Tenant-ID", tenantB.toString())
        }
        assertEquals(HttpStatusCode.OK, responseB.status)
        assertEquals(tenantB, queriedTenantId, "Repository must be called strictly with authenticated tenantB")
        assertTrue(responseB.bodyAsText().contains("cls_b"))
        assertFalse(responseB.bodyAsText().contains("cls_a"))
    }

    @Test
    fun `GET classes database failure returns safe 500 without leaking internals`() = testApplication {
        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.TEACHER,
                mockTransactionRunner = { _, _ ->
                    throw SQLException("FATAL: connection pool exhausted at postgresql://10.0.0.1:5432")
                }
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }

        assertEquals(HttpStatusCode.InternalServerError, response.status)
        val body = response.bodyAsText()
        assertFalse(body.contains("postgresql"), "Must never leak database internals or SQL stack traces")
        assertFalse(body.contains("SQLException"))
        assertTrue(body.contains("Internal server error retrieving classes"))
    }

    @Test
    fun `existing GET gradebook route remains intact and functioning`() = testApplication {
        val classId = UUID.randomUUID()
        val expectedGradebook = ClassGradebookDto(
            classId = classId.toString(),
            students = emptyList(),
            assessments = emptyList(),
            scores = emptyList()
        )

        application {
            testClassesModule(
                mockSubject = UUID.randomUUID().toString(),
                mockRole = EnterpriseRole.TEACHER,
                mockTransactionRunner = { _, _ ->
                    GetClassGradebookResult.Success(expectedGradebook)
                }
            )
        }

        val response = client.get("/api/v1/classes/$classId/gradebook") {
            header("X-Tenant-ID", UUID.randomUUID().toString())
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains(classId.toString()))
    }

    @Test
    fun `GET classes with TEACHER role invokes getClassesForTeacher using tenantContext orgId and userId`() = testApplication {
        val teacherUserId = UUID.randomUUID()
        val tenantId = UUID.randomUUID()
        var capturedTenantId: UUID? = null
        var capturedTeacherId: UUID? = null

        val customRepo = object : AcademicClassRepository() {
            override fun getClassesForTeacher(conn: Connection, tenantId: UUID, teacherId: UUID): List<AcademicClassDto> {
                capturedTenantId = tenantId
                capturedTeacherId = teacherId
                return listOf(
                    AcademicClassDto(
                        id = "cls-assigned-1",
                        name = "رياضيات",
                        academicYear = "2025-2026",
                        term = "الفصل الأول"
                    )
                )
            }

            override fun getClasses(conn: Connection, tenantId: UUID): List<AcademicClassDto> {
                throw AssertionError("Admin getClasses should NEVER be called for TEACHER role")
            }
        }

        application {
            testClassesModule(
                mockSubject = teacherUserId.toString(),
                mockRole = EnterpriseRole.TEACHER,
                mockRepository = customRepo,
                mockTransactionRunner = { ctx, block ->
                    val mockConn = java.lang.reflect.Proxy.newProxyInstance(
                        Connection::class.java.classLoader,
                        arrayOf(Connection::class.java)
                    ) { _, _, _ -> null } as Connection
                    block(mockConn)
                }
            )
        }

        // Include untrusted query parameters to ensure they are ignored
        val response = client.get("/api/v1/classes?teacherId=${UUID.randomUUID()}&organizationId=${UUID.randomUUID()}") {
            header("X-Tenant-ID", tenantId.toString())
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(tenantId, capturedTenantId, "Must use tenantId from TenantContext, not query param")
        assertEquals(teacherUserId, capturedTeacherId, "Must use userId from TenantContext, not query param")
        val body = response.bodyAsText()
        assertTrue(body.contains("cls-assigned-1"))
        assertTrue(body.contains("رياضيات"))
    }

    @Test
    fun `GET classes with TEACHER role having no assignments returns 200 OK and empty array`() = testApplication {
        val teacherUserId = UUID.randomUUID()
        val tenantId = UUID.randomUUID()

        val customRepo = object : AcademicClassRepository() {
            override fun getClassesForTeacher(conn: Connection, tenantId: UUID, teacherId: UUID): List<AcademicClassDto> {
                return emptyList()
            }
        }

        application {
            testClassesModule(
                mockSubject = teacherUserId.toString(),
                mockRole = EnterpriseRole.TEACHER,
                mockRepository = customRepo,
                mockTransactionRunner = { ctx, block ->
                    val mockConn = java.lang.reflect.Proxy.newProxyInstance(
                        Connection::class.java.classLoader,
                        arrayOf(Connection::class.java)
                    ) { _, _, _ -> null } as Connection
                    block(mockConn)
                }
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", tenantId.toString())
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("[]", response.bodyAsText().trim())
    }

    @Test
    fun `GET classes with ORG_ADMIN role invokes getClasses using tenantContext orgId`() = testApplication {
        val adminUserId = UUID.randomUUID()
        val tenantId = UUID.randomUUID()
        var capturedTenantId: UUID? = null

        val customRepo = object : AcademicClassRepository() {
            override fun getClasses(conn: Connection, tenantId: UUID): List<AcademicClassDto> {
                capturedTenantId = tenantId
                return listOf(AcademicClassDto(id = "cls-admin-1", name = "كل الفصول"))
            }

            override fun getClassesForTeacher(conn: Connection, tenantId: UUID, teacherId: UUID): List<AcademicClassDto> {
                throw AssertionError("getClassesForTeacher should NOT be called for ORG_ADMIN role")
            }
        }

        application {
            testClassesModule(
                mockSubject = adminUserId.toString(),
                mockRole = EnterpriseRole.ORG_ADMIN,
                mockRepository = customRepo,
                mockTransactionRunner = { ctx, block ->
                    val mockConn = java.lang.reflect.Proxy.newProxyInstance(
                        Connection::class.java.classLoader,
                        arrayOf(Connection::class.java)
                    ) { _, _, _ -> null } as Connection
                    block(mockConn)
                }
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", tenantId.toString())
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(tenantId, capturedTenantId)
        assertTrue(response.bodyAsText().contains("cls-admin-1"))
    }

    @Test
    fun `GET classes with PRINCIPAL role invokes getClasses using tenantContext orgId`() = testApplication {
        val principalUserId = UUID.randomUUID()
        val tenantId = UUID.randomUUID()
        var capturedTenantId: UUID? = null

        val customRepo = object : AcademicClassRepository() {
            override fun getClasses(conn: Connection, tenantId: UUID): List<AcademicClassDto> {
                capturedTenantId = tenantId
                return listOf(AcademicClassDto(id = "cls-principal-1", name = "فصول المدرسة"))
            }

            override fun getClassesForTeacher(conn: Connection, tenantId: UUID, teacherId: UUID): List<AcademicClassDto> {
                throw AssertionError("getClassesForTeacher should NOT be called for PRINCIPAL role")
            }
        }

        application {
            testClassesModule(
                mockSubject = principalUserId.toString(),
                mockRole = EnterpriseRole.PRINCIPAL,
                mockRepository = customRepo,
                mockTransactionRunner = { ctx, block ->
                    val mockConn = java.lang.reflect.Proxy.newProxyInstance(
                        Connection::class.java.classLoader,
                        arrayOf(Connection::class.java)
                    ) { _, _, _ -> null } as Connection
                    block(mockConn)
                }
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", tenantId.toString())
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(tenantId, capturedTenantId)
        assertTrue(response.bodyAsText().contains("cls-principal-1"))
    }

    @Test
    fun `GET classes with VICE_PRINCIPAL role invokes getClasses using tenantContext orgId`() = testApplication {
        val vpUserId = UUID.randomUUID()
        val tenantId = UUID.randomUUID()
        var capturedTenantId: UUID? = null

        val customRepo = object : AcademicClassRepository() {
            override fun getClasses(conn: Connection, tenantId: UUID): List<AcademicClassDto> {
                capturedTenantId = tenantId
                return listOf(AcademicClassDto(id = "cls-vp-1", name = "فصول الوكيل"))
            }

            override fun getClassesForTeacher(conn: Connection, tenantId: UUID, teacherId: UUID): List<AcademicClassDto> {
                throw AssertionError("getClassesForTeacher should NOT be called for VICE_PRINCIPAL role")
            }
        }

        application {
            testClassesModule(
                mockSubject = vpUserId.toString(),
                mockRole = EnterpriseRole.VICE_PRINCIPAL,
                mockRepository = customRepo,
                mockTransactionRunner = { ctx, block ->
                    val mockConn = java.lang.reflect.Proxy.newProxyInstance(
                        Connection::class.java.classLoader,
                        arrayOf(Connection::class.java)
                    ) { _, _, _ -> null } as Connection
                    block(mockConn)
                }
            )
        }

        val response = client.get("/api/v1/classes") {
            header("X-Tenant-ID", tenantId.toString())
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(tenantId, capturedTenantId)
        assertTrue(response.bodyAsText().contains("cls-vp-1"))
    }
}
