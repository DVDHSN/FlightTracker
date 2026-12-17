package com.example.data.local

import android.content.Context
import com.example.data.repository.BoundingBox
import com.example.domain.model.Airport
import com.example.domain.model.UnitFormatters
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.math.abs

object AirportCatalogLoader {
    private const val ASSET_FILE = "airports_catalog.tsv"
    const val MIN_CATALOG_THRESHOLD = 1000

    fun loadFromAssets(context: Context): List<AirportEntity> {
        val loaded = runCatching {
            context.assets.open(ASSET_FILE).use { stream ->
                parseTsvStream(stream)
            }
        }.getOrDefault(emptyList())

        return if (loaded.isNotEmpty()) {
            loaded
        } else {
            AirportSeedData.worldwideAirports
        }
    }

    fun parseTsvStream(inputStream: InputStream): List<AirportEntity> {
        val seenCodes = HashSet<String>(6000)
        val seenIatas = HashSet<String>(6000)
        val seenIcaos = HashSet<String>(6000)
        val result = ArrayList<AirportEntity>(5500)

        BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
            var line: String? = reader.readLine()
            while (line != null) {
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                    val parts = trimmed.split('\t')
                    if (parts.size >= 10) {
                        val rawCode = parts[0].trim().uppercase()
                        val rawIata = parts[1].trim().uppercase()
                        val rawIcao = parts[2].trim().uppercase()
                        val iata = if (rawIata in setOf("", "-", "NONE", "N/A")) "" else rawIata
                        val icao = if (rawIcao in setOf("", "-", "NONE", "N/A")) "" else rawIcao
                        val name = parts[3].trim()
                        val city = parts[4].trim().ifBlank { name }
                        val country = parts[5].trim()
                        val lat = parts[6].toDoubleOrNull()
                        val lon = parts[7].toDoubleOrNull()
                        val rwyDeg = parts[8].toFloatOrNull() ?: 90f
                        val tier = parts[9].toIntOrNull()?.coerceIn(1, 3) ?: 3
                        val code = iata.ifBlank { icao }.ifBlank { rawCode }

                        val duplicate = code.isBlank() ||
                            seenCodes.contains(code) ||
                            (iata.isNotBlank() && seenIatas.contains(iata)) ||
                            (icao.isNotBlank() && seenIcaos.contains(icao))

                        if (!duplicate && name.isNotBlank() && lat != null && lon != null) {
                            seenCodes.add(code)
                            if (iata.isNotBlank()) seenIatas.add(iata)
                            if (icao.isNotBlank()) seenIcaos.add(icao)
                            result.add(
                                AirportEntity(
                                    code = code,
                                    iata = iata,
                                    icao = icao,
                                    name = name,
                                    city = city,
                                    country = country,
                                    latitude = lat,
                                    longitude = lon,
                                    runwayHeadingDeg = rwyDeg,
                                    isMajorHub = tier == 1,
                                    airportTier = tier
                                )
                            )
                        }
                    }
                }
                line = reader.readLine()
            }
        }
        return result
    }
}

object AirportSearchEngine {

    /**
     * Ranks airports with exact IATA/ICAO matches first, then prefix/city/name matches,
     * then country/substring matches, breaking ties by hub tier and proximity to [refLat]/[refLon].
     */
    fun search(
        airports: List<Airport>,
        query: String,
        refLat: Double,
        refLon: Double,
        limit: Int = 30
    ): List<Airport> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            return airports
                .sortedBy { UnitFormatters.distanceNauticalMiles(refLat, refLon, it.latitude, it.longitude) }
                .take(limit)
        }

        val scored = ArrayList<ScoredAirport>(64)
        for (i in airports.indices) {
            val ap = airports[i]
            val iataL = ap.iata.lowercase()
            val icaoL = ap.icao.lowercase()
            val cityL = ap.city.lowercase()
            val nameL = ap.name.lowercase()
            val countryL = ap.country.lowercase()

            val rank = when {
                (iataL.isNotEmpty() && iataL == q) || (icaoL.isNotEmpty() && icaoL == q) -> 0
                (iataL.isNotEmpty() && iataL.startsWith(q)) || (icaoL.isNotEmpty() && icaoL.startsWith(q)) -> 1
                cityL == q -> 2
                cityL.startsWith(q) -> 3
                nameL.startsWith(q) || hasWordPrefix(nameL, q) || hasWordPrefix(cityL, q) -> 4
                countryL == q || countryL.startsWith(q) -> 5
                iataL.contains(q) || icaoL.contains(q) || cityL.contains(q) || nameL.contains(q) || countryL.contains(q) -> 6
                else -> continue
            }

            val dist = UnitFormatters.distanceNauticalMiles(refLat, refLon, ap.latitude, ap.longitude)
            scored.add(ScoredAirport(ap, rank, ap.airportTier, dist))
        }

        scored.sortWith(
            compareBy<ScoredAirport>(
                { it.rank },
                { it.tier },
                { it.distanceNm }
            )
        )
        val outSize = minOf(limit, scored.size)
        val out = ArrayList<Airport>(outSize)
        for (i in 0 until outSize) {
            out.add(scored[i].airport)
        }
        return out
    }

    private fun hasWordPrefix(text: String, prefix: String): Boolean {
        if (prefix.length < 2) return false
        var idx = text.indexOf(prefix)
        while (idx >= 0) {
            if (idx == 0) return true
            val prev = text[idx - 1]
            if (!prev.isLetterOrDigit()) return true
            idx = text.indexOf(prefix, idx + 1)
        }
        return false
    }

    private data class ScoredAirport(
        val airport: Airport,
        val rank: Int,
        val tier: Int,
        val distanceNm: Double
    )
}

