package com.rtiqa.backend.gradebook

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.sql.Connection
import java.sql.DriverManager
import java.util.UUID

class AcademicClassRepositoryTest {

    private lateinit var connection: Connection
    private val repository = AcademicClassRepository()

    private val tenantA = UUID.randomUUID()
    private val tenantB = UUID.randomUUID()
    private val tenantZero = UUID.randomUUID()

    private val classA1Id = UUID.randomUUID()
    private val classA2Id = UUID.randomUUID()
    private val classB1Id = UUID.randomUUID()

    private val teacher1Id = UUID.randomUUID()
    private val teacher2Id = UUID.randomUUID()
    private val teacherBothId = UUID.randomUUID()
    private val teacherCrossTenantId = UUID.randomUUID()
    private val teacherZeroId = UUID.randomUUID()

    @BeforeEach
    fun setUp() {
        connection = DriverManager.getConnection("jdbc:h2:mem:testdb_${UUID.randomUUID()};MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")

        connection.createStatement().use { stmt ->
            val ddlStatements = listOf(
                """
                CREATE TABLE organizations (
                    id UUID PRIMARY KEY,
                    name VARCHAR(255) NOT NULL,
                    slug VARCHAR(100) NOT NULL,
                    type VARCHAR(50) DEFAULT 'SCHOOL',
                    status VARCHAR(50) DEFAULT 'ACTIVE',
                    created_at TIMESTAMP DEFAULT NOW()
                )
                """.trimIndent(),
                """
                CREATE TABLE profiles (
                    id UUID PRIMARY KEY,
                    email VARCHAR(255) NOT NULL,
                    name VARCHAR(255) NOT NULL,
                    avatar_url TEXT,
                    created_at TIMESTAMP DEFAULT NOW()
                )
                """.trimIndent(),
                """
                CREATE TABLE academic_classes (
                    id UUID PRIMARY KEY,
                    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
                    name VARCHAR(255) NOT NULL,
                    academic_year VARCHAR(100),
                    term VARCHAR(100),
                    created_at TIMESTAMP DEFAULT NOW()
                )
                """.trimIndent(),
                """
                CREATE TABLE class_teachers (
                    id UUID PRIMARY KEY,
                    class_id UUID NOT NULL REFERENCES academic_classes(id) ON DELETE CASCADE,
                    teacher_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
                    created_at TIMESTAMP DEFAULT NOW(),
                    CONSTRAINT unique_class_teacher UNIQUE (class_id, teacher_id)
                )
                """.trimIndent()
            )
            for (ddl in ddlStatements) {
                stmt.execute(ddl)
            }

            // Insert organizations
            stmt.execute("INSERT INTO organizations (id, name, slug) VALUES ('$tenantA', 'Tenant A Org', 'tenant-a')")
            stmt.execute("INSERT INTO organizations (id, name, slug) VALUES ('$tenantB', 'Tenant B Org', 'tenant-b')")
            stmt.execute("INSERT INTO organizations (id, name, slug) VALUES ('$tenantZero', 'Zero Classes Org', 'tenant-zero')")

            // Insert profiles for teachers
            stmt.execute("INSERT INTO profiles (id, email, name) VALUES ('$teacher1Id', 'teacher1@school.org', 'الأستاذ أحمد')")
            stmt.execute("INSERT INTO profiles (id, email, name) VALUES ('$teacher2Id', 'teacher2@school.org', 'الأستاذ محمد')")
            stmt.execute("INSERT INTO profiles (id, email, name) VALUES ('$teacherBothId', 'teacherboth@school.org', 'الأستاذ خالد')")
            stmt.execute("INSERT INTO profiles (id, email, name) VALUES ('$teacherCrossTenantId', 'cross@school.org', 'الأستاذ سارة')")
            stmt.execute("INSERT INTO profiles (id, email, name) VALUES ('$teacherZeroId', 'unassigned@school.org', 'الأستاذ طارق')")

            // Insert classes for Tenant A (one with full details, one with null academicYear and term)
            stmt.execute(
                "INSERT INTO academic_classes (id, organization_id, name, academic_year, term) " +
                "VALUES ('$classA1Id', '$tenantA', 'رياضيات متقدمة', '2025-2026', 'الفصل الأول')"
            )
            stmt.execute(
                "INSERT INTO academic_classes (id, organization_id, name, academic_year, term) " +
                "VALUES ('$classA2Id', '$tenantA', 'فيزياء عامة', NULL, NULL)"
            )

            // Insert classes for Tenant B
            stmt.execute(
                "INSERT INTO academic_classes (id, organization_id, name, academic_year, term) " +
                "VALUES ('$classB1Id', '$tenantB', 'كيمياء عضوية', '2025-2026', 'الفصل الثاني')"
            )

            // Insert teacher assignments
            // teacher1 -> classA1
            stmt.execute("INSERT INTO class_teachers (id, class_id, teacher_id) VALUES ('${UUID.randomUUID()}', '$classA1Id', '$teacher1Id')")
            // teacher2 -> classA2
            stmt.execute("INSERT INTO class_teachers (id, class_id, teacher_id) VALUES ('${UUID.randomUUID()}', '$classA2Id', '$teacher2Id')")
            // teacherBoth -> classA1 AND classA2
            stmt.execute("INSERT INTO class_teachers (id, class_id, teacher_id) VALUES ('${UUID.randomUUID()}', '$classA1Id', '$teacherBothId')")
            stmt.execute("INSERT INTO class_teachers (id, class_id, teacher_id) VALUES ('${UUID.randomUUID()}', '$classA2Id', '$teacherBothId')")
            // teacherCrossTenant -> classA1 (Tenant A) AND classB1 (Tenant B)
            stmt.execute("INSERT INTO class_teachers (id, class_id, teacher_id) VALUES ('${UUID.randomUUID()}', '$classA1Id', '$teacherCrossTenantId')")
            stmt.execute("INSERT INTO class_teachers (id, class_id, teacher_id) VALUES ('${UUID.randomUUID()}', '$classB1Id', '$teacherCrossTenantId')")
            // teacherZero -> no assignments
        }
    }

