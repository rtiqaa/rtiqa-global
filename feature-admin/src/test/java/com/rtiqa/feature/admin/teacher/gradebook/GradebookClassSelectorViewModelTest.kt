package com.rtiqa.feature.admin.teacher.gradebook

import com.rtiqa.core.domain.error.RtiqaError
import com.rtiqa.core.domain.model.AcademicClass
import com.rtiqa.core.domain.repository.AcademicClassRepository
import com.rtiqa.core.domain.result.RtiqaResult
import com.rtiqa.core.domain.usecase.GetAcademicClassesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class GradebookClassSelectorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAcademicClassRepository : AcademicClassRepository {
        var callCount = 0
        var resultToReturn: RtiqaResult<List<AcademicClass>> = RtiqaResult.Success(emptyList())

        override suspend fun getAcademicClasses(): RtiqaResult<List<AcademicClass>> {
            callCount++
            return resultToReturn
        }
    }

    private lateinit var fakeRepo: FakeAcademicClassRepository
    private lateinit var useCase: GetAcademicClassesUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepo = FakeAcademicClassRepository()
        useCase = GetAcademicClassesUseCase(fakeRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialLoad_callsGetAcademicClassesUseCase_andExposesRealClassesUnchanged() = runTest {
        val realClasses = listOf(
            AcademicClass(
                id = "c_math_101",
                name = "الصف الأول ثانوي - أ",
                academicYear = "1446-1447",
                term = "الفصل الدراسي الأول"
            ),
            AcademicClass(
                id = "c_science_202",
                name = "الصف الثاني ثانوي - ب",
                academicYear = null,
                term = null
            )
        )
        fakeRepo.resultToReturn = RtiqaResult.Success(realClasses)

        val viewModel = GradebookClassSelectorViewModel(useCase)

        // Initially loading
        assertTrue(viewModel.uiState.value.isLoading)

        advanceUntilIdle()

        // 1. Initial load calls GetAcademicClassesUseCase
        assertEquals(1, fakeRepo.callCount)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.errorMessage)

        // 2. Real classes appear unchanged
        val classes = viewModel.uiState.value.classes
        assertEquals(2, classes.size)

        // 3. Exact server id is preserved
        assertEquals("c_math_101", classes[0].id)
        assertEquals("الصف الأول ثانوي - أ", classes[0].name)
        // 5. Populated academicYear and term are preserved
        assertEquals("1446-1447", classes[0].academicYear)
        assertEquals("الفصل الدراسي الأول", classes[0].term)

        assertEquals("c_science_202", classes[1].id)
        assertEquals("الصف الثاني ثانوي - ب", classes[1].name)
        // 4. Nullable academicYear remains null
        assertNull(classes[1].academicYear)
        // 5. Nullable term remains null
        assertNull(classes[1].term)
    }

    @Test
    fun successWithEmptyList_producesLegitimateEmptyState() = runTest {
        fakeRepo.resultToReturn = RtiqaResult.Success(emptyList())

        val viewModel = GradebookClassSelectorViewModel(useCase)
        advanceUntilIdle()

        // 6. Success [] produces legitimate empty state
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.classes.isEmpty())
    }

    @Test
    fun error_producesErrorStateWithoutFakeClasses() = runTest {
        fakeRepo.resultToReturn = RtiqaResult.Error(
            RtiqaError.NetworkError("فشل الاتصال بالخادم", statusCode = 500)
        )

        val viewModel = GradebookClassSelectorViewModel(useCase)
        advanceUntilIdle()

        // 7. Error produces error state without fake classes
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("فشل الاتصال بالخادم", viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.classes.isEmpty())
    }

    @Test
    fun refresh_reloadsClassesFromUseCase() = runTest {
        fakeRepo.resultToReturn = RtiqaResult.Success(emptyList())

        val viewModel = GradebookClassSelectorViewModel(useCase)
        advanceUntilIdle()
        assertEquals(1, fakeRepo.callCount)

        // Update returned result and refresh
        val updatedClasses = listOf(
            AcademicClass(
                id = "c_refreshed_303",
                name = "الصف الثالث ثانوي",
                academicYear = "1447",
                term = "Term 2"
            )
        )
        fakeRepo.resultToReturn = RtiqaResult.Success(updatedClasses)

        viewModel.refresh()
        assertTrue(viewModel.uiState.value.isLoading)
        advanceUntilIdle()

        // 8. Refresh reloads
        assertEquals(2, fakeRepo.callCount)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(1, viewModel.uiState.value.classes.size)
        assertEquals("c_refreshed_303", viewModel.uiState.value.classes[0].id)
    }

    @Test
    fun defaultUiState_hasNoDefaultClassSelection() {
        val defaultState = GradebookClassSelectorUiState()
        // 11. No default class selection exists
        assertFalse(defaultState.isLoading)
        assertTrue(defaultState.classes.isEmpty())
        assertNull(defaultState.errorMessage)
    }
}
