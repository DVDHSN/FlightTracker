package com.example

import com.example.data.remote.AviationParsers
import com.example.data.remote.OpenSkyParser
import com.example.data.repository.AircraftInterpolator
import com.example.domain.model.AircraftCategory
import com.example.domain.model.AircraftClassifier
import com.example.domain.model.AircraftMetadata
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.AltitudeUnit
import com.example.domain.model.DataFreshness
import com.example.domain.model.DistanceUnit
import com.example.domain.model.FlightAnalyzer
import com.example.domain.model.FlightAnomalyType
import com.example.domain.model.SpeedUnit
import com.example.domain.model.TrackPoint
import com.example.domain.model.UnitFormatters
import com.example.ui.map.MercatorProjection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyTraceUnitTest {

    @Test
    fun `opensky parser parses valid states and filters missing coordinates`() {
        val json = """
            {
              "time": 1700000000,
              "states": [
                ["40095d", "BAW117  ", "United Kingdom", 1700000000, 1700000001, -0.45, 51.47, 10972.8, false, 250.0, 284.0, 0.6, null, 11100.0, "1234", false, 0],
                ["abc123", null, "France", null, 1700000001, null, 49.0, null, true, null, null, null, null, null, null, false, 0]
              ]
            }
        """.trimIndent()

        val parsed = OpenSkyParser.parseStatesResponse(json)
        assertEquals(1, parsed.size)
        val ac = parsed.first()
        assertEquals("40095d", ac.icao24)
        assertEquals("BAW117", ac.displayCallsign)
        assertEquals("United Kingdom", ac.originCountry)
        assertEquals(-0.45, ac.longitude, 0.001)
        assertEquals(51.47, ac.latitude, 0.001)
        assertEquals("1234", ac.squawk)
    }

    @Test
    fun `opensky parser parses track waypoints safely`() {
        val json = """
            {
              "icao24": "40095d",
              "path": [
                [1700000000, 51.47, -0.45, 3000.0, 280.0, false],
                [1700000060, 51.48, -0.52, 4200.0, 282.0, false]
              ]
            }
        """.trimIndent()

        val track = OpenSkyParser.parseTrackResponse(json)
        assertEquals(2, track.size)
        assertEquals(3000.0, track[0].baroAltitudeMeters!!, 0.01)
        assertEquals(4200.0, track[1].baroAltitudeMeters!!, 0.01)
    }

    @Test
    fun `aviation parsers parse hexdb planespotters metar and opensky flights`() {
        val hexJson = """
            {"Registration":"G-XLEB","ICAOTypeCode":"A388","Type":"A380-841","Manufacturer":"Airbus","RegisteredOwners":"British Airways","OperatorFlagCode":"BAW"}
        """.trimIndent()
        val meta = AviationParsers.parseHexDbAircraft("406a01", hexJson)
        assertNotNull(meta)
        assertEquals("G-XLEB", meta?.registration)
        assertEquals("A388", meta?.typeCode)
        assertEquals("British Airways", meta?.operatorName)

        val photoJson = """
            {"photos":[{"thumbnail_large":{"src":"https://img.example.com/a380.jpg"},"photographer":"Jane Spotter"}]}
        """.trimIndent()
        val photo = AviationParsers.parsePlanespottersPhoto(photoJson)
        assertEquals("https://img.example.com/a380.jpg" to "Jane Spotter", photo)

        val metarJson = """
            [{"icaoId":"EGLL","rawOb":"EGLL 141220Z 25014KT 9999 FEW035 15/08 Q1018","fltCat":"VFR","temp":15,"dewp":8,"wdir":250,"wspd":14,"visib":"10+","altim":1018.4,"obsTime":1700000000}]
        """.trimIndent()
        val metars = AviationParsers.parseMetarResponse(metarJson)
        assertEquals(1, metars.size)
        assertEquals("EGLL", metars[0].icaoId)
        assertEquals("VFR", metars[0].flightCategory)
        assertEquals(250, metars[0].windDirDeg)
        assertEquals(14, metars[0].windSpeedKt)

        val flightsJson = """
            [{"icao24":"40095d","firstSeen":1700000000,"estDepartureAirport":"EGLL","lastSeen":1700007200,"estArrivalAirport":"KJFK","callsign":"BAW117 "}]
        """.trimIndent()
        val flights = AviationParsers.parseOpenSkyFlights(flightsJson, isDeparture = true)
        assertEquals(1, flights.size)
        assertEquals("BAW117", flights[0].callsign)
        assertEquals("EGLL", flights[0].estDepartureAirport)
        assertEquals("KJFK", flights[0].estArrivalAirport)
    }

    @Test
    fun `aviation parsers parse taf sigmets and rainviewer latest tile url`() {
        val tafJson = """
            [
              {
                "icaoId":"EGLL",
                "rawTAF":"TAF EGLL 141100Z 1412/1518 26015KT 9999 SCT030",
                "issueTime":1700000000,
                "fcsts":[
                  {"timeFrom":1700000000,"timeTo":1700021600,"fcstChange":"TEMPO","wdir":270,"wspd":20,"wgst":32,"visib":"6000","wxString":"-RA"}
                ]
              }
            ]
        """.trimIndent()
        val tafs = AviationParsers.parseTafResponse(tafJson)
        assertEquals(1, tafs.size)
        assertEquals("EGLL", tafs[0].icaoId)
        assertEquals(1, tafs[0].periods.size)
        assertEquals("TEMPO", tafs[0].periods[0].changeIndicator)
        assertEquals(32, tafs[0].periods[0].windGustKt)

        val sigmetJson = """
            [
              {
                "seriesId":"SIG1",
                "airSigmetType":"SIGMET",
                "hazard":"TURB",
                "severity":"MOD",
                "rawAirSigmet":"MOD TURB BLW FL360",
                "validTimeTo":1700010000,
                "coords":[{"lat":50.0,"lon":-2.0},{"lat":51.0,"lon":0.0},{"lat":50.0,"lon":1.0}]
              }
            ]
        """.trimIndent()
        val sigmets = AviationParsers.parseSigmetsResponse(sigmetJson)
        assertEquals(1, sigmets.size)
        assertEquals("TURB", sigmets[0].hazard)
        assertEquals(3, sigmets[0].coords.size)

        val rvJson = """
            {"host":"https://tilecache.rainviewer.com","radar":{"past":[{"time":1700000000,"path":"/v2/radar/1700000000"},{"time":1700000600,"path":"/v2/radar/1700000600"}]}}
        """.trimIndent()
        val url = AviationParsers.parseRainViewerLatestTileUrl(rvJson)
        assertEquals("https://tilecache.rainviewer.com/v2/radar/1700000600/256/{z}/{x}/{y}/2/1_1.png", url)
    }

    @Test
    fun `runway wind calculator chooses headwind runway and computes crosswind`() {
        val result = UnitFormatters.computeRunwayWind(
            runwayHeadingDeg = 90f,
            windDirDeg = 300,
            windSpeedKt = 20
        )
        assertNotNull(result)
        assertEquals("RWY 27", result?.runwayIdent)
        assertEquals(270, result?.runwayHeadingDeg)
        assertEquals(17, result?.headwindKt)
        assertEquals(10, result?.crosswindKt)
        assertEquals("R", result?.crosswindSide)
    }

    @Test
    fun `aircraft classifier and flight analyzer detect categories and anomalies`() {
        val heavyAc = AircraftState(
            icao24 = "406a01",
            callsign = "BAW117",
            originCountry = "UK",
            timePositionSec = 100L,
            lastContactSec = 100L,
            longitude = -0.45,
            latitude = 51.47,
            baroAltitudeMeters = 11000.0,
            geoAltitudeMeters = null,
            onGround = false,
            velocityMps = 250.0,
            trueTrackDeg = 270.0,
            verticalRateMps = 0.0,
            squawk = null
        )
        val heavyMeta = AircraftMetadata(icao24 = "406a01", typeCode = "A388")
        assertEquals(AircraftCategory.HEAVY, AircraftClassifier.classify(heavyAc, heavyMeta))

        val heliMeta = AircraftMetadata(icao24 = "406a02", typeCode = "H145")
        assertEquals(AircraftCategory.HELI, AircraftClassifier.classify(heavyAc.copy(icao24 = "406a02"), heliMeta))

        val rapidDesc = heavyAc.copy(icao24 = "desc01", verticalRateMps = -20.0)
        val orbitPoints = listOf(
            TrackPoint(100, 51.50, -0.50, 3000.0, 0.0),
            TrackPoint(120, 51.52, -0.48, 3000.0, 90.0),
            TrackPoint(140, 51.50, -0.46, 3000.0, 180.0),
            TrackPoint(160, 51.48, -0.48, 3000.0, 270.0),
            TrackPoint(180, 51.50, -0.50, 3000.0, 0.0)
        )
        val holdingAc = heavyAc.copy(icao24 = "hold01", latitude = 51.50, longitude = -0.50, verticalRateMps = 0.0)

        val detected = FlightAnalyzer.detectAnomalies(
            aircraftList = listOf(rapidDesc, holdingAc),
            sessionTrails = mapOf("hold01" to orbitPoints),
            airports = listOf(Airport("LHR", "EGLL", "Heathrow", "London", "UK", 51.47, -0.4543))
        )
        assertEquals(FlightAnomalyType.RAPID_DESCENT, detected["desc01"]?.type)
        assertEquals(FlightAnomalyType.HOLDING, detected["hold01"]?.type)
    }

    @Test
    fun `freshness classifies live delayed stale and cached correctly`() {
        val now = 1_700_000_100L
        val base = AircraftState(
            icao24 = "40095d",
            callsign = "BAW117",
            originCountry = "United Kingdom",
            timePositionSec = now - 10,
            lastContactSec = now - 10,
            longitude = -0.45,
            latitude = 51.47,
            baroAltitudeMeters = 10000.0,
            geoAltitudeMeters = null,
            onGround = false,
            velocityMps = 250.0,
            trueTrackDeg = 280.0,
            verticalRateMps = 0.0,
            squawk = null
        )

        assertEquals(DataFreshness.LIVE, base.freshness(now))
        assertEquals(DataFreshness.DELAYED, base.copy(timePositionSec = now - 60).freshness(now))
        assertEquals(DataFreshness.STALE, base.copy(timePositionSec = now - 200).freshness(now))
        assertEquals(DataFreshness.CACHED, base.copy(isFromCache = true).freshness(now))
    }

    @Test
    fun `unit formatters convert altitude speed heading distance bearing and ete accurately`() {
        assertEquals("10,000 ft", UnitFormatters.formatAltitude(3048.0, AltitudeUnit.FEET))
        assertEquals("3,048 m", UnitFormatters.formatAltitude(3048.0, AltitudeUnit.METERS))
        assertEquals("Ground", UnitFormatters.formatAltitude(10.0, AltitudeUnit.FEET, onGround = true))
        assertEquals("486 kts", UnitFormatters.formatSpeed(250.0, SpeedUnit.KNOTS))
        assertEquals("900 km/h", UnitFormatters.formatSpeed(250.0, SpeedUnit.KMH))
        assertEquals("284° WNW", UnitFormatters.formatHeading(284.0))
        assertEquals("—", UnitFormatters.formatHeading(null))
        assertTrue(UnitFormatters.distanceNauticalMiles(51.47, -0.4543, 49.0097, 2.5479) > 150.0)
        assertEquals("100 nm", UnitFormatters.formatDistance(100.0, DistanceUnit.NM))
        assertEquals("185 km", UnitFormatters.formatDistance(100.0, DistanceUnit.KM))

        val northBearing = UnitFormatters.initialBearingDeg(51.0, 0.0, 52.0, 0.0)
        assertEquals(0.0, northBearing, 0.1)
        val eastBearing = UnitFormatters.initialBearingDeg(0.0, 0.0, 0.0, 5.0)
        assertEquals(90.0, eastBearing, 0.1)
        assertEquals("1h 0m", UnitFormatters.formatEte(486.0, 250.0))
        assertEquals("—", UnitFormatters.formatEte(100.0, 5.0))
    }

    @Test
    fun `mercator projection round trip preserves coordinates`() {
        val (wx, wy) = MercatorProjection.latLonToWorldPx(51.4700, -0.4543, 6.2f)
        val back = MercatorProjection.worldPxToLatLon(wx, wy, 6.2f)
        assertEquals(51.4700, back.lat, 0.0001)
        assertEquals(-0.4543, back.lon, 0.0001)
    }

    @Test
    fun `aircraft interpolator advances moving aircraft smoothly and skips cached or grounded`() {
        val now = 1_700_000_010L
        val airborne = AircraftState(
            icao24 = "40095d",
            callsign = "BAW117",
            originCountry = "UK",
            timePositionSec = now - 10,
            lastContactSec = now - 10,
            longitude = 0.0,
            latitude = 51.0,
            baroAltitudeMeters = 10000.0,
            geoAltitudeMeters = null,
            onGround = false,
            velocityMps = 250.0,
            trueTrackDeg = 0.0, // Due North
            verticalRateMps = 0.0,
            squawk = null,
            isFromCache = false
        )

        val (lat, lon) = AircraftInterpolator.interpolate(airborne, now)
        assertTrue(lat > 51.0)
        assertEquals(0.0, lon, 0.0001)

        val (latMs1, _) = AircraftInterpolator.interpolateAtMillis(airborne, now * 1000L + 500L)
        assertTrue(latMs1 > lat)

        val (cachedLat, cachedLon) = AircraftInterpolator.interpolate(airborne.copy(isFromCache = true), now)
        assertEquals(51.0, cachedLat, 0.0)
        assertEquals(0.0, cachedLon, 0.0)
    }

    @Test
    fun `countWithinNm and filterWithinNm accurately filter radius and antimeridian`() {
        val base = AircraftState(
            icao24 = "a1",
            callsign = "TEST1",
            originCountry = "UK",
            timePositionSec = 100L,
            lastContactSec = 100L,
            longitude = -0.45,
            latitude = 51.47,
            baroAltitudeMeters = 10000.0,
            geoAltitudeMeters = null,
            onGround = false,
            velocityMps = 250.0,
            trueTrackDeg = 90.0,
            verticalRateMps = 0.0,
            squawk = null
        )
        val near = base.copy(icao24 = "near", latitude = 51.55, longitude = -0.45) // ~4.8 nm north
        val far = base.copy(icao24 = "far", latitude = 53.0, longitude = 2.0) // >100 nm away
        val list = listOf(near, far)

        assertEquals(1, UnitFormatters.countWithinNm(51.47, -0.45, list, 25.0))
        val filtered = UnitFormatters.filterWithinNm(51.47, -0.45, list, 25.0)
        assertEquals(listOf("near"), filtered.map { it.icao24 })

        // Antimeridian check: center at 179.9E, aircraft at -179.9W (~12 nm apart on equator)
        val antiNear = base.copy(icao24 = "anti", latitude = 0.0, longitude = -179.9)
        assertEquals(1, UnitFormatters.countWithinNm(0.0, 179.9, listOf(antiNear, far), 25.0))
    }
}