object AirportViewportFilter {

    /**
     * Selects zoom-appropriate airports within a padded viewport so MapLibre never
     * unnecessarily renders thousands of markers simultaneously.
     */
    fun selectForMap(
        airports: List<Airport>,
        bounds: BoundingBox,
        zoom: Float,
        selectedAirportCode: String? = null,
        maxMarkers: Int = 260
    ): List<Airport> {
        if (airports.isEmpty()) return emptyList()
        if (zoom < 2.6f && selectedAirportCode == null) {
            // Very zoomed out: only top tier hubs near viewport, tightly capped
            val hubs = airports.filter { it.airportTier == 1 }
            return filterAndCap(hubs, bounds, maxTier = 1, selectedCode = null, maxMarkers = 120)
        }

        val maxTier = when {
            zoom >= 6.6f -> 3
            zoom >= 4.6f -> 2
            else -> 1
        }
        return filterAndCap(airports, bounds, maxTier, selectedAirportCode, maxMarkers)
    }

    private fun filterAndCap(
        airports: List<Airport>,
        bounds: BoundingBox,
        maxTier: Int,
        selectedCode: String?,
        maxMarkers: Int
    ): List<Airport> {
        val latSpan = (bounds.laMax - bounds.laMin).coerceAtLeast(1.0)
        val lonSpan = if (bounds.loMin <= bounds.loMax) {
            (bounds.loMax - bounds.loMin).coerceAtLeast(1.0)
        } else {
            ((180.0 - bounds.loMin) + (bounds.loMax + 180.0)).coerceAtLeast(1.0)
        }
        val padLat = (latSpan * 0.35).coerceAtMost(15.0)
        val padLon = (lonSpan * 0.35).coerceAtMost(25.0)

        val laMin = (bounds.laMin - padLat).coerceAtLeast(-85.0)
        val laMax = (bounds.laMax + padLat).coerceAtMost(85.0)
        val crossesAntimeridian = bounds.loMin > bounds.loMax
        val loMin = if (crossesAntimeridian) bounds.loMin - padLon else (bounds.loMin - padLon).coerceAtLeast(-180.0)
        val loMax = if (crossesAntimeridian) bounds.loMax + padLon else (bounds.loMax + padLon).coerceAtMost(180.0)
        val fullWorldLon = lonSpan + 2.0 * padLon >= 350.0

        val centerLat = (bounds.laMin + bounds.laMax) * 0.5
        val centerLon = if (!crossesAntimeridian) {
            (bounds.loMin + bounds.loMax) * 0.5
        } else {
            val mid = (bounds.loMin + (bounds.loMax + 360.0)) * 0.5
            if (mid > 180.0) mid - 360.0 else mid
        }

        val candidates = ArrayList<Airport>(minOf(maxMarkers * 2, airports.size))
        for (i in airports.indices) {
            val ap = airports[i]
            val isSelected = selectedCode != null && ap.displayCode.equals(selectedCode, ignoreCase = true)
            if (!isSelected) {
                if (ap.airportTier > maxTier) continue
                if (ap.latitude !in laMin..laMax) continue
                if (!fullWorldLon) {
                    val inLon = if (crossesAntimeridian) {
                        ap.longitude >= loMin || ap.longitude <= loMax
                    } else {
                        ap.longitude in loMin..loMax
                    }
                    if (!inLon) continue
                }
            }
            candidates.add(ap)
        }

        if (candidates.size <= maxMarkers) return candidates

        return candidates.sortedWith(
            compareBy<Airport>(
                { !(selectedCode != null && it.displayCode.equals(selectedCode, ignoreCase = true)) },
                { it.airportTier },
                {
                    val dLat = it.latitude - centerLat
                    val dLon = (((it.longitude - centerLon) + 540.0) % 360.0) - 180.0
                    dLat * dLat + dLon * dLon
                }
            )
        ).take(maxMarkers)
    }
}
