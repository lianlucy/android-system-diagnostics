package com.lianlucy.diagnostics.core.model

enum class DiagnosticCategory(val displayName: String) {
    CPU("CPU"),
    RAM("RAM"),
    BATTERY("Battery"),
    STORAGE("Storage"),
    NETWORK("Network"),
    DEVICE("Device"),
}

data class DiagnosticSection(
    val category: DiagnosticCategory,
    val title: String,
    val subtitle: String,
    val metrics: List<DiagnosticMetric>,
    val primaryUsageFraction: Float? = null,
    val primaryUsageLabel: String? = null,
    val primaryUsageQuality: DataQuality? = null,
    val disclaimer: String? = null,
) {
    val measuredCount: Int get() = metrics.count { it.quality == DataQuality.MEASURED }
    val estimatedCount: Int get() = metrics.count { it.quality == DataQuality.ESTIMATED }
    val unavailableCount: Int get() = metrics.count { it.quality == DataQuality.UNAVAILABLE }
}

data class SummaryHighlights(
    val ramUsedFraction: Float?,
    val ramSummaryValue: String,
    val ramQuality: DataQuality,
    val storageUsedFraction: Float?,
    val storageSummaryValue: String,
    val storageQuality: DataQuality,
    val batteryLevelFraction: Float?,
    val batterySummaryValue: String,
    val batteryQuality: DataQuality,
    val networkStatusValue: String,
    val networkDetailValue: String,
    val networkQuality: DataQuality,
)

data class DiagnosticSnapshot(
    val collectedAtMillis: Long,
    val sections: List<DiagnosticSection>,
    val highlights: SummaryHighlights,
    val locationPermissionGranted: Boolean,
) {
    val totalMeasured: Int get() = sections.sumOf { it.measuredCount }
    val totalEstimated: Int get() = sections.sumOf { it.estimatedCount }
    val totalUnavailable: Int get() = sections.sumOf { it.unavailableCount }
}
