# FlightTracker (SkyTrace)

A native Android live flight radar and aviation telemetry app built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MapLibre**, and **OpenFreeMap**.

---

## Features

- **Live Worldwide Radar (`LiveMapScreen`)**
  - Dark-obsidian **MapLibre + OpenFreeMap** vector map with 3D building extrusion, airport markers, distance range rings, overhead watch radius ring, and great-circle bearing/distance measurement.
  - Smooth dead-reckoning aircraft position interpolation paused cleanly during active pan/zoom gestures and off-map tabs to maintain 60fps.
  - Traffic filters (`All`, `Airborne`, `High Alt`, `Climbing`, `Descending`, `Heavy`, `Heli`, `Alerts 7xxx`) and instant callsign/ICAO24/airport search.
  - Track-Up mode, aircraft follow mode, and **Android Picture-in-Picture (PiP)** support (`MainActivity`) when tracking a flight.

- **Instant Search & Airspace Discovery (`SearchScreen`)**
  - Search by callsign, registration, ICAO24 hex, squawk, aircraft type, flight level (`FL350`), or airport IATA/ICAO/city.
  - Live `OVERHEAD NOW` telemetry card showing the closest airborne aircraft relative to your location or camera center.

- **Airports, METAR & Operations (`AirportsScreen`)**
  - Nearest hub card with interactive MapLibre runway/approach preview, live **METAR** weather strip (flight category pill, wind, visibility, QNH, toggleable raw observation), and arrivals/departures/nearby traffic board.

- **Saved Watchlist, Regions & Alerts (`SavedScreen`)**
  - Pin tracked flights, favorite airports, and custom map regions with lightweight Canvas radar previews.
  - **Overhead Watch** radius monitoring and emergency transponder squawk detection (`7500`, `7600`, `7700`) with system notifications (`AirspaceAlertNotifier`).

- **Aircraft & Flight Trail Replay (`AircraftDetailsScreen`, `FlightDetailsScreen`)**
  - HexDB airframe identification, Planespotters aircraft photography, recorded flight trail replay with interactive timeline scrubber, altitude sparkline, and recent OpenSky route lookup.

- **Home Screen Widgets (`Glance`)**
  - Radar watchlist summary widget (`SkyTraceGlanceWidget`) and hub airport METAR/crosswind widget (`AirportWeatherGlanceWidget`).

---

## Architecture

The project follows **MVVM + Repository** architecture with unidirectional state flow:

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host + Picture-in-Picture lifecycle
├── alerts/
│   └── AirspaceAlertNotifier.kt     # Overhead watch & emergency squawk notifications
├── data/
│   ├── local/                       # Room database (airports, saved flights/regions, cache, METAR) + DataStore
│   ├── remote/                      # Retrofit/Moshi API services & response parsers
│   └── repository/                  # SkyTraceRepository, AircraftInterpolator
├── domain/model/                    # @Immutable domain models, UnitFormatters, AircraftClassifier, FlightAnalyzer
├── ui/
│   ├── SkyTraceApp.kt               # Type-safe Compose Navigation host & top-level state wiring
│   ├── SkyTraceViewModel.kt         # StateFlow pipelines, polling, interpolation & alert evaluation
│   ├── components/                  # Reusable Material 3 obsidian components & bottom bar
│   ├── map/                         # MapLibreRadarMap, MapLibreMiniMap, OpenFreeMapStyle, WorldGeometry
│   ├── screens/                     # LiveMapScreen, SearchScreen, AirportsScreen, SavedScreen, SettingsScreen, Details
│   └── theme/                       # Obsidian/Zinc/SignalOrange color scheme & typography
└── widget/                          # Jetpack Glance home screen widgets
```

---

## External Data Sources

- **OpenSky Network** — Live ADS-B state vectors, flight tracks, and airport arrival/departure boards.
- **OpenFreeMap** — Dark vector map tiles rendered via MapLibre Native.
- **HexDB** — Aircraft registration, type code, model, and operator lookup by ICAO24.
- **Planespotters.net** — Aircraft photography and photographer attribution.
- **AviationWeather.gov** — Live airport METAR observations.

---

## Building & Testing

```bash
# Compile debug APK
./gradlew :app:assembleDebug

# Run JVM unit & Robolectric tests
./gradlew :app:testDebugUnitTest
```
