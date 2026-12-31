package com.lianlucy.diagnostics

import android.app.Application
import com.lianlucy.diagnostics.data.collector.AndroidDiagnosticsCollector
import com.lianlucy.diagnostics.data.repository.DiagnosticsRepository

class DiagnosticsApplication : Application() {
    lateinit var diagnosticsRepository: DiagnosticsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val collector = AndroidDiagnosticsCollector(applicationContext)
        diagnosticsRepository = DiagnosticsRepository(collector)
    }
}
