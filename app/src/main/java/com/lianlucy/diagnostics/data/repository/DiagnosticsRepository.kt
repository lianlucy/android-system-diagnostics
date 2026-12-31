package com.lianlucy.diagnostics.data.repository

import com.lianlucy.diagnostics.core.model.DiagnosticSnapshot
import com.lianlucy.diagnostics.data.collector.DiagnosticsCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface DiagnosticsResult {
    data object Loading : DiagnosticsResult
    data class Ready(val snapshot: DiagnosticSnapshot, val isRefreshing: Boolean = false) : DiagnosticsResult
    data class Error(val message: String) : DiagnosticsResult
}

class DiagnosticsRepository(
    private val collector: DiagnosticsCollector,
) {
    private val _state = MutableStateFlow<DiagnosticsResult>(DiagnosticsResult.Loading)
    val state: StateFlow<DiagnosticsResult> = _state.asStateFlow()

    suspend fun refresh() {
        val current = _state.value
        if (current is DiagnosticsResult.Ready) {
            _state.value = current.copy(isRefreshing = true)
        } else {
            _state.value = DiagnosticsResult.Loading
        }

        try {
            val snapshot = collector.collect()
            _state.value = DiagnosticsResult.Ready(snapshot = snapshot, isRefreshing = false)
        } catch (t: Throwable) {
            if (current is DiagnosticsResult.Ready) {
                _state.value = current.copy(isRefreshing = false)
            } else {
                _state.value = DiagnosticsResult.Error(
                    t.message ?: "Failed to collect system diagnostics.",
                )
            }
        }
    }
}
