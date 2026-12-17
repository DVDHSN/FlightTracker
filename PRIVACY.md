# Privacy Policy

**Effective date:** December 17, 2026

FlightTracker is an open-source Android application for viewing live ADS-B aircraft traffic, airport weather, and related aviation information. This policy explains what information the app processes, where it is stored, and which third parties receive network requests when you use the app.

If you have questions about this policy, please open an issue at [github.com/DVDHSN/FlightTracker/issues](https://github.com/DVDHSN/FlightTracker/issues).

## Summary

- FlightTracker does not require an account and does not collect, sell, or share personal information with the developer.
- The app contains no advertising, analytics, crash-reporting, or telemetry SDKs.
- Saved items, preferences, recent searches, and cached aviation data are stored locally on your device.
- Network requests are sent directly from your device to public third-party data providers to retrieve flight, map, weather, and aircraft data.
- Location access is optional and used only on-device to center the map and calculate nearby and overhead traffic.

## Information Stored on Your Device

FlightTracker stores the following information locally in the app's private storage (Room database and DataStore):

- Saved flights, airports, and map regions
- Recent searches and recently viewed items
- App preferences such as units, map layers, refresh interval, and Overhead Watch settings
- Cached aircraft positions, aircraft metadata, and airport weather observations
- Lightweight map previews for saved regions

This information is not transmitted to the developer. You can remove saved items within the app, clear the app's storage in Android settings, or uninstall the app to delete local data. Depending on your device and Android backup settings, local app data may be included in Android system backups controlled by your device or Google account settings.

## Network Requests and Third-Party Providers

FlightTracker does not operate a backend server. To display live data, the app connects directly from your device to the following public services over HTTPS:

| Provider | Purpose | Request data |
| --- | --- | --- |
| [OpenSky Network](https://opensky-network.org/) | Live ADS-B state vectors, aircraft tracks, airport arrivals/departures, and recent route data | Aircraft identifiers, airport codes, viewport bounding boxes, or time parameters relevant to the request |
| [OpenFreeMap](https://openfreemap.org/) | Dark vector map tiles and map label fonts | Map tile coordinates, font ranges, and the map viewport being displayed |
| [HexDB](https://hexdb.io/) | Aircraft registration, type, model, and operator metadata | Aircraft ICAO24 hex identifier |
| [Planespotters.net](https://www.planespotters.net/) | Aircraft photos and photographer attribution | Aircraft ICAO24 hex identifier and image requests |
| [AviationWeather.gov](https://aviationweather.gov/) | Airport METAR weather observations | Airport ICAO identifier |

As with any internet request, these providers receive your device's IP address and standard HTTP request information (such as a User-Agent header) needed to deliver the response. FlightTracker does not control how these third parties handle that information; their own privacy policies apply.

## Device Location

Location access (`ACCESS_COARSE_LOCATION` and `ACCESS_FINE_LOCATION`) is optional. If you grant permission and use the locate action, your location is used on-device to:

- Center the radar map
- Sort airports by distance and identify the nearest airport
- Calculate **Overhead Now** and **Overhead Watch** results

Your location is not sent to the developer or stored on a server. When the map is centered on your location, the resulting map viewport or bounding box may be included in requests to OpenSky Network and OpenFreeMap in the same way as any other map area you view. You can deny location permission or revoke it at any time in Android settings; without it, FlightTracker uses the current map center as its reference point.

## Notifications

On Android 13 and newer, FlightTracker requests notification permission only when needed for Overhead Watch or emergency-squawk alerts. Notifications are generated locally on your device from data already received by the app. FlightTracker does not use a push notification service and does not send notification tokens to the developer.

## Data Retention

Cached aircraft positions are refreshed during use and entries older than 30 minutes are pruned. Other locally stored information remains on your device until you delete it in the app, clear the app's storage, or uninstall the app, subject to Android system backup settings.

## Security

FlightTracker uses the Android app sandbox to isolate its local data and makes network requests over HTTPS. No method of electronic storage or transmission is completely secure, so absolute security cannot be guaranteed.

## Children's Privacy

FlightTracker is not directed at children under 13. The developer does not knowingly collect personal information from children.

## Changes to This Policy

This policy may be updated as the app changes. Updates will be published in this repository with a revised effective date.

## Contact

For privacy questions or requests, please open an issue at [github.com/DVDHSN/FlightTracker/issues](https://github.com/DVDHSN/FlightTracker/issues).
