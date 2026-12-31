package com.lianlucy.diagnostics.data.repository

import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.core.model.DiagnosticSnapshot
import com.lianlucy.diagnostics.core.model.SummaryHighlights
import com.lianlucy.diagnostics.data.collector.DiagnosticsCollector
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsRepositoryTest {
    private class FakeCollector(
        private val action: () -> DiagnosticSnapshot,
    ) : DiagnosticsCollector {
        override suspend fun collect(): DiagnosticSnapshot = action()
    }

    private fun sampleSnapshot(timestamp: Long): DiagnosticSnapshot = DiagnosticSnapshot(
        collectedAtMillis = timestamp,
        sections = emptyList(),
        highlights = SummaryHighlights(
            ramUsedFraction = 0.4f,
            ramSummaryValue = "40.0%",
            ramQuality = DataQuality.ESTIMATED,
            storageUsedFraction = 0.5f,
            storageSummaryValue = "50.0%",
            storageQuality = DataQuality.ESTIMATED,
            batteryLevelFraction = 0.9f,
            batterySummaryValue = "90%",
            batteryQuality = DataQuality.MEASURED,
            networkStatusValue = "Wi-Fi",
            networkDetailValue = "Validated",
            networkQuality = DataQuality.MEASURED,
        ),
        locationPermissionGranted = false,
    )

    @Test
    fun refresh_transitionsFromLoadingToReady() = runTest {
        val repo = DiagnosticsRepository(FakeCollector { sampleSnapshot(1234L) })
        assertTrue(repo.state.value is DiagnosticsResult.Loading)

        repo.refresh()

        val ready = repo.state.value as DiagnosticsResult.Ready
        assertEquals(1234L, ready.snapshot.collectedAtMillis)
        assertEquals(false, ready.isRefreshing)
    }

    @Test
    fun refresh_initialFailureEmitsError() = runTest {
        val repo = DiagnosticsRepository(
            FakeCollector { throw IllegalStateException("Sensor bus failed") },
        )

        repo.refresh()

        val error = repo.state.value as DiagnosticsResult.Error
        assertEquals("Sensor bus failed", error.message)
    }

    @Test
    fun refresh_subsequentFailurePreservesLastGoodSnapshot() = runTest {
        var shouldFail = false
        val repo = DiagnosticsRepository(
            FakeCollector {
                if (shouldFail) throw RuntimeException("Transient failure")
                sampleSnapshot(5678L)
            },
        )

        repo.refresh()
        shouldFail = true
        repo.refresh()

        val ready = repo.state.value as DiagnosticsResult.Ready
        assertEquals(5678L, ready.snapshot.collectedAtMillis)
        assertEquals(false, ready.isRefreshing)
    }
}