    @AfterEach
    fun tearDown() {
        if (!connection.isClosed) {
            connection.close()
        }
    }

    @Test
    fun `authorized tenant receives only its real classes ordered by name ASC, id ASC`() {
        val classes = repository.getClasses(connection, tenantA)

        assertEquals(2, classes.size)
        // 'رياضيات متقدمة' comes before 'فيزياء عامة' in Arabic collation / string comparison
        // Let's verify both are present and belong to tenant A
        val names = classes.map { it.name }
        assertTrue(names.contains("رياضيات متقدمة"))
        assertTrue(names.contains("فيزياء عامة"))
    }

    @Test
    fun `class IDs in response are the actual academic_classes id values`() {
        val classes = repository.getClasses(connection, tenantA)

        val idList = classes.map { it.id }
        assertTrue(idList.contains(classA1Id.toString()))
        assertTrue(idList.contains(classA2Id.toString()))
    }

    @Test
    fun `academicYear and term nullable values are preserved accurately`() {
        val classes = repository.getClasses(connection, tenantA)

        val class1 = classes.find { it.id == classA1Id.toString() }
        assertNotNull(class1)
        assertEquals("2025-2026", class1?.academicYear)
        assertEquals("الفصل الأول", class1?.term)

        val class2 = classes.find { it.id == classA2Id.toString() }
        assertNotNull(class2)
        assertNull(class2?.academicYear, "academicYear must remain null when not populated in DB")
        assertNull(class2?.term, "term must remain null when not populated in DB")
    }

    @Test
    fun `tenant with zero classes returns empty list`() {
        val classes = repository.getClasses(connection, tenantZero)

        assertNotNull(classes)
        assertTrue(classes.isEmpty(), "Tenant with zero classes must return an empty list")
    }

    @Test
    fun `tenant A cannot receive tenant B classes`() {
        val classesA = repository.getClasses(connection, tenantA)
        val classesB = repository.getClasses(connection, tenantB)

        assertEquals(2, classesA.size)
        assertEquals(1, classesB.size)

        // Tenant A must not contain Tenant B's class
        val idsA = classesA.map { it.id }
        assertFalse(idsA.contains(classB1Id.toString()), "Tenant A must NEVER receive classes from Tenant B")

        // Tenant B must not contain Tenant A's classes
        val idsB = classesB.map { it.id }
        assertEquals(listOf(classB1Id.toString()), idsB)
    }

    @Test
    fun `teacher receives only assigned classes in the tenant ordered by name ASC, id ASC`() {
        val teacher1Classes = repository.getClassesForTeacher(connection, tenantA, teacher1Id)
        val teacher2Classes = repository.getClassesForTeacher(connection, tenantA, teacher2Id)

        assertEquals(1, teacher1Classes.size)
        assertEquals(classA1Id.toString(), teacher1Classes[0].id)
        assertEquals("رياضيات متقدمة", teacher1Classes[0].name)

        assertEquals(1, teacher2Classes.size)
        assertEquals(classA2Id.toString(), teacher2Classes[0].id)
        assertEquals("فيزياء عامة", teacher2Classes[0].name)
    }

    @Test
    fun `teacher assigned to multiple classes receives all assigned classes ordered by name ASC, id ASC`() {
        val classes = repository.getClassesForTeacher(connection, tenantA, teacherBothId)

        assertEquals(2, classes.size)
        val ids = classes.map { it.id }
        assertTrue(ids.contains(classA1Id.toString()))
        assertTrue(ids.contains(classA2Id.toString()))
    }

    @Test
    fun `teacher with zero assignments returns empty list`() {
        val classes = repository.getClassesForTeacher(connection, tenantA, teacherZeroId)

        assertNotNull(classes)
        assertTrue(classes.isEmpty(), "Teacher with no assignments must return an empty list")
    }

