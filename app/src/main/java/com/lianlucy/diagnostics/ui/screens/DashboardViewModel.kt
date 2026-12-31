package com.lianlucy.diagnostics.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lianlucy.diagnostics.core.model.DiagnosticCategory
import com.lianlucy.diagnostics.data.repository.DiagnosticsRepository
import com.lianlucy.diagnostics.data.repository.DiagnosticsResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val result: DiagnosticsResult = DiagnosticsResult.Loading,
    val selectedCategory: DiagnosticCategory? = null,
    val autoRefreshEnabled: Boolean = true,
)

class DashboardViewModel(
    private val repository: DiagnosticsRepository,
) : ViewModel() {
    private val selectedCategory = MutableStateFlow<DiagnosticCategory?>(null)
    private val autoRefreshEnabled = MutableStateFlow(true)
    private var pollingJob: Job? = null

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.state,
        selectedCategory,
        autoRefreshEnabled,
    ) { result, category, autoRefresh ->
        DashboardUiState(
            result = result,
            selectedCategory = category,
            autoRefreshEnabled = autoRefresh,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    init {
        startPolling()
    }

    fun selectCategory(category: DiagnosticCategory?) {
        selectedCategory.value = category
    }

    fun refreshNow() {
        viewModelScope.launch {
            repository.refresh()
        }
    }

    fun toggleAutoRefresh() {
        val next = !autoRefreshEnabled.value
        autoRefreshEnabled.value = next
        if (next) {
            startPolling()
        } else {
            pollingJob?.cancel()
            pollingJob = null
        }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (autoRefreshEnabled.value) {
                repository.refresh()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    override fun onCleared() {
        pollingJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val POLL_INTERVAL_MS = 3_000L

        fun factory(repository: DiagnosticsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(repository) as T
                }
            }
    }
}
