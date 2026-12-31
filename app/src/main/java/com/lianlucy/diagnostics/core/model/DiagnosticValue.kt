package com.lianlucy.diagnostics.core.model

/**
 * Explicitly classifies how a diagnostic reading was obtained so the UI never
 * presents an OS estimate or blocked field as a direct measurement.
 */
enum class DataQuality(
    val label: String,
    val description: String,
) {
    /** Direct reading from an Android public API or accessible kernel counter. */
    MEASURED(
        label = "Measured",
        description = "Directly reported by an Android public API or readable system interface.",
    ),

    /** Derived calculation or coarse OS-reported estimate (not a direct hardware counter). */
    ESTIMATED(
        label = "Estimated",
        description = "Calculated from other readings or reported as an OS estimate.",
    ),

    /** Restricted by OS/SELinux policy, missing permission, unsupported API level, or OEM omission. */
    UNAVAILABLE(
        label = "Unavailable",
        description = "Cannot be read on this device without root, special permission, or hardware support.",
    ),
}

/**
 * Wraps a formatted diagnostic value together with provenance metadata.
 */
data class DiagnosticMetric(
    val label: String,
    val value: String,
    val quality: DataQuality,
    val source: String,
    val note: String? = null,
) {
    companion object {
        fun measured(
            label: String,
            value: String,
            source: String,
            note: String? = null,
        ): DiagnosticMetric = DiagnosticMetric(
            label = label,
            value = value,
            quality = DataQuality.MEASURED,
            source = source,
            note = note,
        )

        fun estimated(
            label: String,
            value: String,
            source: String,
            note: String? = null,
        ): DiagnosticMetric = DiagnosticMetric(
            label = label,
            value = value,
            quality = DataQuality.ESTIMATED,
            source = source,
            note = note,
        )

        fun unavailable(
            label: String,
            source: String,
            reason: String,
        ): DiagnosticMetric = DiagnosticMetric(
            label = label,
            value = "Unavailable",
            quality = DataQuality.UNAVAILABLE,
            source = source,
            note = reason,
        )
    }
}
