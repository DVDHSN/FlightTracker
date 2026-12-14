package com.example.data.remote

import com.example.domain.model.AircraftMetadata
import com.example.domain.model.AirportFlight
import com.example.domain.model.MetarReport
import com.squareup.moshi.JsonReader
import okio.Buffer

object AviationParsers {

    fun parseHexDbAircraft(icao24: String, json: String): AircraftMetadata? {
        if (json.isBlank()) return null
        return try {
            val reader = JsonReader.of(Buffer().writeUtf8(json))
            var registration: String? = null
            var typeCode: String? = null
            var modelName: String? = null
            var manufacturer: String? = null
            var operatorName: String? = null
            var operatorCode: String? = null

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "Registration" -> registration = reader.nextStringOrNull()
                    "ICAOTypeCode" -> typeCode = reader.nextStringOrNull()
                    "Type" -> modelName = reader.nextStringOrNull()
                    "Manufacturer" -> manufacturer = reader.nextStringOrNull()
                    "RegisteredOwners" -> operatorName = reader.nextStringOrNull()
                    "OperatorFlagCode" -> operatorCode = reader.nextStringOrNull()
                    else -> reader.skipValue()
                }
            }
            reader.endObject()

            if (registration == null && modelName == null && operatorName == null && typeCode == null) {
                null
            } else {
                AircraftMetadata(
                    icao24 = icao24.lowercase(),
                    registration = registration?.takeIf { it.isNotBlank() },
                    typeCode = typeCode?.takeIf { it.isNotBlank() },
                    modelName = modelName?.takeIf { it.isNotBlank() },
                    manufacturer = manufacturer?.takeIf { it.isNotBlank() },
                    operatorName = operatorName?.takeIf { it.isNotBlank() },
                    operatorCode = operatorCode?.takeIf { it.isNotBlank() }
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    fun parsePlanespottersPhoto(json: String): Pair<String, String?>? {
        if (json.isBlank()) return null
        return try {
            val reader = JsonReader.of(Buffer().writeUtf8(json))
            var foundUrl: String? = null
            var photographer: String? = null

            reader.beginObject()
            while (reader.hasNext()) {
                if (reader.nextName() == "photos" && reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                    reader.beginArray()
                    if (reader.hasNext() && reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "thumbnail_large" -> {
                                    val src = readThumbnailSrc(reader)
                                    if (src != null) foundUrl = src
                                }
                                "thumbnail" -> {
                                    val src = readThumbnailSrc(reader)
                                    if (foundUrl == null && src != null) foundUrl = src
                                }
                                "photographer" -> photographer = reader.nextStringOrNull()
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()
                    }
                    while (reader.hasNext()) reader.skipValue()
                    reader.endArray()
                } else {
                    reader.skipValue()
                }
            }
            reader.endObject()
            foundUrl?.let { it to photographer }
        } catch (_: Exception) {
            null
        }
    }

    private fun readThumbnailSrc(reader: JsonReader): String? {
        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
            reader.skipValue()
            return null
        }
        var src: String? = null
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "src" -> src = reader.nextStringOrNull()
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return src
    }

    fun parseMetarResponse(json: String): List<MetarReport> {
        if (json.isBlank()) return emptyList()
        return try {
            val reader = JsonReader.of(Buffer().writeUtf8(json))
            if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) return emptyList()
            val results = mutableListOf<MetarReport>()
            reader.beginArray()
            while (reader.hasNext()) {
                if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
                    reader.skipValue()
                    continue
                }
                var icaoId: String? = null
                var rawOb: String? = null
                var fltCat: String? = null
                var temp: Double? = null
                var dewp: Double? = null
                var wdir: Int? = null
                var wspd: Int? = null
                var wgst: Int? = null
                var visib: String? = null
                var altim: Double? = null
                var wxString: String? = null
                var obsTime: Long? = null

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "icaoId" -> icaoId = reader.nextStringOrNull()
                        "rawOb" -> rawOb = reader.nextStringOrNull()
                        "fltCat" -> fltCat = reader.nextStringOrNull()
                        "temp" -> temp = reader.nextDoubleOrNull()
                        "dewp" -> dewp = reader.nextDoubleOrNull()
                        "wdir" -> wdir = reader.nextIntOrNull()
                        "wspd" -> wspd = reader.nextIntOrNull()
                        "wgst" -> wgst = reader.nextIntOrNull()
                        "visib" -> visib = reader.nextScalarAsStringOrNull()
                        "altim" -> altim = reader.nextDoubleOrNull()
                        "wxString" -> wxString = reader.nextStringOrNull()
                        "obsTime" -> obsTime = reader.nextLongOrNull()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                if (!icaoId.isNullOrBlank() && !rawOb.isNullOrBlank()) {
                    results.add(
                        MetarReport(
                            icaoId = icaoId.uppercase(),
                            rawOb = rawOb,
                            flightCategory = fltCat,
                            tempC = temp,
                            dewpointC = dewp,
                            windDirDeg = wdir,
                            windSpeedKt = wspd,
                            windGustKt = wgst,
                            visibilityStr = visib,
                            altimeterHpa = altim,
                            wxString = wxString,
                            obsTimeSec = obsTime
                        )
                    )
                }
            }
            reader.endArray()
            results
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseOpenSkyFlights(json: String, isDeparture: Boolean): List<AirportFlight> {
        if (json.isBlank()) return emptyList()
        return try {
            val reader = JsonReader.of(Buffer().writeUtf8(json))
            if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) return emptyList()
            val list = mutableListOf<AirportFlight>()
            reader.beginArray()
            while (reader.hasNext()) {
                if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
                    reader.skipValue()
                    continue
                }
                var icao24 = ""
                var callsign = ""
                var dep: String? = null
                var arr: String? = null
                var firstSeen = 0L
                var lastSeen = 0L

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "icao24" -> icao24 = reader.nextStringOrNull()?.lowercase().orEmpty()
                        "callsign" -> callsign = reader.nextStringOrNull()?.trim().orEmpty()
                        "estDepartureAirport" -> dep = reader.nextStringOrNull()?.takeIf { it.isNotBlank() }
                        "estArrivalAirport" -> arr = reader.nextStringOrNull()?.takeIf { it.isNotBlank() }
                        "firstSeen" -> firstSeen = reader.nextLongOrNull() ?: 0L
                        "lastSeen" -> lastSeen = reader.nextLongOrNull() ?: 0L
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (icao24.isNotBlank()) {
                    list.add(
                        AirportFlight(
                            icao24 = icao24,
                            callsign = callsign.ifBlank { icao24.uppercase() },
                            estDepartureAirport = dep,
                            estArrivalAirport = arr,
                            firstSeenSec = firstSeen,
                            lastSeenSec = lastSeen,
                            isDeparture = isDeparture
                        )
                    )
                }
            }
            reader.endArray()
            list.sortedByDescending { it.lastSeenSec }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun JsonReader.nextStringOrNull(): String? {
        return when (peek()) {
            JsonReader.Token.NULL -> {
                nextNull<Unit>()
                null
            }
            JsonReader.Token.STRING -> nextString()
            else -> {
                skipValue()
                null
            }
        }
    }

    private fun JsonReader.nextScalarAsStringOrNull(): String? {
        return when (peek()) {
            JsonReader.Token.NULL -> {
                nextNull<Unit>()
                null
            }
            JsonReader.Token.STRING -> nextString()
            JsonReader.Token.NUMBER -> nextString()
            else -> {
                skipValue()
                null
            }
        }
    }

    private fun JsonReader.nextDoubleOrNull(): Double? {
        return when (peek()) {
            JsonReader.Token.NULL -> {
                nextNull<Unit>()
                null
            }
            JsonReader.Token.NUMBER -> nextDouble()
            JsonReader.Token.STRING -> nextString().toDoubleOrNull()
            else -> {
                skipValue()
                null
            }
        }
    }

    private fun JsonReader.nextIntOrNull(): Int? = nextDoubleOrNull()?.toInt()

    private fun JsonReader.nextLongOrNull(): Long? {
        return when (peek()) {
            JsonReader.Token.NULL -> {
                nextNull<Unit>()
                null
            }
            JsonReader.Token.NUMBER -> nextLong()
            JsonReader.Token.STRING -> nextString().toLongOrNull()
            else -> {
                skipValue()
                null
            }
        }
    }
}
