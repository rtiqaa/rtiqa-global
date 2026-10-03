package com.rtiqa.feature.admin.teacher.gradebook

import androidx.lifecycle.ViewModel
import com.rtiqa.core.domain.model.ClassGradebook
import com.rtiqa.core.domain.repository.GradebookRepository
import com.rtiqa.core.domain.result.RtiqaResult
import com.rtiqa.core.domain.usecase.GetClassGradebookUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AcademicGradebookViewModelFactoryTest {

    private class UnknownViewModel : ViewModel()

    private val fakeRepo = object : GradebookRepository {
        override suspend fun getClassGradebook(classId: String): RtiqaResult<ClassGradebook> {
            return RtiqaResult.Success(ClassGradebook(classId, emptyList(), emptyList(), emptyList()))
        }
    }

    @Test
    fun factory_createsAcademicGradebookViewModel_withInjectedUseCase() {
        val useCase = GetClassGradebookUseCase(fakeRepo)
        val factory = AcademicGradebookViewModelFactory(
            getClassGradebookUseCase = useCase,
            initialClassId = "cls_factory_test"
        )

        val viewModel = factory.create(AcademicGradebookViewModel::class.java)

        assertNotNull("Factory should create ViewModel instance", viewModel)
        assertEquals("cls_factory_test", viewModel.uiState.value.selectedClassId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun factory_throwsOnUnknownViewModelClass() {
        val useCase = GetClassGradebookUseCase(fakeRepo)
        val factory = AcademicGradebookViewModelFactory(useCase)

        factory.create(UnknownViewModel::class.java)
    }
}
