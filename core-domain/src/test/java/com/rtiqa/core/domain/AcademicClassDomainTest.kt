package com.rtiqa.core.domain

import com.rtiqa.core.domain.di.DomainUseCasesContainer
import com.rtiqa.core.domain.error.RtiqaError
import com.rtiqa.core.domain.model.AcademicClass
import com.rtiqa.core.domain.repository.AcademicClassRepository
import com.rtiqa.core.domain.repository.AiRepositoryContract
import com.rtiqa.core.domain.repository.AuthRepositoryContract
import com.rtiqa.core.domain.repository.CourseRepositoryContract
import com.rtiqa.core.domain.repository.DownloadManagerContract
import com.rtiqa.core.domain.repository.GradebookRepository
import com.rtiqa.core.domain.repository.OfflineSyncContract
import com.rtiqa.core.domain.repository.QuizRepositoryContract
import com.rtiqa.core.domain.repository.UserRepositoryContract
import com.rtiqa.core.domain.result.RtiqaResult
import com.rtiqa.core.domain.usecase.GetAcademicClassesUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class AcademicClassDomainTest {

    @Test
    fun academicClass_modelPreservesAllFieldsAndNullables() {
        val classWithNulls = AcademicClass(
            id = "c_math_101",
            name = "رياضيات 1",
            academicYear = null,
            term = null
        )
        assertEquals("c_math_101", classWithNulls.id)
        assertEquals("رياضيات 1", classWithNulls.name)
        assertNull(classWithNulls.academicYear)
        assertNull(classWithNulls.term)

        val classWithPopulated = AcademicClass(
            id = "c_physics_201",
            name = "فيزياء 2",
            academicYear = "1446-1447",
            term = "الفصل الثاني"
        )
        assertEquals("c_physics_201", classWithPopulated.id)
        assertEquals("فيزياء 2", classWithPopulated.name)
        assertEquals("1446-1447", classWithPopulated.academicYear)
        assertEquals("الفصل الثاني", classWithPopulated.term)
    }

    @Test
    fun getAcademicClassesUseCase_delegatesToRepository_onSuccess() = runTest {
        val expectedList = listOf(
            AcademicClass(
                id = "real_cls_001",
                name = "كيمياء 1",
                academicYear = "1447",
                term = "Term 1"
            )
        )
        var callCount = 0
        val fakeRepo = object : AcademicClassRepository {
            override suspend fun getAcademicClasses(): RtiqaResult<List<AcademicClass>> {
                callCount++
                return RtiqaResult.Success(expectedList)
            }
        }

        val useCase = GetAcademicClassesUseCase(fakeRepo)
        val result = useCase()

        assertEquals(1, callCount)
        assertTrue(result is RtiqaResult.Success)
        val data = (result as RtiqaResult.Success).data
        assertEquals(expectedList, data)
        assertEquals("real_cls_001", data[0].id)
    }

    @Test
    fun getAcademicClassesUseCase_delegatesToRepository_onError() = runTest {
        val expectedError = RtiqaError.NetworkError("Failed to fetch classes")
        val fakeRepo = object : AcademicClassRepository {
            override suspend fun getAcademicClasses(): RtiqaResult<List<AcademicClass>> {
                return RtiqaResult.Error(expectedError)
            }
        }

        val useCase = GetAcademicClassesUseCase(fakeRepo)
        val result = useCase()

        assertTrue(result is RtiqaResult.Error)
        assertEquals(expectedError, (result as RtiqaResult.Error).error)
    }

    private inline fun <reified T : Any> createDummyProxy(): T {
        return Proxy.newProxyInstance(
            T::class.java.classLoader,
            arrayOf(T::class.java)
        ) { _, _, _ -> null } as T
    }

    @Test
    fun domainUseCasesContainer_exposesRealGetAcademicClassesUseCase() {
        val fakeAcademicClassRepo = object : AcademicClassRepository {
            override suspend fun getAcademicClasses(): RtiqaResult<List<AcademicClass>> {
                return RtiqaResult.Success(emptyList())
            }
        }

        val container = DomainUseCasesContainer(
            authRepository = createDummyProxy<AuthRepositoryContract>(),
            courseRepository = createDummyProxy<CourseRepositoryContract>(),
            userRepository = createDummyProxy<UserRepositoryContract>(),
            quizRepository = createDummyProxy<QuizRepositoryContract>(),
            aiRepository = createDummyProxy<AiRepositoryContract>(),
            downloadManager = createDummyProxy<DownloadManagerContract>(),
            offlineSync = createDummyProxy<OfflineSyncContract>(),
            gradebookRepository = createDummyProxy<GradebookRepository>(),
            academicClassRepository = fakeAcademicClassRepo
        )

        assertNotNull(container.getAcademicClassesUseCase)
        assertTrue(container.getAcademicClassesUseCase is GetAcademicClassesUseCase)
    }

    @Test
    fun modelBoundary_academicClassIsNotSchoolClass() {
        // Confirms no type relationship or mixing between canonical AcademicClass and legacy SchoolClass
        val academicClass = AcademicClass(
            id = "canonical-uuid",
            name = "Canonical Class",
            academicYear = null,
            term = null
        )
        // Check that AcademicClass is distinct and not an instance of com.rtiqa.core.domain.model.SchoolClass
        assertFalse(academicClass as Any is com.rtiqa.core.domain.model.SchoolClass)
    }

    private fun assertFalse(condition: Boolean) {
        org.junit.Assert.assertFalse(condition)
    }
}
