package com.lianlucy.diagnostics.data.collector

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

sealed interface WifiSsidResult {
    data class Available(val ssid: String, val source: String) : WifiSsidResult
    data object PermissionMissing : WifiSsidResult
    data class HiddenByOs(val reason: String) : WifiSsidResult
}

internal object WifiSsidParser {
    private const val UNKNOWN_SSID = "<unknown ssid>"

    const val SOURCE_LOCATION_CALLBACK = "NetworkCallback (FLAG_INCLUDE_LOCATION_INFO)"
    const val SOURCE_LEGACY_WIFI_MANAGER = "WifiManager.connectionInfo (fallback)"

    fun parse(
        rawSsid: String?,
        hasFineLocation: Boolean,
        source: String,
    ): WifiSsidResult {
        if (!hasFineLocation) {
            return WifiSsidResult.PermissionMissing
        }
        val cleaned = rawSsid?.trim()?.removeSurrounding("\"")
        return if (
            cleaned.isNullOrBlank() ||
            cleaned.equals(UNKNOWN_SSID, ignoreCase = true) ||
            cleaned.equals("0x", ignoreCase = true)
        ) {
            WifiSsidResult.HiddenByOs(
                reason = "SSID hidden by OS (verify device Location toggle is enabled).",
            )
        } else {
            WifiSsidResult.Available(ssid = cleaned, source = source)
        }
    }

    /**
     * Evaluates location-aware Wi-Fi SSID lookup on API 31+ with graceful fallback
     * to legacy WifiInfo when the callback times out or omits SSID.
     */
    fun resolveWithFallback(
        sdkInt: Int,
        hasFineLocation: Boolean,
        locationCallbackSsid: () -> String?,
        legacySsid: () -> String?,
    ): WifiSsidResult {
        if (!hasFineLocation) {
            return WifiSsidResult.PermissionMissing
        }

        if (sdkInt >= Build.VERSION_CODES.S) {
            val callbackResult = parse(
                rawSsid = locationCallbackSsid(),
                hasFineLocation = true,
                source = SOURCE_LOCATION_CALLBACK,
            )
            if (callbackResult is WifiSsidResult.Available) {
                return callbackResult
            }
            val fallbackResult = parse(
                rawSsid = legacySsid(),
                hasFineLocation = true,
                source = SOURCE_LEGACY_WIFI_MANAGER,
            )
            return if (fallbackResult is WifiSsidResult.Available) {
                fallbackResult
            } else {
                callbackResult
            }
        }

        return parse(
            rawSsid = legacySsid(),
            hasFineLocation = true,
            source = SOURCE_LEGACY_WIFI_MANAGER,
        )
    }
}

data class ResolvedWifiInfo(
    val wifiInfo: WifiInfo?,
    val ssidResult: WifiSsidResult,
)

class WifiSsidResolver(
    private val context: Context,
) {
    suspend fun resolve(
        connectivityManager: ConnectivityManager,
        capabilities: NetworkCapabilities,
        hasFineLocation: Boolean,
    ): ResolvedWifiInfo {
        val redactedWifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            capabilities.transportInfo as? WifiInfo
        } else {
            null
        }

        if (!hasFineLocation) {
            return ResolvedWifiInfo(
                wifiInfo = redactedWifiInfo ?: readLegacyWifiInfo(),
                ssidResult = WifiSsidResult.PermissionMissing,
            )
        }

        val callbackWifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            requestWifiInfoWithLocation(connectivityManager)
        } else {
            null
        }

        val legacyWifiInfo by lazy { readLegacyWifiInfo() }
        val ssidResult = WifiSsidParser.resolveWithFallback(
            sdkInt = Build.VERSION.SDK_INT,
            hasFineLocation = true,
            locationCallbackSsid = { callbackWifiInfo?.ssid },
            legacySsid = { legacyWifiInfo?.ssid },
        )

        return ResolvedWifiInfo(
            wifiInfo = callbackWifiInfo ?: redactedWifiInfo ?: legacyWifiInfo,
            ssidResult = ssidResult,
        )
    }

    private suspend fun requestWifiInfoWithLocation(
        connectivityManager: ConnectivityManager,
    ): WifiInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null

        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()

        return withTimeoutOrNull(CALLBACK_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val completed = AtomicBoolean(false)
                val unregistered = AtomicBoolean(false)

                lateinit var callback: ConnectivityManager.NetworkCallback

                fun safeUnregister() {
                    if (unregistered.compareAndSet(false, true)) {
                        runCatching { connectivityManager.unregisterNetworkCallback(callback) }
                    }
                }

                callback = object : ConnectivityManager.NetworkCallback(
                    FLAG_INCLUDE_LOCATION_INFO,
                ) {
                    override fun onCapabilitiesChanged(
                        network: Network,
                        networkCapabilities: NetworkCapabilities,
                    ) {
                        val info = networkCapabilities.transportInfo as? WifiInfo ?: return
                        if (completed.compareAndSet(false, true)) {
                            safeUnregister()
                            if (continuation.isActive) {
                                continuation.resume(info)
                            }
                        }
                    }

                    override fun onUnavailable() {
                        if (completed.compareAndSet(false, true)) {
                            safeUnregister()
                            if (continuation.isActive) {
                                continuation.resume(null)
                            }
                        }
                    }
                }

                continuation.invokeOnCancellation {
                    safeUnregister()
                }

                try {
                    connectivityManager.registerNetworkCallback(request, callback)
                } catch (_: SecurityException) {
                    if (completed.compareAndSet(false, true) && continuation.isActive) {
                        continuation.resume(null)
                    }
                } catch (_: RuntimeException) {
                    if (completed.compareAndSet(false, true) && continuation.isActive) {
                        continuation.resume(null)
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun readLegacyWifiInfo(): WifiInfo? {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        return runCatching { wifiManager?.connectionInfo }.getOrNull()
    }

    companion object {
        private const val CALLBACK_TIMEOUT_MS = 450L
    }
}
