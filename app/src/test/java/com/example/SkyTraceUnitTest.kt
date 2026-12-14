package com.example

import com.example.data.remote.AviationParsers
import com.example.data.remote.OpenSkyParser
import com.example.data.repository.AircraftInterpolator
import com.example.domain.model.AircraftState
import com.example.domain.model.AltitudeUnit
import com.example.domain.model.DataFreshness
import com.example.domain.model.DistanceUnit
import com.example.domain.model.SpeedUnit
import com.example.domain.model.UnitFormatters
import com.example.ui.map.MercatorProjection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
}
