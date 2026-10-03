package com.rtiqa.core.domain.usecase

import com.rtiqa.core.domain.model.AcademicClass
import com.rtiqa.core.domain.repository.AcademicClassRepository
import com.rtiqa.core.domain.result.RtiqaResult

class GetAcademicClassesUseCase(
    private val repository: AcademicClassRepository
) {
    suspend operator fun invoke(): RtiqaResult<List<AcademicClass>> =
        repository.getAcademicClasses()
}
