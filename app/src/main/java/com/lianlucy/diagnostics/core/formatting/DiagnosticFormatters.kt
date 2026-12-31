package com.lianlucy.diagnostics.core.formatting

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object DiagnosticFormatters {
    private const val ONE_KIB = 1024.0
    private const val ONE_MIB = ONE_KIB * 1024.0
    private const val ONE_GIB = ONE_MIB * 1024.0
    private const val ONE_TIB = ONE_GIB * 1024.0

    fun formatBytes(bytes: Long): String {
        if (bytes < 0) return "Unavailable"
        val value = bytes.toDouble()
        return when {
            value >= ONE_TIB -> String.format(Locale.US, "%.2f TiB", value / ONE_TIB)
            value >= ONE_GIB -> String.format(Locale.US, "%.2f GiB", value / ONE_GIB)
            value >= ONE_MIB -> String.format(Locale.US, "%.1f MiB", value / ONE_MIB)
            value >= ONE_KIB -> String.format(Locale.US, "%.1f KiB", value / ONE_KIB)
            else -> "$bytes B"
        }
    }

    fun formatDecimalBytes(bytes: Long): String {
        if (bytes < 0) return "Unavailable"
        val value = bytes.toDouble()
        return when {
            value >= 1_000_000_000_000.0 -> String.format(Locale.US, "%.2f TB", value / 1_000_000_000_000.0)
            value >= 1_000_000_000.0 -> String.format(Locale.US, "%.2f GB", value / 1_000_000_000.0)
            value >= 1_000_000.0 -> String.format(Locale.US, "%.1f MB", value / 1_000_000.0)
            value >= 1_000.0 -> String.format(Locale.US, "%.1f KB", value / 1_000.0)
            else -> "$bytes B"
        }
    }

    fun formatPercent(fraction: Double): String {
        val clamped = fraction.coerceIn(0.0, 1.0) * 100.0
        return String.format(Locale.US, "%.1f%%", clamped)
    }

    fun computeUsedFraction(total: Long, available: Long): Float? {
        if (total <= 0L || available < 0L) return null
        val used = (total - available).coerceIn(0L, total)
        return (used.toDouble() / total.toDouble()).toFloat()
    }

    fun formatFrequencyKHz(freqKHz: Long): String {
        if (freqKHz <= 0L) return "Unavailable"
        return if (freqKHz >= 1_000_000L) {
            String.format(Locale.US, "%.2f GHz", freqKHz / 1_000_000.0)
        } else {
            String.format(Locale.US, "%.0f MHz", freqKHz / 1_000.0)
        }
    }

    fun formatBandwidthKbps(kbps: Int): String {
        if (kbps <= 0) return "Unavailable"
        return if (kbps >= 1_000) {
            String.format(Locale.US, "%.1f Mbps", kbps / 1_000.0)
        } else {
            "$kbps Kbps"
        }
    }

    fun formatTemperatureTenthsCelsius(tenthsC: Int): String {
        val celsius = tenthsC / 10.0
        return String.format(Locale.US, "%.1f °C", celsius)
    }

    fun formatVoltageMilliVolts(millivolts: Int): String {
        if (millivolts <= 0) return "Unavailable"
        return String.format(Locale.US, "%.2f V (%d mV)", millivolts / 1000.0, millivolts)
    }

    fun formatMicroAmps(microAmps: Int): String {
        val absUa = abs(microAmps.toLong())
        val sign = when {
            microAmps > 0 -> "+"
            microAmps < 0 -> "-"
            else -> ""
        }
        return if (absUa >= 1_000L) {
            String.format(Locale.US, "%s%.1f mA", sign, absUa / 1_000.0)
        } else {
            "$microAmps µA"
        }
    }

    fun formatDurationMillis(millis: Long): String {
        if (millis < 0L) return "Unavailable"
        val totalSeconds = millis / 1_000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0 || days > 0) append("${hours}h ")
            if (minutes > 0 || hours > 0 || days > 0) append("${minutes}m ")
            append("${seconds}s")
        }.trim()
    }

    fun formatTimestamp(epochMillis: Long): String {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return formatter.format(Date(epochMillis))
    }
}
