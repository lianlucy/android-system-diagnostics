# Android System Diagnostics

A modern, offline-first native Android diagnostics application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Gradle Kotlin DSL**. It surfaces CPU, RAM, battery, storage, network, and device details using Android public APIs—**without requiring root access**—while explicitly distinguishing direct measurements from estimates and unavailable values.

## Highlights

- **6 Diagnostic Categories:** CPU & Processor, RAM & Memory, Battery & Power, Storage, Network & Connectivity, and Device & OS.
- **Data Provenance Model:** Every metric is wrapped in a `DiagnosticMetric` tagged as:
  - **Measured** — directly reported by an Android public API or readable system interface.
  - **Estimated** — derived calculation or OS-estimated value (e.g., RAM/storage used %, OS link bandwidth upper bound, time to full charge).
  - **Unavailable** — blocked by Android/SELinux policy, missing optional permission, unsupported API level, or OEM omission, with an explicit explanation.
- **No Root Required:** Strictly unprivileged; restricted kernel files are probed safely and transparently labeled when inaccessible.
- **Offline-First & Private:** The `INTERNET` permission is intentionally omitted. Zero telemetry or external uploads.
- **Modern Material 3 Dashboard:** Light/dark theme, KPI summary tiles, animated usage gauges, category filter chips, expandable API source attribution on every row, pauseable 3-second auto-refresh, and a dedicated **Permissions & Privacy** screen.

## Architecture

Single-module `:app` project with layered packages under `com.lianlucy.diagnostics`:

```mermaid
flowchart TD
    UI["Jetpack Compose UI (Dashboard, Permissions, Dialog)"] --> VM["DashboardViewModel (StateFlow, Filters, Polling)"]
    VM --> REPO["DiagnosticsRepository (Resilient Snapshot State)"]
    REPO --> ORCH["AndroidDiagnosticsCollector (Dispatchers.IO)"]
    ORCH --> CPU["CpuInfoCollector"]
    ORCH --> RAM["RamInfoCollector"]
    ORCH --> BAT["BatteryInfoCollector"]
    ORCH --> STR["StorageInfoCollector"]
    ORCH --> NET["NetworkInfoCollector"]
    ORCH --> DEV["DeviceInfoCollector"]
```

```text
app/src/main/java/com/lianlucy/diagnostics/
├── DiagnosticsApplication.kt         # Manual DI container
├── MainActivity.kt                   # Edge-to-edge Compose host
├── core/
│   ├── formatting/                   # Unit-tested value formatters
│   ├── model/                        # DataQuality, DiagnosticMetric, snapshot models
│   └── permissions/                  # Permission catalog & rationale metadata
├── data/
│   ├── collector/                    # CPU, RAM, Battery, Storage, Network, Device collectors
│   └── repository/                   # StateFlow repository with error preservation
└── ui/
    ├── components/                   # DataQualityBadge, DiagnosticCard, GaugeBar, MetricRow
    ├── navigation/                   # Lightweight Dashboard <-> Permissions switcher
    ├── screens/                      # DashboardScreen, DashboardViewModel, PermissionsScreen
    └── theme/                        # Material 3 light/dark palette & typography
```

## Diagnostics & API Mapping

