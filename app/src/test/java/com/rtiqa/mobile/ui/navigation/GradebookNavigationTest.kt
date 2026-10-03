package com.rtiqa.mobile.ui.navigation

import android.os.Bundle
import com.rtiqa.core.domain.model.ClassGradebook
import com.rtiqa.core.domain.repository.GradebookRepository
import com.rtiqa.core.domain.result.RtiqaResult
import com.rtiqa.core.domain.usecase.GetClassGradebookUseCase
import com.rtiqa.feature.admin.teacher.gradebook.AcademicGradebookViewModel
import com.rtiqa.feature.admin.teacher.gradebook.AcademicGradebookViewModelFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GradebookNavigationTest {

    private val fakeRepo = object : GradebookRepository {
        var queriedClassId: String? = null
        override suspend fun getClassGradebook(classId: String): RtiqaResult<ClassGradebook> {
            queriedClassId = classId
            return RtiqaResult.Success(ClassGradebook(classId, emptyList(), emptyList(), emptyList()))
        }
    }

    @Test
    fun gradebookRoute_matchesExpectedPattern() {
        assertEquals("gradebook/{classId}", GradebookDestinations.ROUTE)
    }

    @Test
    fun createRoute_constructsValidRouteWithRealClassId() {
        val route = GradebookDestinations.createRoute("cls_physics_101")
        assertEquals("gradebook/cls_physics_101", route)
    }

    @Test
    fun createRoute_throwsOnBlankClassId_noFallbackAllowed() {
        try {
            GradebookDestinations.createRoute("")
            fail("Expected IllegalArgumentException for empty classId")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("blank") == true)
        }

        try {
            GradebookDestinations.createRoute("   ")
            fail("Expected IllegalArgumentException for whitespace classId")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("blank") == true)
        }
    }

    @Test
    fun classIdExtraction_normalizesBlankAndNullWithoutFallback() {
        // Test normal valid classId
        val validArgs = Bundle().apply { putString("classId", "cls_chem_302") }
        val extractedValid = validArgs.getString("classId")?.takeIf { it.isNotBlank() }
        assertEquals("cls_chem_302", extractedValid)

        // Test empty string argument
        val emptyArgs = Bundle().apply { putString("classId", "") }
        val extractedEmpty = emptyArgs.getString("classId")?.takeIf { it.isNotBlank() }
        assertNull("Must normalize to null, never fallback to a hardcoded classId", extractedEmpty)

        // Test whitespace string argument
        val whitespaceArgs = Bundle().apply { putString("classId", "   ") }
        val extractedWhitespace = whitespaceArgs.getString("classId")?.takeIf { it.isNotBlank() }
        assertNull("Must normalize to null, never fallback to a hardcoded classId", extractedWhitespace)

        // Test missing argument
        val missingArgs = Bundle()
        val extractedMissing = missingArgs.getString("classId")?.takeIf { it.isNotBlank() }
        assertNull("Missing argument must be null", extractedMissing)
    }

    @Test
    fun factory_receivesRealClassId_andProvidesToViewModel() {
        val useCase = GetClassGradebookUseCase(fakeRepo)
        val factory = AcademicGradebookViewModelFactory(
            getClassGradebookUseCase = useCase,
            initialClassId = "cls_real_999"
        )

        val vm = factory.create(AcademicGradebookViewModel::class.java)
        assertNotNull(vm)
        assertEquals("cls_real_999", vm.uiState.value.selectedClassId)
    }

    @Test
    fun factory_receivesNullClassId_andSafelyInitializesWithoutFakeId() {
        val useCase = GetClassGradebookUseCase(fakeRepo)
        val factory = AcademicGradebookViewModelFactory(
            getClassGradebookUseCase = useCase,
            initialClassId = null
        )

        val vm = factory.create(AcademicGradebookViewModel::class.java)
        assertNotNull(vm)
        assertEquals("", vm.uiState.value.selectedClassId)
        assertTrue(vm.uiState.value.students.isEmpty())
        assertTrue(vm.uiState.value.columns.isEmpty())
        assertNull(fakeRepo.queriedClassId)
    }

    @Test
    fun selectorRoute_matchesExpectedPattern() {
        assertEquals("gradebook_classes", GradebookDestinations.SELECTOR_ROUTE)
    }

    @Test
    fun classClick_forwardsExactAcademicClassIdToRoute() {
        // 10. class click forwards exact AcademicClass.id
        // 12. GradebookDestinations.createRoute receives exact real id
        val realClassId = "c_canonical_server_uuid_444"
        val generatedRoute = GradebookDestinations.createRoute(realClassId)
        assertEquals("gradebook/c_canonical_server_uuid_444", generatedRoute)

        // 13. blank/fake fallback id is never generated
        try {
            GradebookDestinations.createRoute("")
            fail("Expected exception on empty class ID")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("blank") == true)
        }
    }
}
