package com.example.domain.model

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

enum class TrafficFilter(val label: String) {
    ALL("All"),
    AIRBORNE("Airborne"),
    HIGH_ALTITUDE("High Alt"),
    CLIMBING("Climbing"),
    DESCENDING("Descending"),
    EMERGENCY("Alerts 7xxx")
}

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
    val overheadWatchEnabled: Boolean = false,
    val overheadWatchRadiusNm: Int = 25,
    val squawkAlertsEnabled: Boolean = true
)

data class TrackPoint(
    val timestampSec: Long,
    val latitude: Double,
    val longitude: Double,
    val baroAltitudeMeters: Double?,
    val trueTrackDeg: Double?
)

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

data class AirportFlight(
    val icao24: String,
    val callsign: String,
    val estDepartureAirport: String?,
    val estArrivalAirport: String?,
    val firstSeenSec: Long,
    val lastSeenSec: Long,
    val isDeparture: Boolean
)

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

enum class AlertSeverity { EMERGENCY, WATCH, SAVED }

data class AirspaceAlert(
    val id: String,
    val title: String,
    val subtitle: String,
    val icao24: String,
    val severity: AlertSeverity,
    val timestampMillis: Long
)

data class Airport(
    val iata: String,
    val icao: String,
    val name: String,
    val city: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val runwayHeadingDeg: Float = 90f,
    val isMajorHub: Boolean = false
)

data class SavedAircraftItem(
    val icao24: String,
    val callsign: String,
    val originCountry: String,
    val savedAtMillis: Long
)

data class SavedRegion(
    val id: String,
    val name: String,
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Float,
    val savedAtMillis: Long
)

data class RecentSearchItem(
    val query: String,
    val timestampMillis: Long
)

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
        return "%.2f°%s · %.2f°%s".format(kotlin.math.abs(lat), latDir, kotlin.math.abs(lon), lonDir)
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
}
