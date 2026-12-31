package com.lianlucy.diagnostics.data.collector

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import com.lianlucy.diagnostics.core.formatting.DiagnosticFormatters
import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.core.model.DiagnosticCategory
import com.lianlucy.diagnostics.core.model.DiagnosticMetric
import com.lianlucy.diagnostics.core.model.DiagnosticSection

class StorageInfoCollector(
    private val context: Context,
) {
    data class Result(
        val section: DiagnosticSection,
        val usedFraction: Float?,
        val summaryValue: String,
        val summaryQuality: DataQuality,
    )

    fun collect(): Result {
        val metrics = mutableListOf<DiagnosticMetric>()
        var usedFraction: Float? = null
        var summaryValue = "Unavailable"
        var summaryQuality = DataQuality.UNAVAILABLE

        val storageStats = runCatching {
            val manager = context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
            if (manager != null) {
                val total = manager.getTotalBytes(StorageManager.UUID_DEFAULT)
                val free = manager.getFreeBytes(StorageManager.UUID_DEFAULT)
                Pair(total, free)
            } else {
                null
            }
        }.getOrNull()

        val dataStat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()

        val totalForPercent: Long
        val freeForPercent: Long
        val percentSource: String

        if (storageStats != null && storageStats.first > 0L) {
            totalForPercent = storageStats.first
            freeForPercent = storageStats.second
            percentSource = "StorageStatsManager (UUID_DEFAULT)"
            metrics += DiagnosticMetric.measured(
                label = "Total Storage (Advertised)",
                value = DiagnosticFormatters.formatDecimalBytes(storageStats.first),
                source = "StorageStatsManager.getTotalBytes()",
                note = "Matches Android Settings rounding (${DiagnosticFormatters.formatBytes(storageStats.first)}).",
            )
            metrics += DiagnosticMetric.measured(
                label = "Free Storage",
                value = DiagnosticFormatters.formatDecimalBytes(storageStats.second),
                source = "StorageStatsManager.getFreeBytes()",
            )
        } else if (dataStat != null && dataStat.totalBytes > 0L) {
            totalForPercent = dataStat.totalBytes
            freeForPercent = dataStat.availableBytes
            percentSource = "StatFs (/data)"
        } else {
            totalForPercent = 0L
            freeForPercent = -1L
            percentSource = "Unavailable"
        }

        if (totalForPercent > 0L && freeForPercent >= 0L) {
            val usedBytes = (totalForPercent - freeForPercent).coerceAtLeast(0L)
            usedFraction = DiagnosticFormatters.computeUsedFraction(totalForPercent, freeForPercent)
            summaryValue = usedFraction?.let { DiagnosticFormatters.formatPercent(it.toDouble()) } ?: "N/A"
            summaryQuality = DataQuality.ESTIMATED
            metrics += DiagnosticMetric.estimated(
                label = "Used Storage",
                value = "${DiagnosticFormatters.formatDecimalBytes(usedBytes)} ($summaryValue)",
                source = "$percentSource (total − free)",
                note = "Includes OS, caches, and user files; rounded totals may differ from raw blocks.",
            )
        }

        if (dataStat != null && dataStat.totalBytes > 0L) {
            metrics += DiagnosticMetric.measured(
                label = "Data Partition Total",
                value = DiagnosticFormatters.formatBytes(dataStat.totalBytes),
                source = "StatFs(${Environment.getDataDirectory().path})",
            )
            metrics += DiagnosticMetric.measured(
                label = "Data Partition Available",
                value = DiagnosticFormatters.formatBytes(dataStat.availableBytes),
                source = "StatFs(${Environment.getDataDirectory().path})",
            )
            metrics += DiagnosticMetric.measured(
                label = "Block Size",
                value = DiagnosticFormatters.formatBytes(dataStat.blockSizeLong),
                source = "StatFs.blockSizeLong",
            )
        } else {
            metrics += DiagnosticMetric.unavailable(
                label = "Data Partition",
                source = "StatFs",
                reason = "Unable to inspect internal data partition.",
            )
        }

        metrics += DiagnosticMetric.unavailable(
            label = "Per-App Storage Breakdown",
            source = "StorageStatsManager.queryStatsForPackage()",
            reason = "Requires special PACKAGE_USAGE_STATS permission (intentionally omitted).",
        )

        val subtitle = if (totalForPercent > 0L && freeForPercent >= 0L) {
            "${DiagnosticFormatters.formatDecimalBytes(freeForPercent)} free of ${DiagnosticFormatters.formatDecimalBytes(totalForPercent)}"
        } else {
            "Internal storage status"
        }

        return Result(
            section = DiagnosticSection(
                category = DiagnosticCategory.STORAGE,
                title = "Storage",
                subtitle = subtitle,
                metrics = metrics,
                primaryUsageFraction = usedFraction,
                primaryUsageLabel = usedFraction?.let { "Estimated used: $summaryValue" },
                primaryUsageQuality = if (usedFraction != null) DataQuality.ESTIMATED else null,
            ),
            usedFraction = usedFraction,
            summaryValue = summaryValue,
            summaryQuality = summaryQuality,
        )
    }
}
