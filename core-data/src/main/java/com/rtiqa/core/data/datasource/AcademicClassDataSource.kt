package com.rtiqa.core.data.datasource

import com.rtiqa.core.domain.model.AcademicClass

interface AcademicClassDataSource {
    suspend fun getAcademicClasses(): List<AcademicClass>
}
