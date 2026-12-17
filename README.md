<div align="center">

# FlightTracker

**Native Android flight tracking and airport information powered by OpenSky ADS-B data.**

[![Download APK](https://img.shields.io/badge/Download-FlightTracker%20APK-FF5A1F?style=for-the-badge&logo=android&logoColor=white)](https://github.com/DVDHSN/FlightTracker/releases/latest)
[![Release](https://img.shields.io/github/v/release/DVDHSN/FlightTracker?style=flat-square&color=FF5A1F)](https://github.com/DVDHSN/FlightTracker/releases/latest)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square)](https://developer.android.com/compose)
[![MapLibre](https://img.shields.io/badge/Maps-MapLibre-295DAD?style=flat-square)](https://maplibre.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow?style=flat-square)](LICENSE)

[Download](#download) · [Features](#features) · [Screenshots](#screenshots) · [Getting Started](#getting-started) · [Usage](#usage) · [Architecture](#architecture) · [Data Sources &amp; Limitations](#data-sources--limitations) · [Privacy Policy](PRIVACY.md) · [License](#license)

</div>

## Overview

FlightTracker is a native Android application for monitoring live ADS-B aircraft traffic and airport conditions. It combines an interactive vector map with aircraft telemetry, airframe metadata and photography, replayable flight tracks, airport weather and traffic boards, saved watchlists, and configurable airspace alerts.

The app requires **no account, API key, or backend service**. Saved items, preferences, and cached data remain on the device.

---

## Download

The latest signed APK is available from **[GitHub Releases](https://github.com/DVDHSN/FlightTracker/releases/latest)**.

| Release | APK | Size | Minimum Android |
| --- | --- | --- | --- |
| [FlightTracker v1.0](https://github.com/DVDHSN/FlightTracker/releases/tag/v1.0) | [`FlightTracker.apk`](https://github.com/DVDHSN/FlightTracker/releases/download/v1.0/FlightTracker.apk) | ~57 MB | Android 7.0+ (API 24) |

<details>
<summary><b>APK details and verification</b></summary>

<br />

- **Package:** `com.aistudio.skytrace.vnkrqx`
- **Version:** `1.0` (version code `1`)
- **Size:** 59,307,301 bytes (~56.6 MiB)
- **SHA-256:** `A16D26B7743F0B5691123DFCAD7FBA4563AFF4AB507AFB078D4EE87212D2117A`
- **Signing certificate:** `CN=FlightTracker, OU=Android, O=FlightTracker, L=Kochi, ST=Kerala, C=IN` (RSA 2048-bit)
- **APK signature:** APK Signature Scheme v2, verified with `apksigner`
- **Certificate SHA-256:** `55:30:41:EE:8F:37:23:4E:8F:83:35:76:FA:4A:CB:39:A5:A7:9B:0B:54:1A:6F:95:2B:82:2D:C2:F5:DD:AA:5A`
- **Permissions:** internet, network state, optional location, notifications, and widget support

> **Upgrade note:** This APK is signed with the FlightTracker release certificate. If an earlier debug-signed FlightTracker build is installed, uninstall it before installing this release.

To install over USB instead of sideloading on a device:

```bash
adb install -r FlightTracker.apk
```

</details>

---

## Features

### Live radar and traffic tracking
- **MapLibre + OpenFreeMap** dark vector map with 3D building extrusions, airport markers, range rings, and an overhead-watch radius.
- **OpenSky state vectors** with viewport-scoped queries when zoomed in, dead-reckoning interpolation between polls, and `LIVE`, `DELAYED`, `STALE`, and `CACHED` freshness states.
- Traffic filters for `All`, `Airborne`, `High Alt`, `Climbing`, `Descending`, `Heavy`, `Heli`, and `Alerts 7xxx`.
- Optional flight trails, distance rings, flight labels, radar spectrum, 3D buildings, and overhead-watch ring.
- **Follow mode**, **Track-Up** heading mode, a bearing/distance/ETE **measure tool**, and **Android Picture-in-Picture** while following an aircraft.
- Aircraft selection with a live summary card, full aircraft sheet, and dedicated flight-details screen.

### Aircraft and flight details
- Registration, ICAO type code, model, operator, and hex identity from **HexDB**; aircraft photography and photographer credit from **Planespotters.net**.
- Live telemetry for altitude, speed, heading, vertical rate, squawk, and data age.
- **Track replay** with an interactive timeline scrubber and altitude profile, plus recent-route lookup from OpenSky.
- Mini-map and live radar snapshot in the aircraft sheet, with a shortcut to locate the aircraft on the live map.

### Search and airspace awareness
- Search across callsigns, registrations, ICAO24 hex codes, squawks, aircraft types, flight levels such as `FL350`, and airports by IATA, ICAO, city, or country.
- Dedicated `All`, `Flights`, `Airports`, and `Alerts` tabs with recent-search history and empty states.
- **Overhead Now** card showing the nearest airborne aircraft relative to the device location or current map center.

### Airports and weather
- Seeded airport directory with nearest-hub detection and search by IATA, ICAO, city, or country.
- Airport sheet with an interactive MapLibre runway/approach preview and live **METAR** strip: flight category, wind, visibility, temperature, QNH, and raw observation.
- Traffic board tabs for **Nearby**, **Arrivals**, and **Departures**, plus direct navigation to the airport on the live map.

### Saved items, alerts, and widgets
- Saved flights, airports, and custom map regions, with nearby traffic counts and radar previews for regions.
- **Overhead Watch** with selectable radius, plus emergency-squawk detection for `7500`, `7600`, and `7700` with system notifications where permitted.
- **Jetpack Glance** home-screen widgets for radar traffic summary and airport weather/crosswind conditions.

### Interface and preferences
- Obsidian, zinc, and signal-orange Material 3 theme with monospaced telemetry, edge-to-edge layout, and five-tab navigation.
- Units for altitude (`ft`/`m`), speed (`kts`/`km/h`), and distance (`nm`/`km`); map-display toggles; and `10s` / `15s` / `30s` refresh intervals.
- In-app **Data & Privacy** panel describing data sources and local storage.

---

## Screenshots

<p align="center">
  <sub>Captured on Android at 980 × 2000. <b>Select any screen to open it full-size.</b> Live traffic, telemetry, and weather vary by location and time.</sub>
</p>

### Live radar

<table align="center">
  <tr>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/01-radar-overview.jpg"><img src="public/assets/screenshots/01-radar-overview.jpg" width="240" alt="FlightTracker live radar map with aircraft markers, search bar, and alerts badge" /></a><br />
      <b>Live Radar Map</b><br />
      <sub>Dark OpenFreeMap radar view with live aircraft markers, filters, search, and an alerts badge.</sub>
    </td>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/02-radar-layers.jpg"><img src="public/assets/screenshots/02-radar-layers.jpg" width="240" alt="FlightTracker radar map with the layers sheet open at the bottom" /></a><br />
      <b>Radar Layers</b><br />
      <sub>Layer controls for flight trails, distance rings, labels, radar spectrum, 3D buildings, and Track-Up mode.</sub>
    </td>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/03-map-layers-alerts.jpg"><img src="public/assets/screenshots/03-map-layers-alerts.jpg" width="240" alt="FlightTracker map with layers panel open, 59 live flights, and 2 alerts" /></a><br />
      <b>Layers &amp; Alerts</b><br />
      <sub>Map layers panel with 59 live aircraft tracked and 2 active alerts surfaced.</sub>
    </td>
  </tr>
</table>

### Aircraft and flight details

<table align="center">
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/04-flight-inspect.jpg"><img src="public/assets/screenshots/04-flight-inspect.jpg" width="270" alt="Selected CCA717 aircraft on the radar map with an Inspect card" /></a><br />
      <b>Selected Flight &amp; Telemetry</b><br />
      <sub>Selected aircraft with callsign, registration, type, telemetry summary, and Inspect / Follow actions.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/05-flight-live-sheet.jpg"><img src="public/assets/screenshots/05-flight-live-sheet.jpg" width="270" alt="Live aircraft sheet for CCA717 showing altitude, speed, heading, and vertical rate" /></a><br />
      <b>Live Aircraft Sheet</b><br />
      <sub>Live details for CCA717, including altitude, speed, heading, vertical rate, squawk, and airframe information.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/06-flight-details-replay.jpg"><img src="public/assets/screenshots/06-flight-details-replay.jpg" width="270" alt="Flight details screen for CCA717 with trail replay scrubber and altitude profile" /></a><br />
      <b>Flight Details &amp; Track Replay</b><br />
      <sub>Trail replay on OpenFreeMap with timeline scrubber, telemetry summary, and altitude profile.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/07-cached-aircraft-photo.jpg"><img src="public/assets/screenshots/07-cached-aircraft-photo.jpg" width="270" alt="Cached aircraft sheet for MAS146 with a Planespotters photo and attribution" /></a><br />
      <b>Cached Aircraft &amp; Photo Credit</b><br />
      <sub>Cached state for MAS146 with airframe metadata, Planespotters photo, and photographer attribution.</sub>
    </td>
  </tr>
</table>

### Airports and weather

<table align="center">
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/08-airport-weather-sheet.jpg"><img src="public/assets/screenshots/08-airport-weather-sheet.jpg" width="270" alt="Singapore Changi airport sheet with VFR weather, wind, visibility, runway preview, and nearby traffic" /></a><br />
      <b>Airport Weather, Runway &amp; Nearby Traffic</b><br />
      <sub>SIN/WSSS with VFR METAR strip, surface wind, visibility, temperature, QNH, runway preview, and nearby traffic.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/09-airport-nearby.jpg"><img src="public/assets/screenshots/09-airport-nearby.jpg" width="270" alt="Kuala Lumpur airport Nearby traffic board" /></a><br />
      <b>Nearby Traffic Board</b><br />
      <sub>KUL Nearby tab listing aircraft around Kuala Lumpur with speed and ground state.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/10-airport-arrivals.jpg"><img src="public/assets/screenshots/10-airport-arrivals.jpg" width="270" alt="Kuala Lumpur airport arrivals board" /></a><br />
      <b>Arrivals Board</b><br />
      <sub>Kuala Lumpur (KUL) arrivals board backed by OpenSky traffic data.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/11-airport-departures.jpg"><img src="public/assets/screenshots/11-airport-departures.jpg" width="270" alt="Kuala Lumpur airport departures board" /></a><br />
      <b>Departures Board</b><br />
      <sub>Kuala Lumpur (KUL) departures board with consistent tab switching and empty-state handling.</sub>
    </td>
  </tr>
</table>

### Search and overhead traffic

<table align="center">
  <tr>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/12-search-overhead-now.jpg"><img src="public/assets/screenshots/12-search-overhead-now.jpg" width="240" alt="FlightTracker search all tab with the Overhead Now card and live flight results" /></a><br />
      <b>Search &amp; Overhead Now</b><br />
      <sub>Unified search with the OVERHEAD NOW card showing the closest airborne aircraft and matching results.</sub>
    </td>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/13-search-airports.jpg"><img src="public/assets/screenshots/13-search-airports.jpg" width="240" alt="FlightTracker airport search results for KUL, SIN, CGK, BKK, and more" /></a><br />
      <b>Airport Search</b><br />
      <sub>Airport matches by IATA, ICAO, city, or country, including KUL, SIN, CGK, and BKK.</sub>
    </td>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/14-search-alerts-empty.jpg"><img src="public/assets/screenshots/14-search-alerts-empty.jpg" width="240" alt="FlightTracker alerts search tab showing an empty state" /></a><br />
      <b>Alerts Filter &amp; Empty State</b><br />
      <sub>Dedicated Alerts tab displaying its empty state when no alerts match the current search.</sub>
    </td>
  </tr>
</table>

### Saved items and settings

<table align="center">
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/15-saved-overview.jpg"><img src="public/assets/screenshots/15-saved-overview.jpg" width="270" alt="FlightTracker Saved All tab with Overhead Watch alerts, tracked flights, and saved airports" /></a><br />
      <b>Saved Overview, Watch &amp; Airports</b><br />
      <sub>Overhead Watch controls, live alerts, tracked flights, and saved airports with live traffic counts.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/16-saved-regions.jpg"><img src="public/assets/screenshots/16-saved-regions.jpg" width="270" alt="FlightTracker Saved Regions tab with radar preview thumbnails" /></a><br />
      <b>Saved Regions</b><br />
      <sub>Pinned map regions with radar preview thumbnails, nearby traffic counts, and direct navigation to live radar.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/17-settings-units-display.jpg"><img src="public/assets/screenshots/17-settings-units-display.jpg" width="270" alt="FlightTracker settings for units and map display" /></a><br />
      <b>Settings: Units &amp; Map Display</b><br />
      <sub>Altitude, speed, and distance unit selectors plus map-display toggles.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/18-settings-alerts-polling.jpg"><img src="public/assets/screenshots/18-settings-alerts-polling.jpg" width="270" alt="FlightTracker settings for alerts and polling refresh cadence" /></a><br />
      <b>Settings: Alerts &amp; Polling</b><br />
      <sub>Overhead Watch radius, emergency-squawk alerts, notification permission, and refresh interval selection.</sub>
    </td>
  </tr>
</table>

---

## Getting Started

### Requirements

- **Android Studio** with support for Android Gradle Plugin `9.1.1` (or JDK 17+ with the Android SDK command-line tools).
- **Android SDK Platform 36.1** (`compileSdk` 36.1, `targetSdk` 36).
- An Android device or emulator running **Android 7.0 (API 24) or newer**.
- An internet connection for live traffic, map tiles, weather, and aircraft enrichment.

> No API key, account, `.env` file, or `google-services.json` is required. The app calls public endpoints directly.

### Install a Release Build

1. Open the **[Releases](https://github.com/DVDHSN/FlightTracker/releases/latest)** page on an Android device, or download `FlightTracker.apk` to a computer. If an earlier debug-signed FlightTracker build is installed, uninstall it first.
2. Allow installation from unknown sources when prompted, then open the APK to install it.
3. Launch **FlightTracker** and grant notification or location permissions only if you want overhead alerts and local recentering.

### Clone the Repository

```bash
git clone https://github.com/DVDHSN/FlightTracker.git
cd FlightTracker
```

### Run in Android Studio

1. Open the `FlightTracker` directory in Android Studio.
2. Allow Gradle sync to complete.
3. Select an API 24+ emulator or connected device and run the `app` configuration.

### Build from the Command Line

The debug build uses `debug.keystore` in the repository root. This file is gitignored, so create it once if it does not exist:

```bash
keytool -genkeypair -v -keystore debug.keystore \
  -storepass android -keypass android \
  -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

Then build the debug APK using the Gradle wrapper (Gradle `9.3.1`):

```bash
# macOS / Linux
./gradlew :app:assembleDebug

# Windows PowerShell / Command Prompt
.\gradlew.bat :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

<details>
<summary><b>Release signing</b></summary>

<br />

Release signing reads all credentials from environment variables; credentials are not stored in Gradle files.

| Variable | Purpose |
| --- | --- |
| `KEYSTORE_PATH` | Path to the release keystore (falls back to `my-upload-key.jks` in the project root) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias inside the keystore (`flighttracker` for the official release key; falls back to `upload`) |
| `KEY_PASSWORD` | Key password |

```bash
# macOS / Linux
KEYSTORE_PATH=/path/to/flighttracker-release.jks \
STORE_PASSWORD=your-store-password \
KEY_ALIAS=flighttracker \
KEY_PASSWORD=your-key-password \
./gradlew :app:assembleRelease
```

```powershell
# Windows PowerShell
$env:KEYSTORE_PATH = "C:\path\to\flighttracker-release.jks"
$env:STORE_PASSWORD = "your-store-password"
$env:KEY_ALIAS = "flighttracker"
$env:KEY_PASSWORD = "your-key-password"
.\gradlew.bat :app:assembleRelease
```

Never commit keystores, private keys, or real passwords. `*.jks`, `*.keystore`, and `debug.keystore` are excluded by `.gitignore`. Back up the release keystore and its passwords securely; losing them prevents publishing updates to existing installations.

</details>

### Tests

```bash
# JVM unit tests: parsers, formatters, classifiers, anomaly detection, interpolation
./gradlew :app:testDebugUnitTest

# Instrumented tests on a connected device or emulator
./gradlew :app:connectedDebugAndroidTest
```

---

## Usage

| Tab | Purpose |
| --- | --- |
| **Map** | Pan and zoom live radar, filter traffic, search callsigns/registrations/airports, and select aircraft to inspect or follow. Use the layer button for trails, distance rings, labels, radar spectrum, 3D buildings, watch radius, Track-Up, and the measure tool. |
| **Search** | Search flights and airports, switch between `All`, `Flights`, `Airports`, and `Alerts`, and view the nearest airborne traffic in **Overhead Now**. |
| **Airports** | Find an airport by IATA, ICAO, city, or country, open its sheet for METAR weather and runway/traffic preview, and browse Nearby, Arrivals, and Departures. |
| **Saved** | Review Overhead Watch alerts, tracked flights, saved airports, and saved regions. Pin the current map view as a region and return to it later. |
| **Settings** | Configure units, map display layers, emergency-squawk alerts, and refresh cadence, and open **FlightTracker · Data & Privacy**. |

### Common Workflows

- **Follow a flight:** Select an aircraft and tap **Follow**. Leave the app to enter Picture-in-Picture while the radar continues tracking it.
- **Measure a route:** Open the map layers panel, choose **Measure**, and tap two or more points to see distance, bearing, and (when following an aircraft) an ETE estimate.
- **Use device location:** Tap the locate button on the map and grant location access. Without permission, FlightTracker uses the map center as the reference point for nearest-hub sorting, `Overhead Now`, and `Overhead Watch`.
- **Save flights and airports:** Use the bookmark controls in the aircraft and airport sheets. Saved airborne flights appear under **Saved** alerts; notifications are delivered when Overhead Watch is enabled, or immediately for emergency-squawk alerts.

---

## Architecture

FlightTracker follows an **MVVM + Repository** architecture with unidirectional state flow:

```text
Jetpack Compose screens (Material 3, Navigation)
        │  events / callbacks
        ▼
ViewModel  ──►  StateFlow UI state
        │
        ▼
Repository  ──►  Retrofit / OkHttp  ──►  OpenSky · HexDB · Planespotters · AviationWeather
        │
        ▼
Room (cached aircraft, metadata, METAR, saved items) + DataStore (preferences)
```

MapLibre Native renders the radar map and airport previews using OpenFreeMap vector tiles, and Jetpack Glance renders the home-screen widgets.

### Project Layout

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host, Picture-in-Picture lifecycle
├── alerts/
│   └── AirspaceAlertNotifier.kt     # Overhead-watch and emergency-squawk notifications
├── data/
│   ├── local/                       # Room database/DAOs/entities, airport seed data, DataStore preferences
│   ├── remote/                      # OpenSky + enrichment APIs, parsers
│   └── repository/                  # Feed repository, AircraftInterpolator
├── domain/model/                    # Domain models, UnitFormatters, AircraftClassifier, FlightAnalyzer
├── ui/
│   ├── SkyTraceApp.kt               # Navigation host and top-level state wiring
│   ├── SkyTraceViewModel.kt         # Polling, StateFlow pipelines, alerts, interpolation
│   ├── components/                  # Reusable Material 3 components and bottom navigation
│   ├── map/                         # MapLibreRadarMap, MapLibreMiniMap, OpenFreeMapStyle, geometry
│   ├── screens/                     # Map, Search, Airports, Saved, Settings, Aircraft/Flight details
│   └── theme/                       # Obsidian/Zinc/SignalOrange color scheme and typography
└── widget/                          # Jetpack Glance widgets
```

> Some internal class, database, and preference identifiers retain the original `SkyTrace` prefix for backward compatibility. The application ID and display name are unchanged.

### Implementation Notes

- **State:** A single ViewModel exposes `StateFlow` streams; Compose screens collect them lifecycle-aware.
- **Polling:** The refresh loop follows the configured `10s` / `15s` / `30s` interval (10 seconds by default, minimum 10 seconds). Zoomed-in views use bounded viewport queries; wider views request the global feed and prioritize the nearest 1,200 aircraft.
- **Interpolation:** `AircraftInterpolator` advances aircraft positions every second between network polls and pauses during active map gestures or when the map tab is not visible.
- **Resilience:** HTTP `429` responses honor OpenSky's `Retry-After` header, and the repository falls back to cached positions when the network is unavailable. Each refresh caches up to 300 aircraft; entries older than 30 minutes are pruned.
- **Local storage:** Saved items, regions, recent searches and views, preferences, aircraft metadata, and METAR observations are stored in Room and DataStore.

---

## Data Sources &amp; Limitations

| Source | Usage |
| --- | --- |
| [OpenSky Network](https://opensky-network.org/) | Live ADS-B state vectors, aircraft tracks, airport arrivals/departures, and recent aircraft route legs |
| [OpenFreeMap](https://openfreemap.org/) | Dark vector map tiles and font glyphs rendered by MapLibre |
| [HexDB](https://hexdb.io/) | Aircraft registration, type code, model, manufacturer, and operator |
| [Planespotters.net](https://www.planespotters.net/) | Aircraft photos and photographer attribution |
| [AviationWeather.gov](https://aviationweather.gov/) | Live airport METAR observations |

### Operational Notes

- **Not for operational use.** ADS-B and third-party weather data may be delayed, incomplete, or inaccurate. FlightTracker is intended for educational and plane-spotting purposes, not flight planning, navigation, or air-traffic control.
- **Public API limits.** OpenSky's anonymous API is rate-limited. During a `429` cooldown, FlightTracker displays cached aircraft marked `CACHED`; data can be up to 30 minutes old until the feed recovers.
- **Data availability.** Airport arrivals/departures and recent route legs depend on OpenSky coverage and may show "Route unavailable" or an empty state. Missing photos or metadata fall back to the ICAO24 hex or country.
- **Alert permissions.** On Android 13 and newer, enabling Overhead Watch prompts for notification permission. Location access is optional and is used only on-device for recentering, nearest-hub sorting, `Overhead Now`, and `Overhead Watch`.
- **Privacy.** FlightTracker has no account system, advertising, analytics, or telemetry SDK. Saved data and preferences remain on-device, and network requests go directly to the public providers listed above. See the [Privacy Policy](PRIVACY.md) for full details. Aircraft photos remain the property of their photographers and are displayed with attribution.

### License

FlightTracker is released under the [MIT License](LICENSE). Third-party names, data, and imagery belong to their respective owners.

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose, Material 3, MapLibre Native, Room, and Jetpack Glance.</sub>
</div>
