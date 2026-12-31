package com.lianlucy.diagnostics.data.collector

import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiSsidParserTest {
    @Test
    fun parse_returnsPermissionMissingWhenLocationNotGranted() {
        val result = WifiSsidParser.parse(
            rawSsid = "\"HomeWifi\"",
            hasFineLocation = false,
            source = WifiSsidParser.SOURCE_LOCATION_CALLBACK,
        )
        assertEquals(WifiSsidResult.PermissionMissing, result)
    }

    @Test
    fun parse_stripsQuotesAndReturnsAvailable() {
        val result = WifiSsidParser.parse(
            rawSsid = "\"Office-5G\"",
            hasFineLocation = true,
            source = WifiSsidParser.SOURCE_LOCATION_CALLBACK,
        )
        assertEquals(
            WifiSsidResult.Available("Office-5G", WifiSsidParser.SOURCE_LOCATION_CALLBACK),
            result,
        )
    }

    @Test
    fun parse_treatsRedactedOrBlankValuesAsHiddenByOs() {
        assertTrue(
            WifiSsidParser.parse("<unknown ssid>", true, WifiSsidParser.SOURCE_LOCATION_CALLBACK)
                is WifiSsidResult.HiddenByOs,
        )
        assertTrue(
            WifiSsidParser.parse("  ", true, WifiSsidParser.SOURCE_LOCATION_CALLBACK)
                is WifiSsidResult.HiddenByOs,
        )
        assertTrue(
            WifiSsidParser.parse(null, true, WifiSsidParser.SOURCE_LOCATION_CALLBACK)
                is WifiSsidResult.HiddenByOs,
        )
        assertTrue(
            WifiSsidParser.parse("0x", true, WifiSsidParser.SOURCE_LOCATION_CALLBACK)
                is WifiSsidResult.HiddenByOs,
        )
    }

    @Test
    fun resolveWithFallback_doesNotInvokeProvidersWithoutPermission() {
        var called = false
        val result = WifiSsidParser.resolveWithFallback(
            sdkInt = Build.VERSION_CODES.BAKLAVA,
            hasFineLocation = false,
            locationCallbackSsid = {
                called = true
                "\"ShouldNotRead\""
            },
            legacySsid = {
                called = true
                "\"ShouldNotRead\""
            },
        )
        assertEquals(WifiSsidResult.PermissionMissing, result)
        assertEquals(false, called)
    }

    @Test
    fun resolveWithFallback_prefersLocationCallbackOnApi31Plus() {
        val result = WifiSsidParser.resolveWithFallback(
            sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            hasFineLocation = true,
            locationCallbackSsid = { "\"ModernWifi\"" },
            legacySsid = { "\"LegacyWifi\"" },
        )
        assertEquals(
            WifiSsidResult.Available("ModernWifi", WifiSsidParser.SOURCE_LOCATION_CALLBACK),
            result,
        )
    }

    @Test
    fun resolveWithFallback_fallsBackToLegacyWhenCallbackRedacted() {
        val result = WifiSsidParser.resolveWithFallback(
            sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
            hasFineLocation = true,
            locationCallbackSsid = { "<unknown ssid>" },
            legacySsid = { "\"FallbackWifi\"" },
        )
        assertEquals(
            WifiSsidResult.Available("FallbackWifi", WifiSsidParser.SOURCE_LEGACY_WIFI_MANAGER),
            result,
        )
    }

    @Test
    fun resolveWithFallback_usesLegacyOnlyBelowApi31() {
        var callbackInvoked = false
        val result = WifiSsidParser.resolveWithFallback(
            sdkInt = Build.VERSION_CODES.R,
            hasFineLocation = true,
            locationCallbackSsid = {
                callbackInvoked = true
                "\"ShouldNotRun\""
            },
            legacySsid = { "\"Android11Wifi\"" },
        )
        assertEquals(false, callbackInvoked)
        assertEquals(
            WifiSsidResult.Available("Android11Wifi", WifiSsidParser.SOURCE_LEGACY_WIFI_MANAGER),
            result,
        )
    }
}
