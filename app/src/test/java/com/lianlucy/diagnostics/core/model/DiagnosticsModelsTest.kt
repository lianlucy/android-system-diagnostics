package com.lianlucy.diagnostics.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DiagnosticsModelsTest {
    @Test
    fun snapshot_aggregatesDataQualityCountsAccurately() {
        val cpu = DiagnosticSection(
            category = DiagnosticCategory.CPU,
            title = "CPU",
            subtitle = "Test",
            metrics = listOf(
                DiagnosticMetric.measured("Cores", "8", "Runtime"),
                DiagnosticMetric.unavailable("CPU Usage", "/proc/stat", "Restricted"),
            ),
        )
        val ram = DiagnosticSection(
            category = DiagnosticCategory.RAM,
            title = "RAM",
            subtitle = "Test",
            metrics = listOf(
                DiagnosticMetric.measured("Total", "8 GiB", "ActivityManager"),
                DiagnosticMetric.estimated("Used", "4 GiB", "total - avail"),
            ),
        )
        val snapshot = DiagnosticSnapshot(
            collectedAtMillis = 1_000L,
            sections = listOf(cpu, ram),
            highlights = SummaryHighlights(
                ramUsedFraction = 0.5f,
                ramSummaryValue = "50.0%",
                ramQuality = DataQuality.ESTIMATED,
                storageUsedFraction = null,
                storageSummaryValue = "Unavailable",
                storageQuality = DataQuality.UNAVAILABLE,
                batteryLevelFraction = 0.8f,
                batterySummaryValue = "80%",
                batteryQuality = DataQuality.MEASURED,
                networkStatusValue = "Wi-Fi",
                networkDetailValue = "Validated",
                networkQuality = DataQuality.MEASURED,
            ),
            locationPermissionGranted = false,
        )

        assertEquals(2, snapshot.totalMeasured)
        assertEquals(1, snapshot.totalEstimated)
        assertEquals(1, snapshot.totalUnavailable)
        assertEquals(DataQuality.UNAVAILABLE, cpu.metrics[1].quality)
        assertEquals("Unavailable", cpu.metrics[1].value)
        assertEquals("Restricted", cpu.metrics[1].note)
    }
}
