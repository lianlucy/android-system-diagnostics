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
    val isForegroundActive: Boolean = false,
) {
    val isPollingActive: Boolean get() = autoRefreshEnabled && isForegroundActive
}

class DashboardViewModel(
    private val repository: DiagnosticsRepository,
    private val pollIntervalMs: Long = POLL_INTERVAL_MS,
) : ViewModel() {
    private val selectedCategory = MutableStateFlow<DiagnosticCategory?>(null)
    private val autoRefreshEnabled = MutableStateFlow(true)
    private val isForegroundActive = MutableStateFlow(false)
    private var pollingJob: Job? = null

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.state,
        selectedCategory,
        autoRefreshEnabled,
        isForegroundActive,
    ) { result, category, autoRefresh, foreground ->
        DashboardUiState(
            result = result,
            selectedCategory = category,
            autoRefreshEnabled = autoRefresh,
            isForegroundActive = foreground,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    fun setForegroundActive(active: Boolean) {
        if (isForegroundActive.value == active) return
        isForegroundActive.value = active
        if (active) {
            if (autoRefreshEnabled.value) {
                startPolling()
            } else if (repository.state.value is DiagnosticsResult.Loading) {
                refreshNow()
            }
        } else {
            stopPolling()
        }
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
        if (next && isForegroundActive.value) {
            startPolling()
        } else {
            stopPolling()
        }
    }

    private fun startPolling() {
        stopPolling()
        pollingJob = viewModelScope.launch {
            while (autoRefreshEnabled.value && isForegroundActive.value) {
                repository.refresh()
                delay(pollIntervalMs)
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }

    companion object {
        const val POLL_INTERVAL_MS = 3_000L

        fun factory(repository: DiagnosticsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(repository) as T
                }
            }
    }
}
