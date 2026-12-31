package com.lianlucy.diagnostics.data.collector

import android.os.Build
import com.lianlucy.diagnostics.core.formatting.DiagnosticFormatters
import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.core.model.DiagnosticCategory
import com.lianlucy.diagnostics.core.model.DiagnosticMetric
import com.lianlucy.diagnostics.core.model.DiagnosticSection
import java.io.File

class CpuInfoCollector {
    private var previousTotalTicks: Long? = null
    private var previousIdleTicks: Long? = null

    fun collect(): DiagnosticSection {
        val metrics = mutableListOf<DiagnosticMetric>()
        val coreCount = Runtime.getRuntime().availableProcessors()

        metrics += DiagnosticMetric.measured(
            label = "Logical Cores",
            value = coreCount.toString(),
            source = "Runtime.availableProcessors()",
        )

        metrics += DiagnosticMetric.measured(
            label = "Supported ABIs",
            value = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "Unknown" },
            source = "Build.SUPPORTED_ABIS",
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val soc = listOfNotNull(
                Build.SOC_MANUFACTURER.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) },
                Build.SOC_MODEL.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) },
            ).joinToString(" ")
            if (soc.isNotBlank()) {
                metrics += DiagnosticMetric.measured(
                    label = "SoC",
                    value = soc,
                    source = "Build.SOC_MANUFACTURER / Build.SOC_MODEL",
                )
            } else {
                metrics += DiagnosticMetric.unavailable(
                    label = "SoC",
                    source = "Build.SOC_MODEL",
                    reason = "OEM did not populate SoC metadata.",
                )
            }
        } else {
            metrics += DiagnosticMetric.unavailable(
                label = "SoC",
                source = "Build.SOC_MODEL",
                reason = "Public SoC API requires Android 12 (API 31+).",
            )
        }

        val hardware = Build.HARDWARE?.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
        if (hardware != null) {
            metrics += DiagnosticMetric.measured(
                label = "Hardware Platform",
                value = hardware,
                source = "Build.HARDWARE",
            )
        }

        val cpuFreqSummary = readCpuFrequencies(coreCount)
        if (cpuFreqSummary.readableCurrentCores > 0) {
            val currentRange = if (cpuFreqSummary.minCurrentKHz == cpuFreqSummary.maxCurrentKHz) {
                DiagnosticFormatters.formatFrequencyKHz(cpuFreqSummary.minCurrentKHz)
            } else {
                "${DiagnosticFormatters.formatFrequencyKHz(cpuFreqSummary.minCurrentKHz)} – " +
                    DiagnosticFormatters.formatFrequencyKHz(cpuFreqSummary.maxCurrentKHz)
            }
            metrics += DiagnosticMetric.measured(
                label = "Current Clock Range",
                value = currentRange,
                source = "/sys/devices/system/cpu/*/cpufreq/scaling_cur_freq",
                note = "Readable for ${cpuFreqSummary.readableCurrentCores} of $coreCount cores.",
            )
        } else {
            metrics += DiagnosticMetric.unavailable(
                label = "Current Clock Range",
                source = "sysfs cpufreq",
                reason = "Kernel/SELinux restricts cpufreq reads on this device without root.",
            )
        }

        if (cpuFreqSummary.maxSpecKHz != null && cpuFreqSummary.minSpecKHz != null) {
            metrics += DiagnosticMetric.measured(
                label = "Clock Envelope (Min – Max)",
                value = "${DiagnosticFormatters.formatFrequencyKHz(cpuFreqSummary.minSpecKHz)} – " +
                    DiagnosticFormatters.formatFrequencyKHz(cpuFreqSummary.maxSpecKHz),
                source = "/sys/devices/system/cpu/*/cpufreq/cpuinfo_{min,max}_freq",
            )
        } else {
            metrics += DiagnosticMetric.unavailable(
                label = "Clock Envelope (Min – Max)",
                source = "sysfs cpufreq",
                reason = "Min/max frequency files are not readable without elevated privileges.",
            )
        }

        val utilization = sampleProcStatUtilization()
        if (utilization != null) {
            metrics += DiagnosticMetric.estimated(
                label = "CPU Utilization",
                value = DiagnosticFormatters.formatPercent(utilization.toDouble()),
                source = "/proc/stat delta",
                note = "Calculated between consecutive samples; requires kernel read access.",
            )
        } else {
            metrics += DiagnosticMetric.unavailable(
                label = "CPU Utilization",
                source = "/proc/stat",
                reason = "Blocked by SELinux on Android 8.0+ (API 26+) for non-root apps, or awaiting a second sample.",
            )
        }

        metrics += DiagnosticMetric.unavailable(
            label = "CPU / SoC Temperature",
            source = "Public Android API",
            reason = "Android provides no universal public API for CPU die temperature.",
        )

        return DiagnosticSection(
            category = DiagnosticCategory.CPU,
            title = "CPU & Processor",
            subtitle = "$coreCount logical cores • ${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}",
            metrics = metrics,
            primaryUsageFraction = utilization,
            primaryUsageLabel = if (utilization != null) {
                "Estimated utilization: ${DiagnosticFormatters.formatPercent(utilization.toDouble())}"
            } else {
                null
            },
            primaryUsageQuality = if (utilization != null) DataQuality.ESTIMATED else null,
            disclaimer = "System-wide CPU % and die temperature are typically restricted without root on modern Android.",
        )
    }

    private fun readCpuFrequencies(coreCount: Int): CpuFreqSummary {
        var readableCurrent = 0
        var minCurrent = Long.MAX_VALUE
        var maxCurrent = Long.MIN_VALUE
        var minSpec = Long.MAX_VALUE
        var maxSpec = Long.MIN_VALUE

        for (core in 0 until coreCount) {
            val basePath = "/sys/devices/system/cpu/cpu$core/cpufreq"
            readLongFile("$basePath/scaling_cur_freq")?.let { cur ->
                if (cur > 0L) {
                    readableCurrent++
                    if (cur < minCurrent) minCurrent = cur
                    if (cur > maxCurrent) maxCurrent = cur
                }
            }
            readLongFile("$basePath/cpuinfo_min_freq")?.let { min ->
                if (min > 0L && min < minSpec) minSpec = min
            }
            readLongFile("$basePath/cpuinfo_max_freq")?.let { max ->
                if (max > 0L && max > maxSpec) maxSpec = max
            }
        }

        return CpuFreqSummary(
            readableCurrentCores = readableCurrent,
            minCurrentKHz = if (minCurrent == Long.MAX_VALUE) 0L else minCurrent,
            maxCurrentKHz = if (maxCurrent == Long.MIN_VALUE) 0L else maxCurrent,
            minSpecKHz = if (minSpec == Long.MAX_VALUE) null else minSpec,
            maxSpecKHz = if (maxSpec == Long.MIN_VALUE) null else maxSpec,
        )
    }

    private fun readLongFile(path: String): Long? =
        runCatching {
            val file = File(path)
            if (file.canRead()) file.readText().trim().toLongOrNull() else null
        }.getOrNull()

    private fun sampleProcStatUtilization(): Float? {
        val line = runCatching {
            val file = File("/proc/stat")
            if (!file.canRead()) return@runCatching null
            file.bufferedReader().use { reader ->
                reader.readLine()
            }
        }.getOrNull() ?: return null

        val parts = line.trim().split(Regex("\\s+"))
        if (parts.size < 5 || parts[0] != "cpu") return null
        val values = parts.drop(1).mapNotNull { it.toLongOrNull() }
        if (values.size < 4) return null

        val total = values.sum()
        val idle = values[3] + (values.getOrNull(4) ?: 0L)

        val prevTotal = previousTotalTicks
        val prevIdle = previousIdleTicks
        previousTotalTicks = total
        previousIdleTicks = idle

        if (prevTotal == null || prevIdle == null) return null
        val deltaTotal = total - prevTotal
        val deltaIdle = idle - prevIdle
        if (deltaTotal <= 0L) return null
        return ((deltaTotal - deltaIdle).toDouble() / deltaTotal.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    private data class CpuFreqSummary(
        val readableCurrentCores: Int,
        val minCurrentKHz: Long,
        val maxCurrentKHz: Long,
        val minSpecKHz: Long?,
        val maxSpecKHz: Long?,
    )
}