| Category | Key Metrics | Primary Source(s) | Provenance Notes |
| --- | --- | --- | --- |
| **CPU** | Logical cores, ABIs, SoC (API 31+), hardware, clock range/envelope | `Runtime`, `Build`, `sysfs cpufreq` (safe fallback) | `/proc/stat` CPU % is typically `Unavailable` on Android 8+ due to SELinux. Die temperature has no public API. |
| **RAM** | Total/available/threshold/low-memory state, app Java & native heap | `ActivityManager.MemoryInfo`, `Runtime`, `Debug` | Used RAM and % are `Estimated` (`total − avail`, includes reclaimable OS cache). |
| **Battery** | Charge %, status, source, health, temp, voltage, tech, current, charge counter, cycle count (API 34+), ETA (API 28+) | `ACTION_BATTERY_CHANGED`, `BatteryManager` | Cycle count requires API 34+ and OEM support. Current sign/units can vary by kernel. ETA is `Estimated`. |
| **Storage** | Advertised total/free, partition total/available/block size | `StorageStatsManager`, `StatFs` | Used storage and % are `Estimated`. Per-app breakdown is `Unavailable` without `PACKAGE_USAGE_STATS`. |
| **Network** | Transport, validation, metered state, link bandwidth, Wi-Fi RSSI/speed/freq/SSID, IP/DNS, Rx/Tx since boot | `ConnectivityManager`, `NetworkCapabilities`, `NetworkCallback (FLAG_INCLUDE_LOCATION_INFO)`, `WifiInfo`, `LinkProperties`, `TrafficStats` | Bandwidth values are `Estimated` OS upper bounds, not speed tests. SSID uses `FLAG_INCLUDE_LOCATION_INFO` on API 31+ with optional location permission and graceful fallback. |
| **Device** | Manufacturer/model, Android version, API level, security patch, build ID, kernel, resolution, refresh rate, uptime, locale/timezone | `Build`, `WindowManager`/`Display`, `SystemClock` | Directly reported public API metadata. |

## Permissions & Privacy

| Permission | Type | Purpose |
| --- | --- | --- |
| `ACCESS_NETWORK_STATE` | Normal (auto-granted) | Inspect active network transport, validation, metered flag, link properties, and bandwidth estimates. |
| `ACCESS_WIFI_STATE` | Normal (auto-granted) | Inspect Wi-Fi RSSI, link speed, and frequency band. |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Optional runtime | Requested **only** if the user taps **Grant Optional Access** on the Permissions screen to read Wi-Fi SSID on Android 8.1+. GPS coordinates are never read. |
| `INTERNET` | Intentionally omitted | Ensures strictly offline operation with zero data egress. |
| `PACKAGE_USAGE_STATS` | Intentionally omitted | Avoids special system-level permission; per-app storage breakdown is therefore marked Unavailable. |

## Technical Limitations

- **System-wide CPU %:** Blocked by SELinux on `/proc/stat` for untrusted apps starting in Android 8.0 (API 26). Shown as `Unavailable` unless readable on a given kernel.
- **CPU / SoC Temperature:** No universal public Android API exposes die temperature.
- **Battery Cycle Count:** `BatteryManager.EXTRA_CYCLE_COUNT` requires Android 14 (API 34+) and OEM firmware reporting.
- **Wi-Fi SSID:** Android 8.1+ hides SSID unless optional location permission is granted and device Location is enabled. On Android 12+ (API 31+), the app registers a short-lived `NetworkCallback(FLAG_INCLUDE_LOCATION_INFO)` with graceful fallback.
- **No Active Speed Test:** Because `INTERNET` is intentionally omitted, bandwidth figures reflect `NetworkCapabilities` OS estimates rather than active throughput probes.

## Requirements & Setup

- **JDK:** 17+ (CI and Gradle toolchain verified with **JDK 21**)
- **Android SDK:** `compileSdk 36`, `targetSdk 36`, `minSdk 26` (Android 8.0)
- **Gradle:** Wrapper included (`8.11.1`), AGP `8.10.1`, Kotlin `2.0.21`, Compose BOM `2024.12.01`

### Build & Run Locally

1. Clone the repository and open it in **Android Studio** (Ladybug or newer recommended) or configure `ANDROID_HOME` / `local.properties` pointing to your Android SDK.
2. Run unit tests, Android Lint, and build the debug APK:
   ```bash
   ./gradlew --stacktrace testDebugUnitTest lintDebug assembleDebug
   ```
3. Output APK:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```
4. Install to a connected device or emulator:
   ```bash
   ./gradlew installDebug
   ```

## Continuous Integration

GitHub Actions workflow [android-ci.yml](.github/workflows/android-ci.yml) runs on pushes to `main` and `feature/**`, pull requests targeting `main`, and manual dispatches:

- Sets up Temurin JDK 21 and Gradle caching.
- Executes `./gradlew --stacktrace testDebugUnitTest lintDebug assembleDebug`.
- Uploads the debug APK and HTML test/lint reports as workflow artifacts.
