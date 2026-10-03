package com.rtiqa.feature.admin.teacher.gradebook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rtiqa.core.domain.result.RtiqaResult
import com.rtiqa.core.domain.usecase.GetAcademicClassesUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GradebookClassSelectorViewModel(
    private val getAcademicClassesUseCase: GetAcademicClassesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(GradebookClassSelectorUiState(isLoading = true))
    val uiState: StateFlow<GradebookClassSelectorUiState> = _uiState.asStateFlow()

    init {
        loadClasses()
    }

    fun refresh() {
        loadClasses()
    }

    private fun loadClasses() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                when (val result = getAcademicClassesUseCase()) {
                    is RtiqaResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                classes = result.data,
                                errorMessage = null
                            )
                        }
                    }
                    is RtiqaResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = result.error.message
                            )
                        }
                    }
                    is RtiqaResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "تعذر تحميل الصفوف الدراسية"
                    )
                }
            }
        }
    }
}
