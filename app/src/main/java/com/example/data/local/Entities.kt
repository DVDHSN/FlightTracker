package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.RecentSearchItem
import com.example.domain.model.RecentlyViewedItem
import com.example.domain.model.SavedAircraftItem
import com.example.domain.model.SavedRegion

@Entity(tableName = "airports")
data class AirportEntity(
    @PrimaryKey val code: String,
    val iata: String,
    val icao: String,
    val name: String,
    val city: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val runwayHeadingDeg: Float,
    val isMajorHub: Boolean,
    val airportTier: Int = if (isMajorHub) 1 else 3
) {
    fun toDomain() = Airport(
        iata = iata,
        icao = icao,
        name = name,
        city = city,
        country = country,
        latitude = latitude,
        longitude = longitude,
        runwayHeadingDeg = runwayHeadingDeg,
        isMajorHub = isMajorHub,
        airportTier = airportTier
    )
}

@Entity(tableName = "saved_aircraft")
data class SavedAircraftEntity(
    @PrimaryKey val icao24: String,
    val callsign: String,
    val originCountry: String,
    val savedAtMillis: Long
) {
    fun toDomain() = SavedAircraftItem(icao24, callsign, originCountry, savedAtMillis)
}

@Entity(tableName = "saved_airports")
data class SavedAirportEntity(
    @PrimaryKey val iata: String,
    val savedAtMillis: Long
)

@Entity(tableName = "saved_regions")
data class SavedRegionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Float,
    val savedAtMillis: Long
) {
    fun toDomain() = SavedRegion(id, name, centerLat, centerLon, zoom, savedAtMillis)
}

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val timestampMillis: Long
) {
    fun toDomain() = RecentSearchItem(query, timestampMillis)
}

@Entity(tableName = "recently_viewed")
data class RecentlyViewedEntity(
    @PrimaryKey val icao24: String,
    val callsign: String,
    val subtitle: String,
    val viewedAtMillis: Long
) {
    fun toDomain() = RecentlyViewedItem(icao24, callsign, subtitle, viewedAtMillis)
}

@Entity(tableName = "cached_aircraft")
data class CachedAircraftEntity(
    @PrimaryKey val icao24: String,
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
    val cachedAtMillis: Long
) {
    fun toDomain() = AircraftState(
        icao24 = icao24,
        callsign = callsign,
        originCountry = originCountry,
        timePositionSec = timePositionSec,
        lastContactSec = lastContactSec,
        longitude = longitude,
        latitude = latitude,
        baroAltitudeMeters = baroAltitudeMeters,
        geoAltitudeMeters = geoAltitudeMeters,
        onGround = onGround,
        velocityMps = velocityMps,
        trueTrackDeg = trueTrackDeg,
        verticalRateMps = verticalRateMps,
        squawk = squawk,
        isFromCache = true
    )

    companion object {
        fun fromDomain(state: AircraftState, cachedAtMillis: Long) = CachedAircraftEntity(
            icao24 = state.icao24,
            callsign = state.callsign,
            originCountry = state.originCountry,
            timePositionSec = state.timePositionSec,
            lastContactSec = state.lastContactSec,
            longitude = state.longitude,
            latitude = state.latitude,
            baroAltitudeMeters = state.baroAltitudeMeters,
            geoAltitudeMeters = state.geoAltitudeMeters,
            onGround = state.onGround,
            velocityMps = state.velocityMps,
            trueTrackDeg = state.trueTrackDeg,
            verticalRateMps = state.verticalRateMps,
            squawk = state.squawk,
            cachedAtMillis = cachedAtMillis
        )
    }
}

@Entity(tableName = "aircraft_metadata")
data class AircraftMetadataEntity(
    @PrimaryKey val icao24: String,
    val registration: String?,
    val typeCode: String?,
    val modelName: String?,
    val manufacturer: String?,
    val operatorName: String?,
    val operatorCode: String?,
    val photoUrl: String?,
    val photoCredit: String?,
    val fetchedAtMillis: Long
) {
    fun toDomain() = com.example.domain.model.AircraftMetadata(
        icao24 = icao24,
        registration = registration,
        typeCode = typeCode,
        modelName = modelName,
        manufacturer = manufacturer,
        operatorName = operatorName,
        operatorCode = operatorCode,
        photoUrl = photoUrl,
        photoCredit = photoCredit,
        fetchedAtMillis = fetchedAtMillis
    )

    companion object {
        fun fromDomain(meta: com.example.domain.model.AircraftMetadata) = AircraftMetadataEntity(
            icao24 = meta.icao24.lowercase(),
            registration = meta.registration,
            typeCode = meta.typeCode,
            modelName = meta.modelName,
            manufacturer = meta.manufacturer,
            operatorName = meta.operatorName,
            operatorCode = meta.operatorCode,
            photoUrl = meta.photoUrl,
            photoCredit = meta.photoCredit,
            fetchedAtMillis = meta.fetchedAtMillis
        )
    }
}

@Entity(tableName = "metar_cache")
data class MetarCacheEntity(
    @PrimaryKey val icaoId: String,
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
    val fetchedAtMillis: Long
) {
    fun toDomain() = com.example.domain.model.MetarReport(
        icaoId = icaoId,
        rawOb = rawOb,
        flightCategory = flightCategory,
        tempC = tempC,
        dewpointC = dewpointC,
        windDirDeg = windDirDeg,
        windSpeedKt = windSpeedKt,
        windGustKt = windGustKt,
        visibilityStr = visibilityStr,
        altimeterHpa = altimeterHpa,
        wxString = wxString,
        obsTimeSec = obsTimeSec,
        fetchedAtMillis = fetchedAtMillis
    )

    companion object {
        fun fromDomain(report: com.example.domain.model.MetarReport) = MetarCacheEntity(
            icaoId = report.icaoId.uppercase(),
            rawOb = report.rawOb,
            flightCategory = report.flightCategory,
            tempC = report.tempC,
            dewpointC = report.dewpointC,
            windDirDeg = report.windDirDeg,
            windSpeedKt = report.windSpeedKt,
            windGustKt = report.windGustKt,
            visibilityStr = report.visibilityStr,
            altimeterHpa = report.altimeterHpa,
            wxString = report.wxString,
            obsTimeSec = report.obsTimeSec,
            fetchedAtMillis = report.fetchedAtMillis
        )
    }
}

@Entity(tableName = "spotted_logs")
data class SpottedLogEntity(
    @PrimaryKey val id: String,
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
) {
    fun toDomain() = com.example.domain.model.SpottedAircraftLog(
        id = id,
        icao24 = icao24,
        callsign = callsign,
        registration = registration,
        typeCode = typeCode,
        modelName = modelName,
        operatorName = operatorName,
        originCountry = originCountry,
        photoUrl = photoUrl,
        distanceNm = distanceNm,
        altitudeMeters = altitudeMeters,
        spottedAtMillis = spottedAtMillis
    )

    companion object {
        fun fromDomain(log: com.example.domain.model.SpottedAircraftLog) = SpottedLogEntity(
            id = log.id,
            icao24 = log.icao24.lowercase(),
            callsign = log.callsign,
            registration = log.registration,
            typeCode = log.typeCode,
            modelName = log.modelName,
            operatorName = log.operatorName,
            originCountry = log.originCountry,
            photoUrl = log.photoUrl,
            distanceNm = log.distanceNm,
            altitudeMeters = log.altitudeMeters,
            spottedAtMillis = log.spottedAtMillis
        )
    }
}
