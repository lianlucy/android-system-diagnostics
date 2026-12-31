package com.lianlucy.diagnostics.data.collector

import com.lianlucy.diagnostics.core.model.DiagnosticSnapshot

interface DiagnosticsCollector {
    suspend fun collect(): DiagnosticSnapshot
}
