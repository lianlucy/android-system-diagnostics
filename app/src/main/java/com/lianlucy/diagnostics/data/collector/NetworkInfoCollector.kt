package com.lianlucy.diagnostics.data.collector

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.lianlucy.diagnostics.core.formatting.DiagnosticFormatters
import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.core.model.DiagnosticCategory
import com.lianlucy.diagnostics.core.model.DiagnosticMetric
import com.lianlucy.diagnostics.core.model.DiagnosticSection
import com.lianlucy.diagnostics.core.permissions.PermissionCatalog

class NetworkInfoCollector(
    private val context: Context,
) {
    data class Result(
        val section: DiagnosticSection,
        val statusValue: String,
        val detailValue: String,
        val summaryQuality: DataQuality,
    )

    fun collect(): Result {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val metrics = mutableListOf<DiagnosticMetric>()
        val hasFineLocation = PermissionCatalog.hasFineLocation(context)

        val activeNetwork = connectivityManager?.activeNetwork
        val capabilities = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val linkProperties = activeNetwork?.let { connectivityManager.getLinkProperties(it) }

        var statusValue = "Offline"
        var detailValue = "No active network"
        var summaryQuality = DataQuality.MEASURED

        if (connectivityManager == null) {
            statusValue = "Unavailable"
            detailValue = "ConnectivityManager unavailable"
            summaryQuality = DataQuality.UNAVAILABLE
            metrics += DiagnosticMetric.unavailable(
                label = "Active Network",
                source = "ConnectivityManager",
                reason = "System connectivity service could not be accessed.",
            )
        } else if (capabilities == null) {
            metrics += DiagnosticMetric.measured(
                label = "Active Network",
                value = "Disconnected",
                source = "ConnectivityManager.activeNetwork",
            )
        } else {
            val transports = buildList {
                if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) add("Wi-Fi")
                if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) add("Cellular")
                if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) add("Ethernet")
                if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) add("VPN")
                if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) add("Bluetooth")
            }.ifEmpty { listOf("Other") }

            val isValidated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val isNotMetered = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

            statusValue = transports.first()
            detailValue = if (isValidated) "Validated" else "No internet validation"

            metrics += DiagnosticMetric.measured(
                label = "Active Transport",
                value = transports.joinToString(" + "),
                source = "NetworkCapabilities",
            )
            metrics += DiagnosticMetric.measured(
                label = "Internet Validated",
                value = if (isValidated) "Yes" else "No",
                source = "NET_CAPABILITY_VALIDATED",
            )
            metrics += DiagnosticMetric.measured(
                label = "Metered Connection",
                value = if (isNotMetered) "No (Unmetered)" else "Yes (Metered)",
                source = "NET_CAPABILITY_NOT_METERED",
            )

            val downKbps = capabilities.linkDownstreamBandwidthKbps
            val upKbps = capabilities.linkUpstreamBandwidthKbps
            if (downKbps > 0) {
                metrics += DiagnosticMetric.estimated(
                    label = "Downstream Bandwidth",
                    value = DiagnosticFormatters.formatBandwidthKbps(downKbps),
                    source = "NetworkCapabilities.linkDownstreamBandwidthKbps",
                    note = "OS-estimated upper bound, not an active speed test.",
                )
            } else {
                metrics += DiagnosticMetric.unavailable(
                    label = "Downstream Bandwidth",
                    source = "NetworkCapabilities",
                    reason = "No OS bandwidth estimate reported.",
                )
            }
            if (upKbps > 0) {
                metrics += DiagnosticMetric.estimated(
                    label = "Upstream Bandwidth",
                    value = DiagnosticFormatters.formatBandwidthKbps(upKbps),
                    source = "NetworkCapabilities.linkUpstreamBandwidthKbps",
                    note = "OS-estimated upper bound, not an active speed test.",
                )
            }

            if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                val wifiInfo = extractWifiInfo(capabilities)
                if (wifiInfo != null) {
                    val rssi = wifiInfo.rssi
                    if (rssi != -127 && rssi != 0) {
                        metrics += DiagnosticMetric.measured(
                            label = "Wi-Fi Signal (RSSI)",
                            value = "$rssi dBm",
                            source = "WifiInfo.rssi",
                        )
                    }
                    val linkSpeed = wifiInfo.linkSpeed
                    if (linkSpeed > 0) {
                        metrics += DiagnosticMetric.measured(
                            label = "Wi-Fi Link Speed",
                            value = "$linkSpeed Mbps",
                            source = "WifiInfo.linkSpeed",
                        )
                    }
                    val frequency = wifiInfo.frequency
                    if (frequency > 0) {
                        metrics += DiagnosticMetric.measured(
                            label = "Wi-Fi Frequency",
                            value = "$frequency MHz",
                            source = "WifiInfo.frequency",
                        )
                    }
                    val ssid = wifiInfo.ssid?.removeSurrounding("\"")
                    when {
                        !hasFineLocation -> {
                            metrics += DiagnosticMetric.unavailable(
                                label = "Wi-Fi SSID",
                                source = "WifiInfo.ssid",
                                reason = "Grant optional Location permission in Permissions to read Wi-Fi SSID on Android 8.1+.",
                            )
                        }
                        ssid.isNullOrBlank() || ssid == "<unknown ssid>" -> {
                            metrics += DiagnosticMetric.unavailable(
                                label = "Wi-Fi SSID",
                                source = "WifiInfo.ssid",
                                reason = "SSID hidden by OS (check device Location toggle).",
                            )
                        }
                        else -> {
                            metrics += DiagnosticMetric.measured(
                                label = "Wi-Fi SSID",
                                value = ssid,
                                source = "WifiInfo.ssid",
                            )
                        }
                    }
                } else {
                    metrics += DiagnosticMetric.unavailable(
                        label = "Wi-Fi Link Details",
                        source = "WifiInfo",
                        reason = "Transport metadata unavailable on this connection.",
                    )
                }
            }

            if (linkProperties != null) {
                linkProperties.interfaceName?.takeIf { it.isNotBlank() }?.let { iface ->
                    metrics += DiagnosticMetric.measured(
                        label = "Interface",
                        value = iface,
                        source = "LinkProperties.interfaceName",
                    )
                }
                val ipAddresses = linkProperties.linkAddresses
                    .mapNotNull { it.address?.hostAddress }
                if (ipAddresses.isNotEmpty()) {
                    metrics += DiagnosticMetric.measured(
                        label = "Local IP Addresses",
                        value = ipAddresses.joinToString("\n"),
                        source = "LinkProperties.linkAddresses",
                    )
                }
                val dnsServers = linkProperties.dnsServers
                    .mapNotNull { it.hostAddress }
                if (dnsServers.isNotEmpty()) {
                    metrics += DiagnosticMetric.measured(
                        label = "DNS Servers",
                        value = dnsServers.joinToString(", "),
                        source = "LinkProperties.dnsServers",
                    )
                }
            }
        }

        val totalRx = TrafficStats.getTotalRxBytes()
        val totalTx = TrafficStats.getTotalTxBytes()
        if (totalRx != TrafficStats.UNSUPPORTED.toLong() && totalTx != TrafficStats.UNSUPPORTED.toLong()) {
            metrics += DiagnosticMetric.measured(
                label = "Total Rx Since Boot",
                value = DiagnosticFormatters.formatBytes(totalRx),
                source = "TrafficStats.getTotalRxBytes()",
            )
            metrics += DiagnosticMetric.measured(
                label = "Total Tx Since Boot",
                value = DiagnosticFormatters.formatBytes(totalTx),
                source = "TrafficStats.getTotalTxBytes()",
            )
        } else {
            metrics += DiagnosticMetric.unavailable(
                label = "Boot Traffic Counters",
                source = "TrafficStats",
                reason = "Kernel traffic counters unsupported on this device.",
            )
        }

        return Result(
            section = DiagnosticSection(
                category = DiagnosticCategory.NETWORK,
                title = "Network & Connectivity",
                subtitle = "$statusValue • $detailValue",
                metrics = metrics,
                disclaimer = "Offline-first: INTERNET permission is intentionally omitted. Bandwidth figures are OS estimates, not speed tests.",
            ),
            statusValue = statusValue,
            detailValue = detailValue,
            summaryQuality = summaryQuality,
        )
    }

    @Suppress("DEPRECATION")
    private fun extractWifiInfo(capabilities: NetworkCapabilities): WifiInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (capabilities.transportInfo as? WifiInfo)?.let { return it }
        }
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        return runCatching { wifiManager?.connectionInfo }.getOrNull()
    }
}
