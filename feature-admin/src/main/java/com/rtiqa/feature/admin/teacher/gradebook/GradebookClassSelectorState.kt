package com.rtiqa.feature.admin.teacher.gradebook

import com.rtiqa.core.domain.model.AcademicClass

data class GradebookClassSelectorUiState(
    val isLoading: Boolean = false,
    val classes: List<AcademicClass> = emptyList(),
    val errorMessage: String? = null
)
