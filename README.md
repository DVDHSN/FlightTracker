<div align="center">

# FlightTracker

**A native Android live flight radar, aircraft tracker, and airport companion.**

[![Download APK](https://img.shields.io/badge/Download-FlightTracker%20APK-FF5A1F?style=for-the-badge&logo=android&logoColor=white)](https://github.com/DVDHSN/FlightTracker/releases/latest)
[![Release](https://img.shields.io/github/v/release/DVDHSN/FlightTracker?style=flat-square&color=FF5A1F)](https://github.com/DVDHSN/FlightTracker/releases/latest)
[![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square)](https://developer.android.com/compose)
[![Maps](https://img.shields.io/badge/maps-MapLibre-295DAD?style=flat-square)](https://maplibre.org/)
[![Data](https://img.shields.io/badge/data-OpenSky%20ADS--B-FF4D2E?style=flat-square)](https://opensky-network.org/)

[Download](#download) · [Highlights](#highlights) · [Screenshots](#screenshots) · [Getting started](#getting-started) · [Usage](#usage) · [Architecture](#architecture) · [Data & limits](#data-sources--limits)

</div>

FlightTracker puts live ADS-B traffic on a dark, fast vector map and surrounds it with the details plane spotters actually want: aircraft telemetry, airframe metadata and photos, replayable tracks, airport weather and traffic boards, saved watchlists, and overhead or emergency-squawk alerts. It requires **no account and no API keys**. Saved items and preferences stay on the device.

---

## Download

<p align="center">
  <a href="https://github.com/DVDHSN/FlightTracker/releases/latest">
    <img src="https://img.shields.io/badge/Download%20APK-FlightTracker%20v1.0-FF5A1F?style=for-the-badge&logo=android&logoColor=white" alt="Download FlightTracker APK" height="44" />
  </a>
</p>

Prefer a ready-to-install build? Download the latest APK from **[GitHub Releases](https://github.com/DVDHSN/FlightTracker/releases/latest)**.

| Release | APK | Size | Requires |
| --- | --- | --- | --- |
| [FlightTracker v1.0](https://github.com/DVDHSN/FlightTracker/releases/tag/v1.0) | [`FlightTracker.apk`](https://github.com/DVDHSN/FlightTracker/releases/download/v1.0/FlightTracker.apk) | ~57 MB | Android 7.0+ (API 24) |

<details>
<summary><b>APK details &amp; verification</b></summary>

<br />

- **Package:** `com.aistudio.skytrace.vnkrqx`
- **Version:** `1.0` (version code `1`)
- **Size:** 59,307,301 bytes (~56.6 MiB)
- **SHA-256:** `A16D26B7743F0B5691123DFCAD7FBA4563AFF4AB507AFB078D4EE87212D2117A`
- **Signing:** FlightTracker release certificate (`CN=FlightTracker, OU=Android, O=FlightTracker, L=Kochi, ST=Kerala, C=IN`), RSA 2048-bit — APK Signature Scheme v2 verified.
- **Certificate SHA-256:** `55:30:41:EE:8F:37:23:4E:8F:83:35:76:FA:4A:CB:39:A5:A7:9B:0B:54:1A:6F:95:2B:82:2D:C2:F5:DD:AA:5A`
- **Permissions:** internet, network state, optional location, notifications, and widget support.

> If you previously installed the older debug-signed FlightTracker build, uninstall it first — this APK uses the release signing certificate and cannot update over the debug-signed install.

To install over USB instead of sideloading on the device:

```bash
adb install -r FlightTracker.apk
```

</details>

The source in this repository is ready to build in Android Studio or from the command line — see [Getting started](#getting-started).

---

## Highlights

### Live radar and aircraft tracking
- **MapLibre + OpenFreeMap** dark vector map with 3D building extrusions, airport markers, range rings, and an overhead-watch radius.
- **Live OpenSky state vectors** with zoomed-in viewport queries, dead-reckoning interpolation between polls, and clear `LIVE`, `DELAYED`, `STALE`, and `CACHED` freshness states.
- Traffic filters for `All`, `Airborne`, `High Alt`, `Climbing`, `Descending`, `Heavy`, `Heli`, and `Alerts 7xxx`.
- Toggleable flight trails, distance rings, flight labels, radar spectrum, 3D buildings, and overhead watch.
- **Follow mode**, **Track-Up** heading mode, a bearing/distance/ETE **measure tool**, and **Android Picture-in-Picture** while following a flight.
- Tap any aircraft for a live summary card, then open the full aircraft sheet or flight-details screen.

### Aircraft and flight details
- Registration, ICAO type code, model, operator, and hex identity from **HexDB**; aircraft photography and photographer credit from **Planespotters.net**.
- Live telemetry for altitude, speed, heading, vertical rate, squawk, and data age.
- **Flight trail replay** with an interactive timeline scrubber and altitude-profile chart, plus recent-route lookup from OpenSky.
- Mini-map and live radar snapshot in the aircraft sheet, with a quick action to jump to the aircraft on the live map.

### Search and airspace awareness
- Search across callsigns, registrations, ICAO24 hex codes, squawks, aircraft types, flight levels such as `FL350`, and airports by IATA, ICAO, city, or country.
- Dedicated `All`, `Flights`, `Airports`, and `Alerts` tabs, recent-search history, and clear empty states.
- **Overhead Now** card showing the closest airborne aircraft relative to your location or the current map center.

### Airports and weather
- Worldwide seeded airport directory with nearest-hub detection and search by IATA, ICAO, city, or country.
- Airport sheet with an interactive MapLibre runway/approach preview and live **METAR** strip: flight category, wind, visibility, temperature, QNH, and raw observation.
- Traffic board tabs for **Nearby**, **Arrivals**, and **Departures**, plus a one-tap jump to the airport on the live map.

### Saved items, alerts, and widgets
- Save flights, airports, and custom map regions; see nearby traffic counts and radar previews for saved regions.
- **Overhead Watch** with selectable radius, plus emergency-squawk detection for `7500`, `7600`, and `7700`, with system notifications where permitted.
- **Jetpack Glance** home-screen widgets: a radar traffic summary and an airport weather/crosswind widget.

### Design and controls
- Obsidian, zinc, and signal-orange Material 3 theme with monospaced telemetry, edge-to-edge layout, and a focused five-tab navigation bar.
- Units for altitude (`ft`/`m`), speed (`kts`/`km/h`), and distance (`nm`/`km`); map-display toggles; and `10s` / `15s` / `30s` refresh cadence.
- In-app **Data & Privacy** panel describing sources and local storage.

---

## Screenshots

<p align="center">
  <sub>Captured on Android at 980 × 2000. <b>Tap any screen to open it full-size.</b> Live traffic, telemetry, and weather vary by location and time.</sub>
</p>

### Live radar

<table align="center">
  <tr>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/01-radar-overview.jpg"><img src="public/assets/screenshots/01-radar-overview.jpg" width="240" alt="FlightTracker live radar map with aircraft markers, search bar, and alerts badge" /></a><br />
      <b>Live Radar Map</b><br />
      <sub>Full-screen dark OpenFreeMap radar with live aircraft markers, filter strip, search, and an alerts badge.</sub>
    </td>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/02-radar-layers.jpg"><img src="public/assets/screenshots/02-radar-layers.jpg" width="240" alt="FlightTracker radar map with the layers sheet open at the bottom" /></a><br />
      <b>Radar Layers</b><br />
      <sub>The bottom LAYERS sheet for trails, rings, labels, radar spectrum, 3D buildings, and Track-Up.</sub>
    </td>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/03-map-layers-alerts.jpg"><img src="public/assets/screenshots/03-map-layers-alerts.jpg" width="240" alt="FlightTracker map with layers panel open, 59 live flights, and 2 alerts" /></a><br />
      <b>Layers &amp; Live Alerts</b><br />
      <sub>Map layers panel open with 59 live aircraft tracked and 2 active alerts surfaced.</sub>
    </td>
  </tr>
</table>

### Aircraft & flight details

<table align="center">
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/04-flight-inspect.jpg"><img src="public/assets/screenshots/04-flight-inspect.jpg" width="270" alt="Selected CCA717 aircraft on the radar map with an Inspect card" /></a><br />
      <b>Selected Flight &amp; Quick Telemetry</b><br />
      <sub>Tap an aircraft to see its callsign, registration, type, quick telemetry, and Inspect / Follow actions right on the map.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/05-flight-live-sheet.jpg"><img src="public/assets/screenshots/05-flight-live-sheet.jpg" width="270" alt="Live aircraft sheet for CCA717 showing altitude, speed, heading, and vertical rate" /></a><br />
      <b>Live Aircraft Sheet</b><br />
      <sub>The CCA717 live sheet with altitude, speed, heading, vertical rate, squawk, and airframe identity.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/06-flight-details-replay.jpg"><img src="public/assets/screenshots/06-flight-details-replay.jpg" width="270" alt="Flight details screen for CCA717 with trail replay scrubber and altitude profile" /></a><br />
      <b>Flight Details &amp; Track Replay</b><br />
      <sub>An OpenFreeMap trail replay with a playback scrubber, telemetry summary, and climb/descent altitude profile.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/07-cached-aircraft-photo.jpg"><img src="public/assets/screenshots/07-cached-aircraft-photo.jpg" width="270" alt="Cached aircraft sheet for MAS146 with a Planespotters photo and attribution" /></a><br />
      <b>Cached Aircraft &amp; Photo Credit</b><br />
      <sub>Offline-capable cached state for MAS146 with airframe metadata, a Planespotters photo, and photographer credit.</sub>
    </td>
  </tr>
</table>

### Airports & weather

<table align="center">
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/08-airport-weather-sheet.jpg"><img src="public/assets/screenshots/08-airport-weather-sheet.jpg" width="270" alt="Singapore Changi airport sheet with VFR weather, wind, visibility, runway preview, and nearby traffic" /></a><br />
      <b>Airport Weather, Runway &amp; Nearby</b><br />
      <sub>SIN/WSSS with a VFR METAR strip, wind, visibility, temperature, QNH, interactive runway preview, and nearby traffic.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/09-airport-nearby.jpg"><img src="public/assets/screenshots/09-airport-nearby.jpg" width="270" alt="Kuala Lumpur airport Nearby traffic board" /></a><br />
      <b>Nearby Traffic Board</b><br />
      <sub>The KUL Nearby tab listing aircraft around Kuala Lumpur with speed and ground/airborne state.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/10-airport-arrivals.jpg"><img src="public/assets/screenshots/10-airport-arrivals.jpg" width="270" alt="Kuala Lumpur airport arrivals board" /></a><br />
      <b>Arrivals Board</b><br />
      <sub>Live arrivals for Kuala Lumpur (KUL) from the airport traffic board, backed by OpenSky.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/11-airport-departures.jpg"><img src="public/assets/screenshots/11-airport-departures.jpg" width="270" alt="Kuala Lumpur airport departures board" /></a><br />
      <b>Departures Board</b><br />
      <sub>Live departures for Kuala Lumpur (KUL) with the same board switching and empty-state handling.</sub>
    </td>
  </tr>
</table>

### Search & overhead

<table align="center">
  <tr>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/12-search-overhead-now.jpg"><img src="public/assets/screenshots/12-search-overhead-now.jpg" width="240" alt="FlightTracker search all tab with the Overhead Now card and live flight results" /></a><br />
      <b>Search &amp; Overhead Now</b><br />
      <sub>Unified search with the OVERHEAD NOW card highlighting the closest airborne aircraft and matching results below.</sub>
    </td>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/13-search-airports.jpg"><img src="public/assets/screenshots/13-search-airports.jpg" width="240" alt="FlightTracker airport search results for KUL, SIN, CGK, BKK, and more" /></a><br />
      <b>Airport Search</b><br />
      <sub>Instant airport matches by IATA, ICAO, city, or country — KUL, SIN, CGK, BKK, and beyond.</sub>
    </td>
    <td align="center" width="33%" valign="top">
      <a href="public/assets/screenshots/14-search-alerts-empty.jpg"><img src="public/assets/screenshots/14-search-alerts-empty.jpg" width="240" alt="FlightTracker alerts search tab showing an empty state" /></a><br />
      <b>Alerts Filter &amp; Empty State</b><br />
      <sub>The dedicated Alerts tab with a clear empty state when no alerts match the current search.</sub>
    </td>
  </tr>
</table>

### Saved & settings

<table align="center">
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/15-saved-overview.jpg"><img src="public/assets/screenshots/15-saved-overview.jpg" width="270" alt="FlightTracker Saved All tab with Overhead Watch alerts, tracked flights, and saved airports" /></a><br />
      <b>Saved Overview, Watch &amp; Airports</b><br />
      <sub>Overhead Watch with radius controls, live overhead alerts, tracked flights, and saved airports with live traffic counts.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/16-saved-regions.jpg"><img src="public/assets/screenshots/16-saved-regions.jpg" width="270" alt="FlightTracker Saved Regions tab with radar preview thumbnails" /></a><br />
      <b>Saved Regions</b><br />
      <sub>Pinned map regions with radar-preview thumbnails, nearby traffic counts, and a one-tap jump back to live radar.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/17-settings-units-display.jpg"><img src="public/assets/screenshots/17-settings-units-display.jpg" width="270" alt="FlightTracker settings for units and map display" /></a><br />
      <b>Settings: Units &amp; Map Display</b><br />
      <sub>Switch altitude, speed, and distance units and toggle map-display layers.</sub>
    </td>
    <td align="center" width="50%" valign="top">
      <a href="public/assets/screenshots/18-settings-alerts-polling.jpg"><img src="public/assets/screenshots/18-settings-alerts-polling.jpg" width="270" alt="FlightTracker settings for alerts and polling refresh cadence" /></a><br />
      <b>Settings: Alerts &amp; Polling</b><br />
      <sub>Overhead Watch radius, emergency-squawk alerts, notification permission, and 10s / 15s / 30s refresh cadence.</sub>
    </td>
  </tr>
</table>

---

## Getting started

### Requirements

- **Android Studio** with support for Android Gradle Plugin `9.1.1` (or a JDK 17+ installation and the Android SDK command-line tools).
- **Android SDK Platform 36** (`compileSdk` / `targetSdk` 36).
- An Android device or emulator running **Android 7.0 (API 24) or newer**.
- An internet connection for live traffic, maps, weather, and aircraft enrichment.

> No API key, account, `.env` file, or `google-services.json` is required. The app calls public endpoints directly.

### Install the released APK

1. Open the **[Releases](https://github.com/DVDHSN/FlightTracker/releases/latest)** page on your Android device (or download `FlightTracker.apk` on a computer). If you have an earlier debug-signed FlightTracker build installed, uninstall it first.
2. Allow installation from unknown apps when prompted, then open the APK to install it.
3. Launch **FlightTracker** and grant notifications/location only if you want overhead alerts and local recentering.

### Clone

```bash
git clone https://github.com/DVDHSN/FlightTracker.git
cd FlightTracker
```

### Run from Android Studio

1. Open the `FlightTracker` folder in Android Studio.
2. Let Gradle sync finish.
3. Select an API 24+ emulator or connected device and press **Run**.

### Build from the command line

The debug build is configured to use `debug.keystore` in the repository root. That file is gitignored, so create it once if it does not exist:

```bash
keytool -genkeypair -v -keystore debug.keystore -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
```

Then build and install the debug APK:

```bash
# macOS / Linux
./gradlew :app:assembleDebug

# Windows PowerShell / Command Prompt
.\gradlew.bat :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

<details>
<summary><b>Release build signing</b></summary>

<br />

Release signing reads all credentials from environment variables — nothing is stored in Gradle files:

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

Never commit keystores, private keys, or real passwords. `*.jks`, `*.keystore`, and `debug.keystore` are ignored by `.gitignore`. Back up the release keystore and its passwords securely — losing them prevents publishing updates to the same app installation.

</details>

### Tests

```bash
# JVM unit tests (parsers, formatters, classifiers, anomaly detection, interpolation)
./gradlew :app:testDebugUnitTest

# Instrumented tests on a connected device or emulator
./gradlew :app:connectedDebugAndroidTest
```

---

## Usage

| Tab | What you can do |
| --- | --- |
| **Map** | Pan and zoom the live radar, filter traffic, search callsigns/registrations/airports, and tap an aircraft to inspect or follow it. Open the layer button for trails, rings, labels, spectrum, 3D buildings, watch radius, Track-Up, and the measure tool. |
| **Search** | Search flights and airports, switch between `All`, `Flights`, `Airports`, and `Alerts`, and see the closest airborne traffic to your reference point in the **Overhead Now** card. |
| **Airports** | Find a hub by IATA, ICAO, city, or country, open its sheet for METAR weather and runway/traffic preview, and browse Nearby, Arrivals, and Departures. |
| **Saved** | Review Overhead Watch alerts, tracked flights, saved airports, and saved regions. Pin the current map view as a region and jump back to it later. |
| **Settings** | Switch units, control map layers, enable/disable emergency-squawk alerts, choose the refresh rate, and open **FlightTracker · Data & Privacy**. |

### Tips

- **Follow a flight:** Select an aircraft, tap **Follow**, and leave the app to enter Picture-in-Picture while the radar keeps tracking it.
- **Measure a route:** Open the map layers panel and choose **Measure**, then tap two or more points on the map to see distance, bearing, and (when following an aircraft) an ETE estimate.
- **Use my location:** Tap the locate button on the map and grant location access. Without permission, FlightTracker uses the camera center as its reference point for nearest-hub sorting, `Overhead Now`, and `Overhead Watch`.
- **Save flights and airports:** Use the bookmark controls in the aircraft/airport sheets. Saved flights appear in **Saved** and are listed under alerts while airborne; notifications are delivered when Overhead Watch is enabled, or immediately for emergency squawk alerts.

---

## Architecture

FlightTracker follows **MVVM + Repository** with unidirectional state flow:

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

MapLibre Native renders the radar map and airport previews using OpenFreeMap vector tiles; Glance renders the two home-screen widgets.

### Project layout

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

### Key implementation notes

- **State:** a single ViewModel exposes `StateFlow` streams; Compose screens collect them lifecycle-aware.
- **Polling:** the refresh loop uses the saved `10s` / `15s` / `30s` cadence (10 seconds by default, minimum 10 seconds). Bounded viewport queries are used when zoomed in; larger views request the global feed and prioritize the nearest 1,200 aircraft.
- **Interpolation:** `AircraftInterpolator` advances positions every second between network polls and pauses during active map gestures or when the map tab is not visible.
- **Resilience:** HTTP `429` responses honor OpenSky's `Retry-After` header, and the repository falls back to cached positions when the network is unavailable. Each refresh caches up to 300 aircraft, and cached entries older than 30 minutes are pruned.
- **Local data:** flights, airports, regions, recent searches, recent views, preferences, metadata, and METAR observations are stored with Room and DataStore.

---

## Data sources & limits

| Source | Used for |
| --- | --- |
| [OpenSky Network](https://opensky-network.org/) | Live ADS-B state vectors, aircraft tracks, airport arrivals/departures, and recent aircraft route legs |
| [OpenFreeMap](https://openfreemap.org/) | Dark vector map tiles and font glyphs rendered by MapLibre |
| [HexDB](https://hexdb.io/) | Aircraft registration, type code, model, manufacturer, and operator |
| [Planespotters.net](https://www.planespotters.net/) | Aircraft photos and photographer attribution |
| [AviationWeather.gov](https://aviationweather.gov/) | Live airport METAR observations |

### Good to know

- **Not for operational use.** ADS-B and third-party weather data can be delayed, incomplete, or inaccurate. FlightTracker is an educational and plane-spotting app, not a flight-planning, navigation, or air-traffic-control tool.
- **Public API limits apply.** OpenSky's anonymous API is rate-limited. During a `429` cooldown the app shows cached aircraft marked `CACHED`; values can therefore be up to 30 minutes old until the feed recovers.
- **Some fields are naturally sparse.** Airport arrivals/departures and recent route legs depend on OpenSky coverage and may show "Route unavailable" or an empty-state message. Missing photos or metadata fall back to the ICAO24 hex or country.
- **Overhead alerts need permission.** On Android 13+, enabling **Overhead Watch** prompts for notification permission. Location is optional and is used only on-device as the reference point for recentering, nearest-hub sorting, `Overhead Now`, and `Overhead Watch`.
- **Privacy.** There is no account, advertising, analytics, or telemetry SDK. Saved data and preferences remain on-device, and network requests go directly to the public providers listed above. Aircraft photos remain the property of their photographers and are shown with credit.
- **License.** This repository does not currently include a license file. Third-party names, data, and imagery belong to their respective owners.

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose, Material 3, MapLibre, Room, and Glance.</sub>
</div>
