package com.lianlucy.diagnostics.data.collector

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import com.lianlucy.diagnostics.core.formatting.DiagnosticFormatters
import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.core.model.DiagnosticCategory
import com.lianlucy.diagnostics.core.model.DiagnosticMetric
import com.lianlucy.diagnostics.core.model.DiagnosticSection

class RamInfoCollector(
    private val context: Context,
) {
    data class Result(
        val section: DiagnosticSection,
        val usedFraction: Float?,
        val summaryValue: String,
        val summaryQuality: DataQuality,
    )

    fun collect(): Result {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        val hasMemoryInfo = if (activityManager != null) {
            runCatching {
                activityManager.getMemoryInfo(memoryInfo)
                true
            }.getOrDefault(false)
        } else {
            false
        }

        val metrics = mutableListOf<DiagnosticMetric>()
        var usedFraction: Float? = null
        var summaryValue = "Unavailable"
        var summaryQuality = DataQuality.UNAVAILABLE

        if (hasMemoryInfo && memoryInfo.totalMem > 0L) {
            val total = memoryInfo.totalMem
            val avail = memoryInfo.availMem
            val used = (total - avail).coerceAtLeast(0L)
            usedFraction = DiagnosticFormatters.computeUsedFraction(total, avail)
            summaryValue = usedFraction?.let { DiagnosticFormatters.formatPercent(it.toDouble()) } ?: "N/A"
            summaryQuality = DataQuality.ESTIMATED

            metrics += DiagnosticMetric.measured(
                label = "Total RAM",
                value = DiagnosticFormatters.formatBytes(total),
                source = "ActivityManager.MemoryInfo.totalMem",
            )
            metrics += DiagnosticMetric.measured(
                label = "Available RAM",
                value = DiagnosticFormatters.formatBytes(avail),
                source = "ActivityManager.MemoryInfo.availMem",
            )
            metrics += DiagnosticMetric.estimated(
                label = "Used RAM",
                value = DiagnosticFormatters.formatBytes(used),
                source = "totalMem − availMem",
                note = "Derived value; includes OS file cache that can be reclaimed on demand.",
            )
            if (usedFraction != null) {
                metrics += DiagnosticMetric.estimated(
                    label = "Memory Pressure",
                    value = DiagnosticFormatters.formatPercent(usedFraction.toDouble()),
                    source = "(totalMem − availMem) / totalMem",
                )
            }
            metrics += DiagnosticMetric.measured(
                label = "Low Memory Threshold",
                value = DiagnosticFormatters.formatBytes(memoryInfo.threshold),
                source = "ActivityManager.MemoryInfo.threshold",
            )
            metrics += DiagnosticMetric.measured(
                label = "Low Memory State",
                value = if (memoryInfo.lowMemory) "Yes" else "No",
                source = "ActivityManager.MemoryInfo.lowMemory",
            )
        } else {
            metrics += DiagnosticMetric.unavailable(
                label = "System RAM",
                source = "ActivityManager.MemoryInfo",
                reason = "ActivityManager did not return valid memory metrics.",
            )
        }

        val runtime = Runtime.getRuntime()
        val appHeapUsed = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        metrics += DiagnosticMetric.measured(
            label = "This App Heap Used",
            value = "${DiagnosticFormatters.formatBytes(appHeapUsed)} / ${DiagnosticFormatters.formatBytes(runtime.maxMemory())}",
            source = "Runtime memory counters",
        )

        val nativeHeapAllocated = runCatching { Debug.getNativeHeapAllocatedSize() }.getOrDefault(-1L)
        if (nativeHeapAllocated >= 0L) {
            metrics += DiagnosticMetric.measured(
                label = "This App Native Heap",
                value = DiagnosticFormatters.formatBytes(nativeHeapAllocated),
                source = "Debug.getNativeHeapAllocatedSize()",
            )
        }

        val subtitle = if (hasMemoryInfo && memoryInfo.totalMem > 0L) {
            "${DiagnosticFormatters.formatBytes(memoryInfo.availMem)} available of ${DiagnosticFormatters.formatBytes(memoryInfo.totalMem)}"
        } else {
            "System memory service unavailable"
        }

        return Result(
            section = DiagnosticSection(
                category = DiagnosticCategory.RAM,
                title = "RAM & Memory",
                subtitle = subtitle,
                metrics = metrics,
                primaryUsageFraction = usedFraction,
                primaryUsageLabel = usedFraction?.let {
                    "Estimated used: ${DiagnosticFormatters.formatPercent(it.toDouble())}"
                },
                primaryUsageQuality = if (usedFraction != null) DataQuality.ESTIMATED else null,
            ),
            usedFraction = usedFraction,
            summaryValue = summaryValue,
            summaryQuality = summaryQuality,
        )
    }
}
