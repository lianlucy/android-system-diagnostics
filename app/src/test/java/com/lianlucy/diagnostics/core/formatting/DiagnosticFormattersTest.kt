package com.lianlucy.diagnostics.core.formatting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiagnosticFormattersTest {
    @Test
    fun formatBytes_scalesBinaryUnits() {
        assertEquals("Unavailable", DiagnosticFormatters.formatBytes(-1L))
        assertEquals("512 B", DiagnosticFormatters.formatBytes(512L))
        assertEquals("2.0 KiB", DiagnosticFormatters.formatBytes(2_048L))
        assertEquals("4.0 MiB", DiagnosticFormatters.formatBytes(4L * 1024L * 1024L))
        assertEquals("8.00 GiB", DiagnosticFormatters.formatBytes(8L * 1024L * 1024L * 1024L))
    }

    @Test
    fun formatDecimalBytes_scalesDecimalUnits() {
        assertEquals("Unavailable", DiagnosticFormatters.formatDecimalBytes(-5L))
        assertEquals("128.00 GB", DiagnosticFormatters.formatDecimalBytes(128_000_000_000L))
        assertEquals("1.50 TB", DiagnosticFormatters.formatDecimalBytes(1_500_000_000_000L))
    }

    @Test
    fun computeUsedFraction_handlesValidAndInvalidInputs() {
        assertEquals(0.75f, DiagnosticFormatters.computeUsedFraction(100L, 25L)!!, 0.0001f)
        assertEquals(0.0f, DiagnosticFormatters.computeUsedFraction(100L, 120L)!!, 0.0001f)
        assertNull(DiagnosticFormatters.computeUsedFraction(0L, 0L))
        assertNull(DiagnosticFormatters.computeUsedFraction(100L, -1L))
    }

    @Test
    fun formatPercent_clampsAndFormats() {
        assertEquals("0.0%", DiagnosticFormatters.formatPercent(-0.2))
        assertEquals("54.3%", DiagnosticFormatters.formatPercent(0.5432))
        assertEquals("100.0%", DiagnosticFormatters.formatPercent(1.5))
    }

    @Test
    fun formatFrequencyKHz_switchesBetweenMhzAndGhz() {
        assertEquals("Unavailable", DiagnosticFormatters.formatFrequencyKHz(0L))
        assertEquals("850 MHz", DiagnosticFormatters.formatFrequencyKHz(850_000L))
        assertEquals("2.80 GHz", DiagnosticFormatters.formatFrequencyKHz(2_800_000L))
    }

    @Test
    fun formatBandwidthKbps_switchesBetweenKbpsAndMbps() {
        assertEquals("Unavailable", DiagnosticFormatters.formatBandwidthKbps(-10))
        assertEquals("512 Kbps", DiagnosticFormatters.formatBandwidthKbps(512))
        assertEquals("150.0 Mbps", DiagnosticFormatters.formatBandwidthKbps(150_000))
    }

    @Test
    fun formatBatteryUnits_formatsTempVoltageAndCurrent() {
        assertEquals("31.5 °C", DiagnosticFormatters.formatTemperatureTenthsCelsius(315))
        assertEquals("4.12 V (4120 mV)", DiagnosticFormatters.formatVoltageMilliVolts(4120))
        assertEquals("Unavailable", DiagnosticFormatters.formatVoltageMilliVolts(0))
        assertEquals("-425.0 mA", DiagnosticFormatters.formatMicroAmps(-425_000))
        assertEquals("+1200.5 mA", DiagnosticFormatters.formatMicroAmps(1_200_500))
        assertEquals("350 µA", DiagnosticFormatters.formatMicroAmps(350))
    }

    @Test
    fun formatDurationMillis_formatsReadableUptime() {
        assertEquals("Unavailable", DiagnosticFormatters.formatDurationMillis(-1L))
        assertEquals("45s", DiagnosticFormatters.formatDurationMillis(45_000L))
        assertEquals("2m 5s", DiagnosticFormatters.formatDurationMillis(125_000L))
        assertEquals("1d 2h 3m 4s", DiagnosticFormatters.formatDurationMillis(((86_400L + 7_200L + 180L + 4L) * 1_000L)))
    }
}
