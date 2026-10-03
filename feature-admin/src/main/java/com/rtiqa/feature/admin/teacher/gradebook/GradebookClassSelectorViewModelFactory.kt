package com.rtiqa.feature.admin.teacher.gradebook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.rtiqa.core.domain.usecase.GetAcademicClassesUseCase

/**
 * Factory for creating [GradebookClassSelectorViewModel] with injected [GetAcademicClassesUseCase].
 */
class GradebookClassSelectorViewModelFactory(
    private val getAcademicClassesUseCase: GetAcademicClassesUseCase
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GradebookClassSelectorViewModel::class.java)) {
            return GradebookClassSelectorViewModel(
                getAcademicClassesUseCase = getAcademicClassesUseCase
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class ${modelClass.name}")
    }
}
