package com.example.domain.model

import kotlin.math.abs

object AircraftClassifier {

    private val heavyTypePrefixes = setOf(
        "A33", "A34", "A35", "A38", "B74", "B76", "B77", "B78", "B75", "A30", "A31", "MD1", "DC1", "IL9", "AN1", "C5M", "C17"
    )
    private val regionalPrefixes = setOf(
        "E17", "E19", "E14", "E13", "CRJ", "AT7", "AT4", "DH8", "DHC", "SF3", "BCS", "A22", "F70", "F10"
    )
    private val heliPrefixes = setOf(
        "H12", "H13", "H14", "H16", "H17", "H21", "H22", "EC3", "EC4", "EC5", "EC7", "R22", "R44", "R66",
        "B06", "B40", "B41", "B42", "S76", "S92", "AW1", "A10", "A13", "A16", "A18", "UH1", "UH6", "NH9"
    )
    private val militaryPrefixes = setOf("RCH", "NATO", "RRR", "CNV", "HKY", "CFC", "GAF", "FAF", "IAF", "ASY", "KIW", "DUKE")

    fun classify(aircraft: AircraftState, metadata: AircraftMetadata?): AircraftCategory {
        val type = metadata?.typeCode?.uppercase()?.trim().orEmpty()
        val model = metadata?.modelName?.uppercase().orEmpty()
        val callsign = aircraft.displayCallsign.uppercase()

        if (type.isNotEmpty()) {
            val prefix3 = type.take(3)
            when {
                heliPrefixes.contains(prefix3) || model.contains("HELI") || model.contains("ROBINSON") || model.contains("SIKORSKY") ->
                    return AircraftCategory.HELI
                heavyTypePrefixes.contains(prefix3) || model.contains("A380") || model.contains("A350") || model.contains("777") || model.contains("787") || model.contains("747") ->
                    return AircraftCategory.HEAVY
                regionalPrefixes.contains(prefix3) || model.contains("ATR") || model.contains("DASH") || model.contains("CRJ") || model.contains("E19") || model.contains("E17") ->
                    return AircraftCategory.REGIONAL
                type.startsWith("A32") || type.startsWith("A31") || type.startsWith("B73") || type.startsWith("B38") || type.startsWith("B39") ->
                    return AircraftCategory.NARROWBODY
            }
        }

        if (militaryPrefixes.any { callsign.startsWith(it) }) {
            return AircraftCategory.MILITARY_GOV
        }

        val speedKt = (aircraft.velocityMps ?: 0.0) * 1.94384
        val altM = aircraft.effectiveAltitudeMeters ?: 0.0
        return when {
            !aircraft.onGround && speedKt in 20.0..135.0 && altM < 2600.0 && callsign.length <= 6 ->
                AircraftCategory.GENERAL
            !aircraft.onGround && speedKt > 430.0 && altM > 10200.0 ->
                AircraftCategory.HEAVY
            !aircraft.onGround && speedKt > 240.0 ->
                AircraftCategory.NARROWBODY
            else -> AircraftCategory.GENERAL
        }
    }
}

object FlightAnalyzer {

    fun detectAnomalies(
        aircraftList: List<AircraftState>,
        sessionTrails: Map<String, List<TrackPoint>>,
        airports: List<Airport>
    ): Map<String, FlightAnomaly> {
        val result = HashMap<String, FlightAnomaly>()
        for (ac in aircraftList) {
            if (ac.onGround) continue

            val vRate = ac.verticalRateMps
            if (vRate != null && vRate <= -15.5) {
                result[ac.icao24] = FlightAnomaly(
                    icao24 = ac.icao24,
                    type = FlightAnomalyType.RAPID_DESCENT,
                    summary = "Rapid descent (${(vRate * 196.85).toInt()} fpm)"
                )
                continue
            }

            if (vRate != null && vRate >= 17.5) {
                result[ac.icao24] = FlightAnomaly(
                    icao24 = ac.icao24,
                    type = FlightAnomalyType.RAPID_CLIMB,
                    summary = "High climb rate (+${(vRate * 196.85).toInt()} fpm)"
                )
                continue
            }

            // Check holding pattern or go-around using recorded track
            val trail = sessionTrails[ac.icao24].orEmpty()
            if (trail.size >= 5) {
                val recent = trail.takeLast(8)
                var cumulativeTurn = 0.0
                for (i in 1 until recent.size) {
                    val h1 = recent[i - 1].trueTrackDeg ?: continue
                    val h2 = recent[i].trueTrackDeg ?: continue
                    var delta = ((h2 - h1 + 540.0) % 360.0) - 180.0
                    if (delta < -180.0) delta += 360.0
                    cumulativeTurn += abs(delta)
                }
                val spanNm = UnitFormatters.distanceNauticalMiles(
                    recent.first().latitude,
                    recent.first().longitude,
                    recent.last().latitude,
                    recent.last().longitude
                )
                if (cumulativeTurn >= 210.0 && spanNm <= 18.0) {
                    result[ac.icao24] = FlightAnomaly(
                        icao24 = ac.icao24,
                        type = FlightAnomalyType.HOLDING,
                        summary = "Orbiting / holding turn (${cumulativeTurn.toInt()}° over ${"%.1f".format(spanNm)} nm)"
                    )
                    continue
                }

                // Go-around check: descended low near airport then strong climb
                val alt = ac.effectiveAltitudeMeters ?: Double.MAX_VALUE
                if (alt in 120.0..1300.0 && (vRate ?: 0.0) > 6.5) {
                    val minAltInTrail = recent.mapNotNull { it.baroAltitudeMeters }.minOrNull() ?: alt
                    val nearAirport = airports.any { ap ->
                        abs(ap.latitude - ac.latitude) <= 0.15 &&
                            abs(ap.longitude - ac.longitude) <= 0.30 &&
                            UnitFormatters.distanceNauticalMiles(ap.latitude, ap.longitude, ac.latitude, ac.longitude) <= 6.5
                    }
                    if (nearAirport && minAltInTrail < 950.0) {
                        result[ac.icao24] = FlightAnomaly(
                            icao24 = ac.icao24,
                            type = FlightAnomalyType.GO_AROUND,
                            summary = "Low climb near airfield (+${((vRate ?: 0.0) * 196.85).toInt()} fpm)"
                        )
                    }
                }
            }
        }
        return result
    }
}
