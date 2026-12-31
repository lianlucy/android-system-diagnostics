package com.lianlucy.diagnostics.data.collector

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.WindowManager
import com.lianlucy.diagnostics.core.formatting.DiagnosticFormatters
import com.lianlucy.diagnostics.core.model.DiagnosticCategory
import com.lianlucy.diagnostics.core.model.DiagnosticMetric
import com.lianlucy.diagnostics.core.model.DiagnosticSection
import java.util.Locale
import java.util.TimeZone

class DeviceInfoCollector(
    private val context: Context,
) {
    fun collect(): DiagnosticSection {
        val metrics = mutableListOf<DiagnosticMetric>()
        val displayMetrics = context.resources.displayMetrics

        metrics += DiagnosticMetric.measured(
            label = "Manufacturer / Model",
            value = "${Build.MANUFACTURER} ${Build.MODEL}",
            source = "Build.MANUFACTURER / Build.MODEL",
        )
        metrics += DiagnosticMetric.measured(
            label = "Device / Product",
            value = "${Build.DEVICE} / ${Build.PRODUCT}",
            source = "Build.DEVICE / Build.PRODUCT",
        )
        metrics += DiagnosticMetric.measured(
            label = "Android Version",
            value = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            source = "Build.VERSION",
        )
        metrics += DiagnosticMetric.measured(
            label = "Security Patch",
            value = Build.VERSION.SECURITY_PATCH.ifBlank { "Unknown" },
            source = "Build.VERSION.SECURITY_PATCH",
        )
        metrics += DiagnosticMetric.measured(
            label = "Build ID",
            value = Build.DISPLAY.ifBlank { Build.ID },
            source = "Build.DISPLAY",
        )

        val kernelVersion = System.getProperty("os.version")
        if (!kernelVersion.isNullOrBlank()) {
            metrics += DiagnosticMetric.measured(
                label = "Kernel Version",
                value = kernelVersion,
                source = "System.getProperty(\"os.version\")",
            )
        } else {
            metrics += DiagnosticMetric.unavailable(
                label = "Kernel Version",
                source = "System properties",
                reason = "Kernel version property was empty.",
            )
        }

        val screenSize = readScreenResolution(displayMetrics.widthPixels, displayMetrics.heightPixels)
        metrics += DiagnosticMetric.measured(
            label = "Display Resolution",
            value = "${screenSize.first} × ${screenSize.second} px (${displayMetrics.densityDpi} dpi)",
            source = "Display / DisplayMetrics",
        )

        val refreshRate = readRefreshRate()
        if (refreshRate != null && refreshRate > 0f) {
            metrics += DiagnosticMetric.measured(
                label = "Refresh Rate",
                value = String.format(Locale.US, "%.0f Hz", refreshRate),
                source = "Display.refreshRate",
            )
        } else {
            metrics += DiagnosticMetric.unavailable(
                label = "Refresh Rate",
                source = "Display.refreshRate",
                reason = "Display service did not report refresh rate.",
            )
        }

        metrics += DiagnosticMetric.measured(
            label = "System Uptime",
            value = DiagnosticFormatters.formatDurationMillis(SystemClock.elapsedRealtime()),
            source = "SystemClock.elapsedRealtime()",
        )
        metrics += DiagnosticMetric.measured(
            label = "Locale / Time Zone",
            value = "${Locale.getDefault().toLanguageTag()} • ${TimeZone.getDefault().id}",
            source = "Locale / TimeZone",
        )

        return DiagnosticSection(
            category = DiagnosticCategory.DEVICE,
            title = "Device & OS",
            subtitle = "${Build.MODEL} • Android ${Build.VERSION.RELEASE}",
            metrics = metrics,
            disclaimer = "Runs strictly unprivileged without root access.",
        )
    }

    @Suppress("DEPRECATION")
    private fun readScreenResolution(fallbackWidth: Int, fallbackHeight: Int): Pair<Int, Int> {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            ?: return fallbackWidth to fallbackHeight
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = runCatching { windowManager.currentWindowMetrics.bounds }.getOrNull()
            if (bounds != null) bounds.width() to bounds.height() else fallbackWidth to fallbackHeight
        } else {
            val dm = android.util.DisplayMetrics()
            runCatching { windowManager.defaultDisplay.getRealMetrics(dm) }
            if (dm.widthPixels > 0 && dm.heightPixels > 0) {
                dm.widthPixels to dm.heightPixels
            } else {
                fallbackWidth to fallbackHeight
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun readRefreshRate(): Float? {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return null
        return runCatching {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display ?: windowManager.defaultDisplay
            } else {
                windowManager.defaultDisplay
            }
            display?.refreshRate
        }.getOrNull()
    }
}
