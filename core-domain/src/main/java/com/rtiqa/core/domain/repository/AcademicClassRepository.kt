package com.rtiqa.core.domain.repository

import com.rtiqa.core.domain.model.AcademicClass
import com.rtiqa.core.domain.result.RtiqaResult

interface AcademicClassRepository {
    suspend fun getAcademicClasses(): RtiqaResult<List<AcademicClass>>
}
