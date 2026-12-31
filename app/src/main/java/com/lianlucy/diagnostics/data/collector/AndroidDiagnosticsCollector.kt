package com.lianlucy.diagnostics.data.collector

import android.content.Context
import com.lianlucy.diagnostics.core.model.DiagnosticSnapshot
import com.lianlucy.diagnostics.core.model.SummaryHighlights
import com.lianlucy.diagnostics.core.permissions.PermissionCatalog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidDiagnosticsCollector(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : DiagnosticsCollector {
    private val cpuCollector = CpuInfoCollector()
    private val ramCollector = RamInfoCollector(context)
    private val batteryCollector = BatteryInfoCollector(context)
    private val storageCollector = StorageInfoCollector(context)
    private val networkCollector = NetworkInfoCollector(context)
    private val deviceCollector = DeviceInfoCollector(context)

    override suspend fun collect(): DiagnosticSnapshot = withContext(ioDispatcher) {
        val cpu = cpuCollector.collect()
        val ram = ramCollector.collect()
        val battery = batteryCollector.collect()
        val storage = storageCollector.collect()
        val network = networkCollector.collect()
        val device = deviceCollector.collect()

        DiagnosticSnapshot(
            collectedAtMillis = System.currentTimeMillis(),
            sections = listOf(
                cpu,
                ram.section,
                battery.section,
                storage.section,
                network.section,
                device,
            ),
            highlights = SummaryHighlights(
                ramUsedFraction = ram.usedFraction,
                ramSummaryValue = ram.summaryValue,
                ramQuality = ram.summaryQuality,
                storageUsedFraction = storage.usedFraction,
                storageSummaryValue = storage.summaryValue,
                storageQuality = storage.summaryQuality,
                batteryLevelFraction = battery.levelFraction,
                batterySummaryValue = battery.summaryValue,
                batteryQuality = battery.summaryQuality,
                networkStatusValue = network.statusValue,
                networkDetailValue = network.detailValue,
                networkQuality = network.summaryQuality,
            ),
            locationPermissionGranted = PermissionCatalog.hasFineLocation(context),
        )
    }
}
