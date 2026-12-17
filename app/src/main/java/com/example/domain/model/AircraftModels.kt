package com.example.domain.model

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class DataFreshness {
    LIVE,
    DELAYED,
    STALE,
    CACHED
}

enum class AltitudeUnit { FEET, METERS }
enum class SpeedUnit { KNOTS, KMH }
enum class DistanceUnit { NM, KM }
enum class ThemeMode(val label: String) { SYSTEM("System"), DARK("Dark"), LIGHT("Light") }

enum class TrafficFilter(val label: String) {
    ALL("All"),
    AIRBORNE("Airborne"),
    HIGH_ALTITUDE("High Alt"),
    CLIMBING("Climbing"),
    DESCENDING("Descending"),
    HEAVY("Heavy"),
    HELI("Heli"),
    EMERGENCY("Alerts 7xxx")
}

enum class AircraftCategory(val label: String) {
    HEAVY("Heavy"),
    NARROWBODY("Jet"),
    REGIONAL("Regional"),
    HELI("Helicopter"),
    MILITARY_GOV("Gov / Mil"),
    GENERAL("General")
}

@Immutable
data class UserPreferences(
    val altitudeUnit: AltitudeUnit = AltitudeUnit.FEET,
    val speedUnit: SpeedUnit = SpeedUnit.KNOTS,
    val distanceUnit: DistanceUnit = DistanceUnit.NM,
    val showFlightLabels: Boolean = true,
    val showDistanceRings: Boolean = true,
    val showFlightTrails: Boolean = true,
    val refreshIntervalSeconds: Int = 12,
    val radarSpectrumEnabled: Boolean = false,
    val terrain3dEnabled: Boolean = false,
    val trackUpEnabled: Boolean = false,
    val weatherRadarEnabled: Boolean = false,
    val sigmetOverlayEnabled: Boolean = false,
    val airspaceOverlayEnabled: Boolean = false,
    val overheadWatchEnabled: Boolean = false,
    val overheadWatchRadiusNm: Int = 25,
    val squawkAlertsEnabled: Boolean = true,
    val savedTakeoffAlertsEnabled: Boolean = true,
    val aircraftClusteringEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

@Immutable
data class TrackPoint(
    val timestampSec: Long,
    val latitude: Double,
    val longitude: Double,
    val baroAltitudeMeters: Double?,
    val trueTrackDeg: Double?
)

@Immutable
data class AircraftState(
    val icao24: String,
    val callsign: String?,
    val originCountry: String,
    val timePositionSec: Long?,
    val lastContactSec: Long,
    val longitude: Double,
    val latitude: Double,
    val baroAltitudeMeters: Double?,
    val geoAltitudeMeters: Double?,
    val onGround: Boolean,
    val velocityMps: Double?,
    val trueTrackDeg: Double?,
    val verticalRateMps: Double?,
    val squawk: String?,
    val isFromCache: Boolean = false
) {
    val displayCallsign: String
        get() = callsign?.trim()?.takeIf { it.isNotEmpty() } ?: icao24.uppercase()

    val effectiveAltitudeMeters: Double?
        get() = baroAltitudeMeters ?: geoAltitudeMeters

    val isEmergencySquawk: Boolean
        get() = squawk == "7500" || squawk == "7600" || squawk == "7700"

    fun freshness(nowEpochSec: Long = System.currentTimeMillis() / 1000L): DataFreshness {
        if (isFromCache) return DataFreshness.CACHED
        val posTime = timePositionSec ?: lastContactSec
        val ageSec = (nowEpochSec - posTime).coerceAtLeast(0L)
        return when {
            ageSec <= 35L -> DataFreshness.LIVE
            ageSec <= 120L -> DataFreshness.DELAYED
            else -> DataFreshness.STALE
        }
    }

    fun ageSeconds(nowEpochSec: Long = System.currentTimeMillis() / 1000L): Long {
        val posTime = timePositionSec ?: lastContactSec
        return (nowEpochSec - posTime).coerceAtLeast(0L)
    }
}

@Immutable
data class AircraftMetadata(
    val icao24: String,
    val registration: String? = null,
    val typeCode: String? = null,
    val modelName: String? = null,
    val manufacturer: String? = null,
    val operatorName: String? = null,
    val operatorCode: String? = null,
    val photoUrl: String? = null,
    val photoCredit: String? = null,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class AirportFlight(
    val icao24: String,
    val callsign: String,
    val estDepartureAirport: String?,
    val estArrivalAirport: String?,
    val firstSeenSec: Long,
    val lastSeenSec: Long,
    val isDeparture: Boolean
)

@Immutable
data class RouteAirportEndpoint(
    val icao: String? = null,
    val iata: String? = null,
    val name: String? = null,
    val city: String? = null,
    val country: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    val primaryCode: String
        get() = iata?.takeIf { it.isNotBlank() }
            ?: icao?.takeIf { it.isNotBlank() }
            ?: "—"

    val secondaryCode: String?
        get() = if (!iata.isNullOrBlank() && !icao.isNullOrBlank()) icao else null

    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null
}

@Immutable
data class FlightRoute(
    val icao24: String,
    val callsign: String? = null,
    val flightNumberIata: String? = null,
    val airlineName: String? = null,
    val origin: RouteAirportEndpoint? = null,
    val destination: RouteAirportEndpoint? = null,
    val departureTimeSec: Long? = null,
    val arrivalTimeSec: Long? = null,
    val source: String = "",
    val isHistoricalFallback: Boolean = false
) {
    val hasOrigin: Boolean
        get() = origin != null && (!origin.icao.isNullOrBlank() || !origin.iata.isNullOrBlank())

    val hasDestination: Boolean
        get() = destination != null && (!destination.icao.isNullOrBlank() || !destination.iata.isNullOrBlank())

    val hasAnyEndpoint: Boolean
        get() = hasOrigin || hasDestination

    val hasCompleteCoordinates: Boolean
        get() = origin?.hasCoordinates == true && destination?.hasCoordinates == true
}

@Immutable
data class MetarReport(
    val icaoId: String,
    val rawOb: String,
    val flightCategory: String?,
    val tempC: Double?,
    val dewpointC: Double?,
    val windDirDeg: Int?,
    val windSpeedKt: Int?,
    val windGustKt: Int?,
    val visibilityStr: String?,
    val altimeterHpa: Double?,
    val wxString: String?,
    val obsTimeSec: Long?,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class TafForecastPeriod(
    val timeFromSec: Long,
    val timeToSec: Long,
    val changeIndicator: String?,
    val windDirDeg: Int?,
    val windSpeedKt: Int?,
    val windGustKt: Int?,
    val visibilityStr: String?,
    val wxString: String?
)

data class TafReport(
    val icaoId: String,
    val rawTaf: String,
    val issueTimeSec: Long?,
    val periods: List<TafForecastPeriod>,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class SigmetPoint(
    val lat: Double,
    val lon: Double
)

data class SigmetAdvisory(
    val id: String,
    val type: String,
    val hazard: String,
    val severity: String?,
    val rawText: String,
    val coords: List<SigmetPoint>,
    val validTimeToSec: Long?
)

data class RunwayWindResult(
    val runwayIdent: String,
    val runwayHeadingDeg: Int,
    val headwindKt: Int,
    val crosswindKt: Int,
    val crosswindSide: String
)

enum class FlightAnomalyType(val label: String) {
    HOLDING("HOLDING"),
    RAPID_DESCENT("RAPID DESC"),
    RAPID_CLIMB("RAPID CLIMB"),
    GO_AROUND("GO-AROUND")
}

data class FlightAnomaly(
    val icao24: String,
    val type: FlightAnomalyType,
    val summary: String
)

enum class AlertSeverity { EMERGENCY, ANOMALY, WATCH, SAVED }

@Immutable
data class AirspaceAlert(
    val id: String,
    val title: String,
    val subtitle: String,
    val icao24: String,
    val severity: AlertSeverity,
    val timestampMillis: Long
)

@Immutable
data class Airport(
    val iata: String,
    val icao: String,
    val name: String,
    val city: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val runwayHeadingDeg: Float = 90f,
    val isMajorHub: Boolean = false,
    val airportTier: Int = if (isMajorHub) 1 else 3
) {
    val displayCode: String
        get() = iata.ifBlank { icao }
}

@Immutable
data class SavedAircraftItem(
    val icao24: String,
    val callsign: String,
    val originCountry: String,
    val savedAtMillis: Long
)

data class SpottedAircraftLog(
    val id: String,
    val icao24: String,
    val callsign: String,
    val registration: String?,
    val typeCode: String?,
    val modelName: String?,
    val operatorName: String?,
    val originCountry: String,
    val photoUrl: String?,
    val distanceNm: Double,
    val altitudeMeters: Double?,
    val spottedAtMillis: Long
)

@Immutable
data class SavedRegion(
    val id: String,
    val name: String,
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Float,
    val savedAtMillis: Long
)

@Immutable
data class RecentSearchItem(
    val query: String,
    val timestampMillis: Long
)

@Immutable
data class RecentlyViewedItem(
    val icao24: String,
    val callsign: String,
    val subtitle: String,
    val viewedAtMillis: Long
)

object UnitFormatters {
    fun formatAltitude(meters: Double?, unit: AltitudeUnit, onGround: Boolean = false): String {
        if (onGround) return "Ground"
        if (meters == null) return "—"
        return when (unit) {
            AltitudeUnit.FEET -> {
                val feet = (meters * 3.28084).roundToInt()
                "%,d ft".format(feet)
            }
            AltitudeUnit.METERS -> {
                "%,d m".format(meters.roundToInt())
            }
        }
    }

    fun formatSpeed(mps: Double?, unit: SpeedUnit): String {
        if (mps == null) return "—"
        return when (unit) {
            SpeedUnit.KNOTS -> {
                val kts = (mps * 1.94384).roundToInt()
                "$kts kts"
            }
            SpeedUnit.KMH -> {
                val kmh = (mps * 3.6).roundToInt()
                "$kmh km/h"
            }
        }
    }

    fun formatVerticalRate(mps: Double?, unit: AltitudeUnit): String {
        if (mps == null) return "—"
        return when (unit) {
            AltitudeUnit.FEET -> {
                val fpm = (mps * 196.850394).roundToInt()
                val sign = if (fpm > 0) "+" else ""
                "$sign$fpm fpm"
            }
            AltitudeUnit.METERS -> {
                val sign = if (mps > 0) "+" else ""
                "$sign%.1f m/s".format(mps)
            }
        }
    }

    fun formatHeading(deg: Double?): String {
        if (deg == null) return "—"
        val normalized = ((deg % 360.0) + 360.0) % 360.0
        val dirs = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val index = (((normalized + 11.25) / 22.5).toInt()) % 16
        return "${normalized.roundToInt()}° ${dirs[index]}"
    }

    fun formatHeadingShort(deg: Double?): String {
        if (deg == null) return "—"
        val normalized = ((deg % 360.0) + 360.0) % 360.0
        return "${normalized.roundToInt()}°"
    }

    fun formatDistance(nm: Double, unit: DistanceUnit): String {
        return when (unit) {
            DistanceUnit.NM -> {
                if (nm < 10.0) "%.1f nm".format(nm) else "${nm.roundToInt()} nm"
            }
            DistanceUnit.KM -> {
                val km = nm * 1.852
                if (km < 10.0) "%.1f km".format(km) else "${km.roundToInt()} km"
            }
        }
    }

    fun formatCoordinates(lat: Double, lon: Double): String {
        val latDir = if (lat >= 0) "N" else "S"
        val lonDir = if (lon >= 0) "E" else "W"
        return "%.2f°%s · %.2f°%s".format(abs(lat), latDir, abs(lon), lonDir)
    }

    fun formatRelativeTime(ageSec: Long): String {
        return when {
            ageSec < 10 -> "Just now"
            ageSec < 60 -> "${ageSec}s ago"
            ageSec < 3600 -> "${ageSec / 60}m ago"
            else -> "${ageSec / 3600}h ago"
        }
    }

    fun distanceNauticalMiles(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        val km = earthRadiusKm * c
        return km / 1.852
    }

    fun initialBearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun formatEte(distanceNm: Double, velocityMps: Double?): String {
        val kts = (velocityMps ?: return "—") * 1.94384
        if (kts < 20.0) return "—"
        val totalMinutes = ((distanceNm / kts) * 60.0).roundToInt().coerceAtLeast(1)
        val hrs = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
    }

    fun countWithinNm(
        centerLat: Double,
        centerLon: Double,
        aircraft: List<AircraftState>,
        radiusNm: Double
    ): Int {
        if (aircraft.isEmpty()) return 0
        val maxLatDeg = radiusNm / 60.0 + 0.05
        val cosLat = cos(Math.toRadians(centerLat)).coerceAtLeast(0.15)
        val maxLonDeg = (radiusNm / (60.0 * cosLat)) + 0.05
        var count = 0
        for (i in aircraft.indices) {
            val ac = aircraft[i]
            if (abs(ac.latitude - centerLat) > maxLatDeg) continue
            val dLon = abs(ac.longitude - centerLon)
            if (dLon > maxLonDeg && dLon < (360.0 - maxLonDeg)) continue
            if (distanceNauticalMiles(centerLat, centerLon, ac.latitude, ac.longitude) <= radiusNm) {
                count++
            }
        }
        return count
    }

    fun filterWithinNm(
        centerLat: Double,
        centerLon: Double,
        aircraft: List<AircraftState>,
        radiusNm: Double,
        limit: Int = Int.MAX_VALUE
    ): List<AircraftState> {
        if (aircraft.isEmpty()) return emptyList()
        val maxLatDeg = radiusNm / 60.0 + 0.05
        val cosLat = cos(Math.toRadians(centerLat)).coerceAtLeast(0.15)
        val maxLonDeg = (radiusNm / (60.0 * cosLat)) + 0.05
        val result = ArrayList<AircraftState>(minOf(32, aircraft.size))
        for (i in aircraft.indices) {
            val ac = aircraft[i]
            if (abs(ac.latitude - centerLat) > maxLatDeg) continue
            val dLon = abs(ac.longitude - centerLon)
            if (dLon > maxLonDeg && dLon < (360.0 - maxLonDeg)) continue
            if (distanceNauticalMiles(centerLat, centerLon, ac.latitude, ac.longitude) <= radiusNm) {
                result.add(ac)
                if (result.size >= limit) break
            }
        }
        return result
    }

    /**
     * Evaluates headwind and crosswind components against the better headwind end of a bidirectional runway.
     */
    fun computeRunwayWind(
        runwayHeadingDeg: Float,
        windDirDeg: Int?,
        windSpeedKt: Int?
    ): RunwayWindResult? {
        if (windDirDeg == null || windSpeedKt == null) return null
        val hdgA = (((runwayHeadingDeg.roundToInt()) % 360) + 360) % 360
        val hdgB = (hdgA + 180) % 360

        fun diffSigned(target: Int, wind: Int): Double {
            var d = ((wind - target + 540) % 360) - 180
            if (d < -180) d += 360
            return d.toDouble()
        }

        val diffA = diffSigned(hdgA, windDirDeg)
        val diffB = diffSigned(hdgB, windDirDeg)
        val chosenHdg = if (abs(diffA) <= abs(diffB)) hdgA else hdgB
        val chosenDiff = if (chosenHdg == hdgA) diffA else diffB
        val rad = Math.toRadians(chosenDiff)
        val head = (windSpeedKt * cos(rad)).roundToInt()
        val crossRaw = windSpeedKt * sin(rad)
        val cross = abs(crossRaw).roundToInt()
        val side = when {
            cross == 0 -> ""
            crossRaw >= 0 -> "R"
            else -> "L"
        }
        val rwyNum = ((chosenHdg + 5) / 10).let { if (it == 0) 36 else if (it > 36) it - 36 else it }
        return RunwayWindResult(
            runwayIdent = "RWY %02d".format(rwyNum),
            runwayHeadingDeg = chosenHdg,
            headwindKt = head,
            crosswindKt = cross,
            crosswindSide = side
        )
    }
}
