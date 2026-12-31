package com.lianlucy.diagnostics.ui.screens

import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.core.model.DiagnosticSnapshot
import com.lianlucy.diagnostics.core.model.SummaryHighlights
import com.lianlucy.diagnostics.data.collector.DiagnosticsCollector
import com.lianlucy.diagnostics.data.repository.DiagnosticsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    private class CountingCollector : DiagnosticsCollector {
        var collectCount: Int = 0

        override suspend fun collect(): DiagnosticSnapshot {
            collectCount++
            return DiagnosticSnapshot(
                collectedAtMillis = collectCount * 1_000L,
                sections = emptyList(),
                highlights = SummaryHighlights(
                    ramUsedFraction = 0.5f,
                    ramSummaryValue = "50.0%",
                    ramQuality = DataQuality.ESTIMATED,
                    storageUsedFraction = 0.5f,
                    storageSummaryValue = "50.0%",
                    storageQuality = DataQuality.ESTIMATED,
                    batteryLevelFraction = 0.8f,
                    batterySummaryValue = "80%",
                    batteryQuality = DataQuality.MEASURED,
                    networkStatusValue = "Wi-Fi",
                    networkDetailValue = "Validated",
                    networkQuality = DataQuality.MEASURED,
                ),
                locationPermissionGranted = false,
            )
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun polling_doesNotStartUntilForegroundActive() = runTest(testDispatcher) {
        val collector = CountingCollector()
        val viewModel = DashboardViewModel(DiagnosticsRepository(collector), pollIntervalMs = 3_000L)

        advanceTimeBy(10_000L)
        runCurrent()
        assertEquals(0, collector.collectCount)

        viewModel.setForegroundActive(true)
        runCurrent()
        assertEquals(1, collector.collectCount)

        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(2, collector.collectCount)

        viewModel.setForegroundActive(false)
        advanceTimeBy(12_000L)
        runCurrent()
        assertEquals(2, collector.collectCount)
    }

    @Test
    fun polling_pausedByUserDoesNotResumeOnForeground() = runTest(testDispatcher) {
        val collector = CountingCollector()
        val viewModel = DashboardViewModel(DiagnosticsRepository(collector), pollIntervalMs = 3_000L)

        viewModel.setForegroundActive(true)
        runCurrent()
        assertEquals(1, collector.collectCount)

        viewModel.toggleAutoRefresh()
        advanceTimeBy(9_000L)
        runCurrent()
        assertEquals(1, collector.collectCount)

        viewModel.setForegroundActive(false)
        viewModel.setForegroundActive(true)
        advanceTimeBy(9_000L)
        runCurrent()
        assertEquals(1, collector.collectCount)

        viewModel.refreshNow()
        runCurrent()
        assertEquals(2, collector.collectCount)
    }

    @Test
    fun uiState_isPollingActiveReflectsBothForegroundAndToggle() = runTest(testDispatcher) {
        val state = DashboardUiState(autoRefreshEnabled = true, isForegroundActive = false)
        assertFalse(state.isPollingActive)
        assertTrue(state.copy(isForegroundActive = true).isPollingActive)
        assertFalse(state.copy(autoRefreshEnabled = false, isForegroundActive = true).isPollingActive)
    }
}
