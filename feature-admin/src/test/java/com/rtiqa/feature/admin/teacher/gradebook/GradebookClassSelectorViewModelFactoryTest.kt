package com.rtiqa.feature.admin.teacher.gradebook

import androidx.lifecycle.ViewModel
import com.rtiqa.core.domain.model.AcademicClass
import com.rtiqa.core.domain.repository.AcademicClassRepository
import com.rtiqa.core.domain.result.RtiqaResult
import com.rtiqa.core.domain.usecase.GetAcademicClassesUseCase
import org.junit.Assert.assertNotNull
import org.junit.Test

class GradebookClassSelectorViewModelFactoryTest {

    private class UnknownViewModel : ViewModel()

    private val fakeRepo = object : AcademicClassRepository {
        override suspend fun getAcademicClasses(): RtiqaResult<List<AcademicClass>> {
            return RtiqaResult.Success(emptyList())
        }
    }

    @Test
    fun factory_createsGradebookClassSelectorViewModel_withInjectedUseCase() {
        val useCase = GetAcademicClassesUseCase(fakeRepo)
        val factory = GradebookClassSelectorViewModelFactory(
            getAcademicClassesUseCase = useCase
        )

        // 9. Selector factory injects real use case
        val viewModel = factory.create(GradebookClassSelectorViewModel::class.java)
        assertNotNull("Factory should create ViewModel instance", viewModel)
    }

    @Test(expected = IllegalArgumentException::class)
    fun factory_throwsOnUnknownViewModelClass() {
        val useCase = GetAcademicClassesUseCase(fakeRepo)
        val factory = GradebookClassSelectorViewModelFactory(useCase)

        factory.create(UnknownViewModel::class.java)
    }
}
