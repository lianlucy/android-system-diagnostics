package com.lianlucy.diagnostics.data.collector

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.lianlucy.diagnostics.core.formatting.DiagnosticFormatters
import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.core.model.DiagnosticCategory
import com.lianlucy.diagnostics.core.model.DiagnosticMetric
import com.lianlucy.diagnostics.core.model.DiagnosticSection

class BatteryInfoCollector(
    private val context: Context,
) {
    data class Result(
        val section: DiagnosticSection,
        val levelFraction: Float?,
        val summaryValue: String,
        val summaryQuality: DataQuality,
    )

    fun collect(): Result {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

        val metrics = mutableListOf<DiagnosticMetric>()
        var levelFraction: Float? = null
        var summaryValue = "Unavailable"
        var summaryQuality = DataQuality.UNAVAILABLE
        var statusLabel = "Unknown"

        if (batteryIntent != null) {
            val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                levelFraction = (level.toFloat() / scale.toFloat()).coerceIn(0f, 1f)
                summaryValue = "${(levelFraction * 100f).toInt()}%"
                summaryQuality = DataQuality.MEASURED
                metrics += DiagnosticMetric.measured(
                    label = "Charge Level",
                    value = summaryValue,
                    source = "ACTION_BATTERY_CHANGED",
                )
            } else {
                metrics += DiagnosticMetric.unavailable(
                    label = "Charge Level",
                    source = "ACTION_BATTERY_CHANGED",
                    reason = "Battery level or scale extra was missing.",
                )
            }

            statusLabel = when (batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                BatteryManager.BATTERY_STATUS_FULL -> "Full"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
                else -> "Unknown"
            }
            metrics += DiagnosticMetric.measured(
                label = "Status",
                value = statusLabel,
                source = "EXTRA_STATUS",
            )

            val plugged = when (batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)) {
                BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
                0 -> "On Battery"
                else -> "Unknown"
            }
            metrics += DiagnosticMetric.measured(
                label = "Power Source",
                value = plugged,
                source = "EXTRA_PLUGGED",
            )

            val health = when (batteryIntent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                else -> "Unknown"
            }
            metrics += DiagnosticMetric.measured(
                label = "Health",
                value = health,
                source = "EXTRA_HEALTH",
            )

            val temperature = batteryIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            if (temperature != Int.MIN_VALUE) {
                metrics += DiagnosticMetric.measured(
                    label = "Temperature",
                    value = DiagnosticFormatters.formatTemperatureTenthsCelsius(temperature),
                    source = "EXTRA_TEMPERATURE",
                )
            } else {
                metrics += DiagnosticMetric.unavailable(
                    label = "Temperature",
                    source = "EXTRA_TEMPERATURE",
                    reason = "Battery temperature was not reported by the OS.",
                )
            }

            val voltageMv = batteryIntent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
            if (voltageMv > 0) {
                metrics += DiagnosticMetric.measured(
                    label = "Voltage",
                    value = DiagnosticFormatters.formatVoltageMilliVolts(voltageMv),
                    source = "EXTRA_VOLTAGE",
                )
            } else {
                metrics += DiagnosticMetric.unavailable(
                    label = "Voltage",
                    source = "EXTRA_VOLTAGE",
                    reason = "Voltage reading unavailable.",
                )
            }

            val technology = batteryIntent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            if (!technology.isNullOrBlank()) {
                metrics += DiagnosticMetric.measured(
                    label = "Technology",
                    value = technology,
                    source = "EXTRA_TECHNOLOGY",
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val cycleCount = batteryIntent.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)
                if (cycleCount >= 0) {
                    metrics += DiagnosticMetric.measured(
                        label = "Cycle Count",
                        value = cycleCount.toString(),
                        source = "EXTRA_CYCLE_COUNT (API 34+)",
                    )
                } else {
                    metrics += DiagnosticMetric.unavailable(
                        label = "Cycle Count",
                        source = "EXTRA_CYCLE_COUNT",
                        reason = "Not reported by device firmware/OEM.",
                    )
                }
            } else {
                metrics += DiagnosticMetric.unavailable(
                    label = "Cycle Count",
                    source = "EXTRA_CYCLE_COUNT",
                    reason = "Public API requires Android 14 (API 34+).",
                )
            }
        } else {
            metrics += DiagnosticMetric.unavailable(
                label = "Battery Broadcast",
                source = "ACTION_BATTERY_CHANGED",
                reason = "Sticky battery broadcast was unavailable.",
            )
        }

        if (batteryManager != null) {
            val currentNow = runCatching {
                batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            }.getOrDefault(Int.MIN_VALUE)
            if (currentNow != Int.MIN_VALUE && currentNow != 0) {
                metrics += DiagnosticMetric.measured(
                    label = "Current Now",
                    value = DiagnosticFormatters.formatMicroAmps(currentNow),
                    source = "BATTERY_PROPERTY_CURRENT_NOW",
                    note = "Sign/unit conventions can vary across OEM kernels.",
                )
            } else {
                metrics += DiagnosticMetric.unavailable(
                    label = "Current Now",
                    source = "BATTERY_PROPERTY_CURRENT_NOW",
                    reason = "Hardware fuel gauge did not report live current.",
                )
            }

            val chargeCounterUah = runCatching {
                batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            }.getOrDefault(-1)
            if (chargeCounterUah > 0) {
                metrics += DiagnosticMetric.measured(
                    label = "Remaining Charge",
                    value = "${chargeCounterUah / 1_000} mAh",
                    source = "BATTERY_PROPERTY_CHARGE_COUNTER",
                )
            } else {
                metrics += DiagnosticMetric.unavailable(
                    label = "Remaining Charge",
                    source = "BATTERY_PROPERTY_CHARGE_COUNTER",
                    reason = "Fuel gauge charge counter not supported.",
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && statusLabel == "Charging") {
                val timeRemainingMs = runCatching { batteryManager.computeChargeTimeRemaining() }.getOrDefault(-1L)
                if (timeRemainingMs > 0L) {
                    metrics += DiagnosticMetric.estimated(
                        label = "Time to Full Charge",
                        value = DiagnosticFormatters.formatDurationMillis(timeRemainingMs),
                        source = "BatteryManager.computeChargeTimeRemaining()",
                    )
                }
            }
        }

        return Result(
            section = DiagnosticSection(
                category = DiagnosticCategory.BATTERY,
                title = "Battery & Power",
                subtitle = if (levelFraction != null) "$summaryValue • $statusLabel" else "Power status",
                metrics = metrics,
                primaryUsageFraction = levelFraction,
                primaryUsageLabel = levelFraction?.let { "Charge level: $summaryValue ($statusLabel)" },
                primaryUsageQuality = if (levelFraction != null) DataQuality.MEASURED else null,
            ),
            levelFraction = levelFraction,
            summaryValue = summaryValue,
            summaryQuality = summaryQuality,
        )
    }
}
