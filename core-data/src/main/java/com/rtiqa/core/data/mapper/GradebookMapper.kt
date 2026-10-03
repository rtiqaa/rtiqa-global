package com.rtiqa.core.data.mapper

import com.rtiqa.core.domain.model.ClassGradebook
import com.rtiqa.core.domain.model.GradebookAssessment
import com.rtiqa.core.domain.model.GradebookScore
import com.rtiqa.core.domain.model.GradebookStudent
import com.rtiqa.core.network.api.ClassGradebookDto
import com.rtiqa.core.network.api.GradebookAssessmentDto
import com.rtiqa.core.network.api.GradebookScoreDto
import com.rtiqa.core.network.api.GradebookStudentDto

fun ClassGradebookDto.toDomain(): ClassGradebook = ClassGradebook(
    classId = classId,
    students = students.map { it.toDomain() },
    assessments = assessments.map { it.toDomain() },
    scores = scores.map { it.toDomain() }
)

fun GradebookStudentDto.toDomain(): GradebookStudent = GradebookStudent(
    studentId = studentId,
    displayName = displayName,
    studentNumber = studentNumber
)

fun GradebookAssessmentDto.toDomain(): GradebookAssessment = GradebookAssessment(
    assessmentId = assessmentId,
    title = title,
    maxScore = maxScore,
    weight = weight
)

fun GradebookScoreDto.toDomain(): GradebookScore = GradebookScore(
    studentId = studentId,
    assessmentId = assessmentId,
    score = score
)