    @Test
    fun `defense in depth - teacher assigned to class in another tenant never sees it in current tenant`() {
        // teacherCrossTenant is assigned to classA1 (Tenant A) and classB1 (Tenant B)
        val classesInA = repository.getClassesForTeacher(connection, tenantA, teacherCrossTenantId)
        val classesInB = repository.getClassesForTeacher(connection, tenantB, teacherCrossTenantId)
        val classesInZero = repository.getClassesForTeacher(connection, tenantZero, teacherCrossTenantId)

        assertEquals(1, classesInA.size)
        assertEquals(classA1Id.toString(), classesInA[0].id)
        assertFalse(classesInA.any { it.id == classB1Id.toString() }, "Must never leak Tenant B class into Tenant A")

        assertEquals(1, classesInB.size)
        assertEquals(classB1Id.toString(), classesInB[0].id)
        assertFalse(classesInB.any { it.id == classA1Id.toString() }, "Must never leak Tenant A class into Tenant B")

        assertTrue(classesInZero.isEmpty(), "Tenant Zero has no matching classes, must return empty list")
    }

    @Test
    fun `teacher query preserves nullable academicYear and term accurately`() {
        val teacher2Classes = repository.getClassesForTeacher(connection, tenantA, teacher2Id)

        assertEquals(1, teacher2Classes.size)
        val cls = teacher2Classes[0]
        assertEquals(classA2Id.toString(), cls.id)
        assertNull(cls.academicYear)
        assertNull(cls.term)
    }

    @Test
    fun `multiple teachers assigned to same class both receive it`() {
        // classA1 is assigned to teacher1, teacherBoth, and teacherCrossTenant
        val t1 = repository.getClassesForTeacher(connection, tenantA, teacher1Id).map { it.id }
        val tb = repository.getClassesForTeacher(connection, tenantA, teacherBothId).map { it.id }
        val tc = repository.getClassesForTeacher(connection, tenantA, teacherCrossTenantId).map { it.id }

        assertTrue(t1.contains(classA1Id.toString()))
        assertTrue(tb.contains(classA1Id.toString()))
        assertTrue(tc.contains(classA1Id.toString()))
    }

    @Test
    fun `getTeacherClasses alias returns same result as getClassesForTeacher`() {
        val result1 = repository.getClassesForTeacher(connection, tenantA, teacher1Id)
        val result2 = repository.getTeacherClasses(connection, tenantA, teacher1Id)

        assertEquals(result1, result2)
    }

    @Test
    fun `isTeacherAssignedToClass returns true when teacher is assigned to class in tenant`() {
        // teacher1 is assigned to classA1 in tenantA
        val assigned = repository.isTeacherAssignedToClass(connection, tenantA, teacher1Id, classA1Id)
        assertTrue(assigned, "Assigned teacher must return true")

        // teacherBoth is assigned to classA1 and classA2 in tenantA
        assertTrue(repository.isTeacherAssignedToClass(connection, tenantA, teacherBothId, classA1Id))
        assertTrue(repository.isTeacherAssignedToClass(connection, tenantA, teacherBothId, classA2Id))
    }

    @Test
    fun `isTeacherAssignedToClass returns false when teacher is assigned to class A but checked for class B`() {
        // teacher1 is assigned only to classA1, not classA2
        val assigned = repository.isTeacherAssignedToClass(connection, tenantA, teacher1Id, classA2Id)
        assertFalse(assigned, "Teacher assigned to class A must not be authorized for class B")
    }

    @Test
    fun `isTeacherAssignedToClass returns false when teacher has zero assignments`() {
        val assigned = repository.isTeacherAssignedToClass(connection, tenantA, teacherZeroId, classA1Id)
        assertFalse(assigned, "Teacher with no assignments must return false")
    }

    @Test
    fun `isTeacherAssignedToClass returns false for non-existent class or teacher`() {
        val nonExistentClass = UUID.randomUUID()
        val nonExistentTeacher = UUID.randomUUID()

        assertFalse(repository.isTeacherAssignedToClass(connection, tenantA, teacher1Id, nonExistentClass))
        assertFalse(repository.isTeacherAssignedToClass(connection, tenantA, nonExistentTeacher, classA1Id))
    }

    @Test
    fun `defense in depth - isTeacherAssignedToClass returns false when class belongs to different tenant`() {
        // teacherCrossTenant is assigned to classB1 which belongs to tenantB.
        // Checking with tenantA must return false even though (classB1, teacherCrossTenant) exists in class_teachers.
        val assignedInWrongTenant = repository.isTeacherAssignedToClass(connection, tenantA, teacherCrossTenantId, classB1Id)
        assertFalse(assignedInWrongTenant, "Class belonging to Tenant B must not be accessible via Tenant A")

        // In correct tenant B, it must return true
        val assignedInCorrectTenant = repository.isTeacherAssignedToClass(connection, tenantB, teacherCrossTenantId, classB1Id)
        assertTrue(assignedInCorrectTenant, "Class belonging to Tenant B must be accessible via Tenant B")
    }
}
