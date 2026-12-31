package com.lianlucy.diagnostics.core.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

enum class PermissionCategory(val label: String) {
    NORMAL_AUTO_GRANTED("Normal (Auto-granted)"),
    OPTIONAL_RUNTIME("Optional Runtime"),
    INTENTIONALLY_OMITTED("Intentionally Omitted"),
}

data class PermissionInfoItem(
    val permissionName: String,
    val title: String,
    val category: PermissionCategory,
    val purpose: String,
    val impactIfMissing: String,
    val isGranted: Boolean?,
    val canRequestInApp: Boolean,
)

object PermissionCatalog {
    val LOCATION_PERMISSIONS: Array<String> = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )

    fun hasFineLocation(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    fun hasNetworkState(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_NETWORK_STATE,
        ) == PackageManager.PERMISSION_GRANTED

    fun hasWifiState(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_WIFI_STATE,
        ) == PackageManager.PERMISSION_GRANTED

    fun buildCatalog(context: Context): List<PermissionInfoItem> {
        val networkGranted = hasNetworkState(context)
        val wifiGranted = hasWifiState(context)
        val fineLocationGranted = hasFineLocation(context)

        return listOf(
            PermissionInfoItem(
                permissionName = Manifest.permission.ACCESS_NETWORK_STATE,
                title = "Network State",
                category = PermissionCategory.NORMAL_AUTO_GRANTED,
                purpose = "Reads active transport (Wi-Fi, Cellular, Ethernet, VPN), metered status, validation state, link IP/DNS properties, and OS-estimated link bandwidth.",
                impactIfMissing = "Network connectivity details would be unavailable.",
                isGranted = networkGranted,
                canRequestInApp = false,
            ),
            PermissionInfoItem(
                permissionName = Manifest.permission.ACCESS_WIFI_STATE,
                title = "Wi-Fi State",
                category = PermissionCategory.NORMAL_AUTO_GRANTED,
                purpose = "Reads local Wi-Fi link metadata such as signal strength (RSSI), frequency band, and PHY link speed.",
                impactIfMissing = "Wi-Fi radio metadata would be unavailable.",
                isGranted = wifiGranted,
                canRequestInApp = false,
            ),
            PermissionInfoItem(
                permissionName = Manifest.permission.ACCESS_FINE_LOCATION,
                title = "Precise Location (Optional for Wi-Fi SSID)",
                category = PermissionCategory.OPTIONAL_RUNTIME,
                purpose = "Android 8.1+ treats the connected Wi-Fi network name (SSID) as location-sensitive. This app does NOT read GPS coordinates or store location history.",
                impactIfMissing = "All diagnostics still work. Only Wi-Fi SSID is marked Unavailable.",
                isGranted = fineLocationGranted,
                canRequestInApp = true,
            ),
            PermissionInfoItem(
                permissionName = Manifest.permission.INTERNET,
                title = "Internet Access",
                category = PermissionCategory.INTENTIONALLY_OMITTED,
                purpose = "Not requested so the app operates strictly offline with zero telemetry, ads, or external network uploads.",
                impactIfMissing = "No active speed test or remote upload is performed; OS link bandwidth estimates are shown instead.",
                isGranted = null,
                canRequestInApp = false,
            ),
            PermissionInfoItem(
                permissionName = "android.permission.PACKAGE_USAGE_STATS",
                title = "Usage Access (Special Permission)",
                category = PermissionCategory.INTENTIONALLY_OMITTED,
                purpose = "Would be required for per-app storage breakdown via StorageStatsManager. Omitted from this foundation build to minimize privileges.",
                impactIfMissing = "Storage displays device-wide partition totals and free space instead of per-app usage.",
                isGranted = null,
                canRequestInApp = false,
            ),
        )
    }
}
