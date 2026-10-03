package com.rtiqa.feature.admin.teacher.gradebook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.rtiqa.core.domain.usecase.GetClassGradebookUseCase

/**
 * Factory for creating [AcademicGradebookViewModel] with injected [GetClassGradebookUseCase].
 */
class AcademicGradebookViewModelFactory(
    private val getClassGradebookUseCase: GetClassGradebookUseCase,
    private val initialClassId: String? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AcademicGradebookViewModel::class.java)) {
            return AcademicGradebookViewModel(
                getClassGradebookUseCase = getClassGradebookUseCase,
                initialClassId = initialClassId
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class ${modelClass.name}")
    }
}
