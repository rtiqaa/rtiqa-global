package com.rtiqa.backend.gradebook

import java.sql.Connection
import java.sql.ResultSet
import java.util.UUID

open class AcademicClassRepository {

    open fun getClasses(
        conn: Connection,
        tenantId: UUID
    ): List<AcademicClassDto> {
        val sql = """
            SELECT
                id,
                name,
                academic_year,
                term
            FROM academic_classes
            WHERE organization_id = ?
            ORDER BY name ASC, id ASC
        """.trimIndent()

        return conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, tenantId)
            stmt.executeQuery().use { rs ->
                mapClasses(rs)
            }
        }
    }

    open fun getClassesForTeacher(
        conn: Connection,
        tenantId: UUID,
        teacherId: UUID
    ): List<AcademicClassDto> {
        val sql = """
            SELECT
                ac.id,
                ac.name,
                ac.academic_year,
                ac.term
            FROM academic_classes ac
            INNER JOIN class_teachers ct
                ON ct.class_id = ac.id
            WHERE ac.organization_id = ?
              AND ct.teacher_id = ?
            ORDER BY ac.name ASC, ac.id ASC
        """.trimIndent()

        return conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, tenantId)
            stmt.setObject(2, teacherId)
            stmt.executeQuery().use { rs ->
                mapClasses(rs)
            }
        }
    }

    open fun getTeacherClasses(
        conn: Connection,
        tenantId: UUID,
        teacherId: UUID
    ): List<AcademicClassDto> = getClassesForTeacher(conn, tenantId, teacherId)

    open fun isTeacherAssignedToClass(
        conn: Connection,
        tenantId: UUID,
        teacherId: UUID,
        classId: UUID
    ): Boolean {
        val sql = """
            SELECT EXISTS (
                SELECT 1
                FROM academic_classes ac
                INNER JOIN class_teachers ct
                    ON ct.class_id = ac.id
                WHERE ac.id = ?
                  AND ac.organization_id = ?
                  AND ct.teacher_id = ?
            )
        """.trimIndent()

        return conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, classId)
            stmt.setObject(2, tenantId)
            stmt.setObject(3, teacherId)
            stmt.executeQuery().use { rs ->
                if (rs.next()) {
                    rs.getBoolean(1)
                } else {
                    false
                }
            }
        }
    }

    private fun mapClasses(rs: ResultSet): List<AcademicClassDto> {
        val list = mutableListOf<AcademicClassDto>()
        while (rs.next()) {
            val id = rs.getObject("id")?.toString() ?: rs.getString("id")
            val name = rs.getString("name")
            val academicYear = rs.getString("academic_year")
            val term = rs.getString("term")
            list.add(
                AcademicClassDto(
                    id = id,
                    name = name,
                    academicYear = academicYear,
                    term = term
                )
            )
        }
        return list
    }
}

