package com.rtiqa.core.data.mapper

import com.rtiqa.core.domain.model.AcademicClass
import com.rtiqa.core.network.api.AcademicClassDto

fun AcademicClassDto.toDomain(): AcademicClass = AcademicClass(
    id = id,
    name = name,
    academicYear = academicYear,
    term = term
)
