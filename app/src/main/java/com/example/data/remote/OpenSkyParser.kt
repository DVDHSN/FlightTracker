package com.example.data.remote

import com.example.domain.model.AircraftState
import com.example.domain.model.TrackPoint
import com.squareup.moshi.JsonReader
import okio.Buffer

object OpenSkyParser {

    fun parseStatesResponse(jsonString: String): List<AircraftState> {
        if (jsonString.isBlank()) return emptyList()
        val result = ArrayList<AircraftState>()
        val reader = JsonReader.of(Buffer().writeUtf8(jsonString))
        reader.isLenient = true

        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return emptyList()
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "states" -> {
                    if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                parseStateRow(reader)?.let { result.add(it) }
                            } else {
                                reader.skipValue()
                            }
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return result
    }

    private fun parseStateRow(reader: JsonReader): AircraftState? {
        var icao24: String? = null
        var callsign: String? = null
        var originCountry = "Unknown"
        var timePosition: Long? = null
        var lastContact: Long? = null
        var lon: Double? = null
        var lat: Double? = null
        var baroAlt: Double? = null
        var onGround = false
        var velocity: Double? = null
        var trueTrack: Double? = null
        var verticalRate: Double? = null
        var geoAlt: Double? = null
        var squawk: String? = null

        var index = 0
        reader.beginArray()
        while (reader.hasNext()) {
            when (index) {
                0 -> icao24 = reader.nextStringOrNull()?.lowercase()
                1 -> callsign = reader.nextStringOrNull()?.trim()?.takeIf { it.isNotEmpty() }
                2 -> originCountry = reader.nextStringOrNull() ?: "Unknown"
                3 -> timePosition = reader.nextLongOrNull()
                4 -> lastContact = reader.nextLongOrNull()
                5 -> lon = reader.nextDoubleOrNull()
                6 -> lat = reader.nextDoubleOrNull()
                7 -> baroAlt = reader.nextDoubleOrNull()
                8 -> onGround = reader.nextBooleanOrFalse()
                9 -> velocity = reader.nextDoubleOrNull()
                10 -> trueTrack = reader.nextDoubleOrNull()
                11 -> verticalRate = reader.nextDoubleOrNull()
                13 -> geoAlt = reader.nextDoubleOrNull()
                14 -> squawk = reader.nextStringOrNull()
                else -> reader.skipValue()
            }
            index++
        }
        reader.endArray()

        if (icao24 == null || lat == null || lon == null) return null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null

        return AircraftState(
            icao24 = icao24,
            callsign = callsign,
            originCountry = originCountry,
            timePositionSec = timePosition,
            lastContactSec = lastContact ?: (System.currentTimeMillis() / 1000L),
            longitude = lon,
            latitude = lat,
            baroAltitudeMeters = baroAlt,
            geoAltitudeMeters = geoAlt,
            onGround = onGround,
            velocityMps = velocity,
            trueTrackDeg = trueTrack,
            verticalRateMps = verticalRate,
            squawk = squawk,
            isFromCache = false
        )
    }

    fun parseTrackResponse(jsonString: String): List<TrackPoint> {
        if (jsonString.isBlank()) return emptyList()
        val points = ArrayList<TrackPoint>()
        val reader = JsonReader.of(Buffer().writeUtf8(jsonString))
        reader.isLenient = true

        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return emptyList()
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "path" -> {
                    if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                parseTrackPoint(reader)?.let { points.add(it) }
                            } else {
                                reader.skipValue()
                            }
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return points
    }

    private fun parseTrackPoint(reader: JsonReader): TrackPoint? {
        var ts: Long? = null
        var lat: Double? = null
        var lon: Double? = null
        var alt: Double? = null
        var track: Double? = null

        var index = 0
        reader.beginArray()
        while (reader.hasNext()) {
            when (index) {
                0 -> ts = reader.nextLongOrNull()
                1 -> lat = reader.nextDoubleOrNull()
                2 -> lon = reader.nextDoubleOrNull()
                3 -> alt = reader.nextDoubleOrNull()
                4 -> track = reader.nextDoubleOrNull()
                else -> reader.skipValue()
            }
            index++
        }
        reader.endArray()

        if (ts == null || lat == null || lon == null) return null
        return TrackPoint(ts, lat, lon, alt, track)
    }

    private fun JsonReader.nextStringOrNull(): String? {
        return if (peek() == JsonReader.Token.NULL) {
            nextNull<Unit>()
            null
        } else {
            nextString().takeIf { it.isNotEmpty() && it != "null" }
        }
    }

    private fun JsonReader.nextDoubleOrNull(): Double? {
        return if (peek() == JsonReader.Token.NULL) {
            nextNull<Unit>()
            null
        } else {
            val v = nextDouble()
            if (v.isNaN() || v.isInfinite()) null else v
        }
    }

    private fun JsonReader.nextLongOrNull(): Long? {
        return if (peek() == JsonReader.Token.NULL) {
            nextNull<Unit>()
            null
        } else {
            nextDouble().toLong()
        }
    }

    private fun JsonReader.nextBooleanOrFalse(): Boolean {
        return if (peek() == JsonReader.Token.NULL) {
            nextNull<Unit>()
            false
        } else {
            nextBoolean()
        }
    }
}
