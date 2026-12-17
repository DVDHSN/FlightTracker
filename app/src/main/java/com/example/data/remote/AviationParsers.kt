package com.example.data.remote

import com.example.domain.model.AircraftMetadata
import com.example.domain.model.AirportFlight
import com.example.domain.model.FlightRoute
import com.example.domain.model.MetarReport
import com.example.domain.model.RouteAirportEndpoint
import com.example.domain.model.SigmetAdvisory
import com.example.domain.model.SigmetPoint
import com.example.domain.model.TafForecastPeriod
import com.example.domain.model.TafReport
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

    fun parseTafResponse(json: String): List<TafReport> {
        if (json.isBlank()) return emptyList()
        return try {
            val reader = JsonReader.of(Buffer().writeUtf8(json))
            if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) return emptyList()
            val results = mutableListOf<TafReport>()
            reader.beginArray()
            while (reader.hasNext()) {
                if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
                    reader.skipValue()
                    continue
                }
                var icaoId: String? = null
                var rawTaf: String? = null
                var issueTime: Long? = null
                val periods = mutableListOf<TafForecastPeriod>()

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "icaoId" -> icaoId = reader.nextStringOrNull()
                        "rawTAF" -> rawTaf = reader.nextStringOrNull()
                        "issueTime" -> issueTime = reader.nextLongOrNull()
                        "fcsts" -> {
                            if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                        var tFrom = 0L
                                        var tTo = 0L
                                        var change: String? = null
                                        var wdir: Int? = null
                                        var wspd: Int? = null
                                        var wgst: Int? = null
                                        var visib: String? = null
                                        var wx: String? = null
                                        reader.beginObject()
                                        while (reader.hasNext()) {
                                            when (reader.nextName()) {
                                                "timeFrom" -> tFrom = reader.nextLongOrNull() ?: 0L
                                                "timeTo" -> tTo = reader.nextLongOrNull() ?: 0L
                                                "fcstChange" -> change = reader.nextStringOrNull()
                                                "wdir" -> wdir = reader.nextIntOrNull()
                                                "wspd" -> wspd = reader.nextIntOrNull()
                                                "wgst" -> wgst = reader.nextIntOrNull()
                                                "visib" -> visib = reader.nextScalarAsStringOrNull()
                                                "wxString" -> wx = reader.nextStringOrNull()
                                                else -> reader.skipValue()
                                            }
                                        }
                                        reader.endObject()
                                        periods.add(
                                            TafForecastPeriod(
                                                timeFromSec = tFrom,
                                                timeToSec = tTo,
                                                changeIndicator = change,
                                                windDirDeg = wdir,
                                                windSpeedKt = wspd,
                                                windGustKt = wgst,
                                                visibilityStr = visib,
                                                wxString = wx
                                            )
                                        )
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

                if (!icaoId.isNullOrBlank() && !rawTaf.isNullOrBlank()) {
                    results.add(
                        TafReport(
                            icaoId = icaoId.uppercase(),
                            rawTaf = rawTaf,
                            issueTimeSec = issueTime,
                            periods = periods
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

    fun parseSigmetsResponse(json: String): List<SigmetAdvisory> {
        if (json.isBlank()) return emptyList()
        return try {
            val reader = JsonReader.of(Buffer().writeUtf8(json))
            if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) return emptyList()
            val list = mutableListOf<SigmetAdvisory>()
            reader.beginArray()
            var index = 0
            while (reader.hasNext()) {
                if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
                    reader.skipValue()
                    continue
                }
                var type = "SIGMET"
                var hazard = "WEATHER"
                var severity: String? = null
                var raw = ""
                var validTo: Long? = null
                var seriesId: String? = null
                val coords = mutableListOf<SigmetPoint>()

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "airSigmetType" -> type = reader.nextStringOrNull() ?: type
                        "hazard" -> hazard = reader.nextStringOrNull() ?: hazard
                        "severity" -> severity = reader.nextScalarAsStringOrNull()
                        "rawAirSigmet" -> raw = reader.nextStringOrNull() ?: ""
                        "validTimeTo" -> validTo = reader.nextLongOrNull()
                        "seriesId" -> seriesId = reader.nextStringOrNull()
                        "coords" -> {
                            if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                        var lat: Double? = null
                                        var lon: Double? = null
                                        reader.beginObject()
                                        while (reader.hasNext()) {
                                            when (reader.nextName()) {
                                                "lat" -> lat = reader.nextDoubleOrNull()
                                                "lon" -> lon = reader.nextDoubleOrNull()
                                                else -> reader.skipValue()
                                            }
                                        }
                                        reader.endObject()
                                        if (lat != null && lon != null) {
                                            coords.add(SigmetPoint(lat, lon))
                                        }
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

                if (coords.size >= 3) {
                    list.add(
                        SigmetAdvisory(
                            id = seriesId ?: "sigmet_${index++}",
                            type = type.uppercase(),
                            hazard = hazard.uppercase(),
                            severity = severity,
                            rawText = raw,
                            coords = coords,
                            validTimeToSec = validTo
                        )
                    )
                }
            }
            reader.endArray()
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseRainViewerLatestTileUrl(json: String): String? {
        if (json.isBlank()) return null
        return try {
            val reader = JsonReader.of(Buffer().writeUtf8(json))
            var host: String? = null
            var latestPath: String? = null

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "host" -> host = reader.nextStringOrNull()
                    "radar" -> {
                        if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                            reader.beginObject()
                            while (reader.hasNext()) {
                                if (reader.nextName() == "past" && reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                    reader.beginArray()
                                    while (reader.hasNext()) {
                                        if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                            reader.beginObject()
                                            while (reader.hasNext()) {
                                                if (reader.nextName() == "path") {
                                                    latestPath = reader.nextStringOrNull() ?: latestPath
                                                } else {
                                                    reader.skipValue()
                                                }
                                            }
                                            reader.endObject()
                                        } else {
                                            reader.skipValue()
                                        }
                                    }
                                    reader.endArray()
                                } else {
                                    reader.skipValue()
                                }
                            }
                            reader.endObject()
                        } else {
                            reader.skipValue()
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()

            if (!host.isNullOrBlank() && !latestPath.isNullOrBlank()) {
                "${host.trimEnd('/')}$latestPath/256/{z}/{x}/{y}/2/1_1.png"
            } else null
        } catch (_: Exception) {
            null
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

    fun parseAdsbdbRoute(icao24: String, requestedCallsign: String, json: String): FlightRoute? {
        if (json.isBlank()) return null
        return try {
            val reader = JsonReader.of(Buffer().writeUtf8(json))
            if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return null

            var flightRoute: FlightRoute? = null
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "response" -> {
                        if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                            reader.beginObject()
                            while (reader.hasNext()) {
                                when (reader.nextName()) {
                                    "flightroute" -> {
                                        if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                            flightRoute = parseFlightRouteObject(
                                                reader = reader,
                                                icao24 = icao24,
                                                fallbackCallsign = requestedCallsign,
                                                source = "adsbdb.com"
                                            )
                                        } else {
                                            reader.skipValue()
                                        }
                                    }
                                    else -> reader.skipValue()
                                }
                            }
                            reader.endObject()
                        } else {
                            reader.skipValue()
                        }
                    }
                    "flightroute" -> {
                        if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                            flightRoute = parseFlightRouteObject(
                                reader = reader,
                                icao24 = icao24,
                                fallbackCallsign = requestedCallsign,
                                source = "adsbdb.com"
                            )
                        } else {
                            reader.skipValue()
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            flightRoute
        } catch (_: Exception) {
            null
        }
    }

    fun parseHexDbRoute(icao24: String, requestedCallsign: String, json: String): FlightRoute? {
        if (json.isBlank()) return null
        return try {
            val reader = JsonReader.of(Buffer().writeUtf8(json))
            if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return null

            var callsign: String? = null
            var flightNumberIata: String? = null
            var airlineName: String? = null
            var origin: RouteAirportEndpoint? = null
            var destination: RouteAirportEndpoint? = null
            var compactRoute: String? = null
            var hasError = false

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "error" -> {
                        hasError = true
                        reader.skipValue()
                    }
                    "callsign", "flight" -> callsign = reader.nextStringOrNull()?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                    "callsign_iata" -> flightNumberIata = reader.nextStringOrNull()?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                    "airline" -> {
                        airlineName = when (reader.peek()) {
                            JsonReader.Token.BEGIN_OBJECT -> parseAirlineName(reader)
                            JsonReader.Token.STRING -> reader.nextStringOrNull()?.trim()?.takeIf { it.isNotBlank() }
                            else -> {
                                reader.skipValue()
                                null
                            }
                        }
                    }
                    "origin" -> {
                        if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                            origin = parseRouteEndpointObject(reader)
                        } else {
                            reader.skipValue()
                        }
                    }
                    "destination" -> {
                        if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                            destination = parseRouteEndpointObject(reader)
                        } else {
                            reader.skipValue()
                        }
                    }
                    "route" -> compactRoute = reader.nextStringOrNull()?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()

            if (hasError) return null

            if (origin == null && destination == null && !compactRoute.isNullOrBlank()) {
                val legs = compactRoute.split("-", "/", " ").map { it.trim() }.filter { it.length in 3..4 }
                if (legs.size >= 2) {
                    val depCode = legs.first()
                    val arrCode = legs.last()
                    origin = endpointFromCode(depCode)
                    destination = endpointFromCode(arrCode)
                }
            }

            if (origin == null && destination == null) return null
            FlightRoute(
                icao24 = icao24.lowercase(),
                callsign = callsign ?: requestedCallsign.trim().uppercase().takeIf { it.isNotBlank() },
                flightNumberIata = flightNumberIata,
                airlineName = airlineName,
                origin = origin,
                destination = destination,
                source = "hexdb.io",
                isHistoricalFallback = false
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseFlightRouteObject(
        reader: JsonReader,
        icao24: String,
        fallbackCallsign: String,
        source: String
    ): FlightRoute? {
        var callsign: String? = null
        var callsignIata: String? = null
        var airlineName: String? = null
        var origin: RouteAirportEndpoint? = null
        var destination: RouteAirportEndpoint? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "callsign" -> callsign = reader.nextStringOrNull()?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                "callsign_iata" -> callsignIata = reader.nextStringOrNull()?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                "airline" -> {
                    airlineName = when (reader.peek()) {
                        JsonReader.Token.BEGIN_OBJECT -> parseAirlineName(reader)
                        JsonReader.Token.STRING -> reader.nextStringOrNull()?.trim()?.takeIf { it.isNotBlank() }
                        else -> {
                            reader.skipValue()
                            null
                        }
                    }
                }
                "origin" -> {
                    if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                        origin = parseRouteEndpointObject(reader)
                    } else {
                        reader.skipValue()
                    }
                }
                "destination" -> {
                    if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                        destination = parseRouteEndpointObject(reader)
                    } else {
                        reader.skipValue()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        if (origin == null && destination == null) return null
        return FlightRoute(
            icao24 = icao24.lowercase(),
            callsign = callsign ?: fallbackCallsign.trim().uppercase().takeIf { it.isNotBlank() },
            flightNumberIata = callsignIata,
            airlineName = airlineName,
            origin = origin,
            destination = destination,
            source = source,
            isHistoricalFallback = false
        )
    }

    private fun parseAirlineName(reader: JsonReader): String? {
        var name: String? = null
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "name" -> name = reader.nextStringOrNull()?.trim()?.takeIf { it.isNotBlank() }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return name
    }

    private fun parseRouteEndpointObject(reader: JsonReader): RouteAirportEndpoint? {
        var icao: String? = null
        var iata: String? = null
        var name: String? = null
        var city: String? = null
        var country: String? = null
        var latitude: Double? = null
        var longitude: Double? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "icao_code", "icao" -> icao = reader.nextStringOrNull()?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                "iata_code", "iata" -> iata = reader.nextStringOrNull()?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                "name" -> name = reader.nextStringOrNull()?.trim()?.takeIf { it.isNotBlank() }
                "municipality", "city" -> city = reader.nextStringOrNull()?.trim()?.takeIf { it.isNotBlank() }
                "country_name", "country" -> country = reader.nextStringOrNull()?.trim()?.takeIf { it.isNotBlank() }
                "latitude", "lat" -> latitude = reader.nextDoubleOrNull()
                "longitude", "lon" -> longitude = reader.nextDoubleOrNull()
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        if (icao.isNullOrBlank() && iata.isNullOrBlank()) return null
        return RouteAirportEndpoint(
            icao = icao,
            iata = iata,
            name = name,
            city = city,
            country = country,
            latitude = latitude,
            longitude = longitude
        )
    }

    private fun endpointFromCode(code: String): RouteAirportEndpoint {
        val clean = code.trim().uppercase()
        return if (clean.length == 4) {
            RouteAirportEndpoint(icao = clean)
        } else {
            RouteAirportEndpoint(iata = clean)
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
