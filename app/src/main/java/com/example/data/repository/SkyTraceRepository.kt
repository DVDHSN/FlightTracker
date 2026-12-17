package com.example.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.data.local.AircraftMetadataDao
import com.example.data.local.AircraftMetadataEntity
import com.example.data.local.AirportCatalogLoader
import com.example.data.local.AirportDao
import com.example.data.local.AirportEntity
import com.example.data.local.AirportSeedData
import com.example.data.local.CachedAircraftDao
import com.example.data.local.CachedAircraftEntity
import com.example.data.local.MetarCacheEntity
import com.example.data.local.MetarDao
import com.example.data.local.RecentSearchEntity
import com.example.data.local.RecentlyViewedEntity
import com.example.data.local.SavedAircraftEntity
import com.example.data.local.SavedAirportEntity
import com.example.data.local.SavedDao
import com.example.data.local.SavedRegionEntity
import com.example.data.remote.AviationEnrichmentApi
import com.example.data.remote.AviationParsers
import com.example.data.remote.OpenSkyApiService
import com.example.data.remote.OpenSkyParser
import com.example.domain.model.AircraftMetadata
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.AirportFlight
import com.example.domain.model.FlightRoute
import com.example.domain.model.MetarReport
import com.example.domain.model.RecentSearchItem
import com.example.domain.model.RecentlyViewedItem
import com.example.domain.model.RouteAirportEndpoint
import com.example.domain.model.SavedAircraftItem
import com.example.domain.model.SavedRegion
import com.example.domain.model.TrackPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos

@Immutable
sealed class FeedStatus {
    data object Loading : FeedStatus()
    data class Live(val aircraftCount: Int, val lastUpdatedMillis: Long) : FeedStatus()
    data class RateLimited(val retryAfterSec: Int, val usingCached: Boolean) : FeedStatus()
    data class OfflineCached(val cachedCount: Int, val reason: String) : FeedStatus()
    data class Error(val message: String) : FeedStatus()
}

@Immutable
data class BoundingBox(
    val laMin: Double,
    val loMin: Double,
    val laMax: Double,
    val loMax: Double
)

@Immutable
data class AirportBoardData(
    val arrivals: List<AirportFlight>,
    val departures: List<AirportFlight>,
    val fetchedAtMillis: Long,
    val statusNote: String? = null
)

class SkyTraceRepository(
    private val appContext: Context,
    private val apiService: OpenSkyApiService,
    private val enrichmentApi: AviationEnrichmentApi,
    private val airportDao: AirportDao,
    private val savedDao: SavedDao,
    private val cachedAircraftDao: CachedAircraftDao,
    private val aircraftMetadataDao: AircraftMetadataDao,
    private val metarDao: MetarDao
) {
    private val _aircraftStates = MutableStateFlow<List<AircraftState>>(emptyList())
    val aircraftStates: StateFlow<List<AircraftState>> = _aircraftStates.asStateFlow()

    private val _feedStatus = MutableStateFlow<FeedStatus>(FeedStatus.Loading)
    val feedStatus: StateFlow<FeedStatus> = _feedStatus.asStateFlow()

    private val _sessionTrails = MutableStateFlow<Map<String, List<TrackPoint>>>(emptyMap())
    val sessionTrails: StateFlow<Map<String, List<TrackPoint>>> = _sessionTrails.asStateFlow()

    private val _airportBoards = MutableStateFlow<Map<String, AirportBoardData>>(emptyMap())
    val airportBoards: StateFlow<Map<String, AirportBoardData>> = _airportBoards.asStateFlow()

    private val _aircraftRoutes = MutableStateFlow<Map<String, FlightRoute>>(emptyMap())
    val aircraftRoutes: StateFlow<Map<String, FlightRoute>> = _aircraftRoutes.asStateFlow()

    private val _loadingEnrichmentIcaos = MutableStateFlow<Set<String>>(emptySet())
    val loadingEnrichmentIcaos: StateFlow<Set<String>> = _loadingEnrichmentIcaos.asStateFlow()

    private val attemptedRouteKeys = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var catalogLookupByCode: Map<String, AirportEntity>? = null

    @Volatile
    private var rateLimitUntilMillis: Long = 0L

    fun getRateLimitRemainingSeconds(): Int {
        val remain = rateLimitUntilMillis - System.currentTimeMillis()
        return if (remain > 0L) ((remain + 999L) / 1000L).toInt() else 0
    }

    fun updateRateLimitCountdown() {
        val remain = getRateLimitRemainingSeconds()
        if (remain > 0) {
            _feedStatus.value = FeedStatus.RateLimited(remain, _aircraftStates.value.isNotEmpty())
        }
    }

    val airports: Flow<List<Airport>> = airportDao.getAllAirports()
        .map { list -> list.map { it.toDomain() } }

    val savedAircraft: Flow<List<SavedAircraftItem>> = savedDao.getSavedAircraft()
        .map { list -> list.map { it.toDomain() } }

    val savedAirportCodes: Flow<Set<String>> = savedDao.getSavedAirports()
        .map { list -> list.map { it.iata }.toSet() }

    val savedRegions: Flow<List<SavedRegion>> = savedDao.getSavedRegions()
        .map { list -> list.map { it.toDomain() } }

    val recentSearches: Flow<List<RecentSearchItem>> = savedDao.getRecentSearches()
        .map { list -> list.map { it.toDomain() } }

    val recentlyViewed: Flow<List<RecentlyViewedItem>> = savedDao.getRecentlyViewed()
        .map { list -> list.map { it.toDomain() } }

    val aircraftMetadataMap: Flow<Map<String, AircraftMetadata>> = aircraftMetadataDao.observeAll()
        .map { list -> list.associate { it.icao24.lowercase() to it.toDomain() } }

    val metarMap: Flow<Map<String, MetarReport>> = metarDao.observeAll()
        .map { list -> list.associate { it.icaoId.uppercase() to it.toDomain() } }

    suspend fun initializeSeedDataAndCache() = withContext(Dispatchers.IO) {
        val existingCount = airportDao.countAirports()
        if (existingCount < AirportCatalogLoader.MIN_CATALOG_THRESHOLD) {
            val catalog = AirportCatalogLoader.loadFromAssets(appContext)
            if (catalog.size > existingCount) {
                airportDao.replaceAll(catalog)
                indexCatalogEntities(catalog)
            } else if (existingCount == 0) {
                airportDao.insertAll(AirportSeedData.worldwideAirports)
                indexCatalogEntities(AirportSeedData.worldwideAirports)
            }
        }
        if (savedDao.countSavedRegions() == 0) {
            AirportSeedData.defaultRegions.forEach { savedDao.insertSavedRegion(it) }
        }
        val cached = cachedAircraftDao.getCachedAircraftOnce()
        if (cached.isNotEmpty() && _aircraftStates.value.isEmpty()) {
            val domainCached = cached.map { it.toDomain() }
            _aircraftStates.value = domainCached
            _feedStatus.value = FeedStatus.OfflineCached(domainCached.size, "Showing cached positions")
        }
    }

    private fun indexCatalogEntities(entities: List<AirportEntity>) {
        val map = HashMap<String, AirportEntity>(entities.size * 3)
        for (ap in entities) {
            if (ap.code.isNotBlank()) map[ap.code.uppercase()] = ap
            if (ap.icao.isNotBlank()) map[ap.icao.uppercase()] = ap
            if (ap.iata.isNotBlank()) map[ap.iata.uppercase()] = ap
        }
        catalogLookupByCode = map
    }

    private suspend fun getCatalogLookup(): Map<String, AirportEntity> {
        catalogLookupByCode?.let { if (it.isNotEmpty()) return it }
        val entities = airportDao.getAllAirports().first()
        indexCatalogEntities(entities)
        return catalogLookupByCode.orEmpty()
    }

    suspend fun refreshStates(bounds: BoundingBox? = null, pinnedIcao24: String? = null) = withContext(Dispatchers.IO) {
        val nowMillis = System.currentTimeMillis()
        if (nowMillis < rateLimitUntilMillis) {
            val remainSec = (((rateLimitUntilMillis - nowMillis) + 999L) / 1000L).toInt().coerceAtLeast(1)
            _feedStatus.value = FeedStatus.RateLimited(remainSec, _aircraftStates.value.isNotEmpty())
            return@withContext
        }
        rateLimitUntilMillis = 0L

        if (_aircraftStates.value.isEmpty()) {
            _feedStatus.value = FeedStatus.Loading
        }

        try {
            val useBoundedQuery = bounds != null &&
                bounds.loMin < bounds.loMax &&
                bounds.laMin < bounds.laMax &&
                (bounds.laMax - bounds.laMin) < 65.0 &&
                (bounds.loMax - bounds.loMin) < 100.0

            val response = if (useBoundedQuery && bounds != null) {
                apiService.getStates(
                    laMin = bounds.laMin.coerceIn(-89.9, 89.9),
                    loMin = bounds.loMin.coerceIn(-179.9, 179.9),
                    laMax = bounds.laMax.coerceIn(-89.9, 89.9),
                    loMax = bounds.loMax.coerceIn(-179.9, 179.9)
                )
            } else {
                apiService.getStates()
            }

            if (response.isSuccessful) {
                val body = response.body()?.string() ?: ""
                val allParsed = OpenSkyParser.parseStatesResponse(body)
                val parsed = prioritizeAircraftForViewport(allParsed, bounds, pinnedIcao24, limit = 1200)

                _sessionTrails.update { currentTrails ->
                    val mutable = currentTrails.toMutableMap()
                    val nowSec = nowMillis / 1000L
                    parsed.forEach { ac ->
                        val existing = mutable[ac.icao24].orEmpty()
                        val last = existing.lastOrNull()
                        val point = TrackPoint(
                            timestampSec = ac.timePositionSec ?: nowSec,
                            latitude = ac.latitude,
                            longitude = ac.longitude,
                            baroAltitudeMeters = ac.effectiveAltitudeMeters,
                            trueTrackDeg = ac.trueTrackDeg
                        )
                        if (last == null || last.latitude != point.latitude || last.longitude != point.longitude) {
                            mutable[ac.icao24] = (existing + point).takeLast(60)
                        }
                    }
                    mutable
                }

                _aircraftStates.value = parsed
                _feedStatus.value = FeedStatus.Live(parsed.size, nowMillis)

                val cacheSubset = parsed.take(300).map { CachedAircraftEntity.fromDomain(it, nowMillis) }
                cachedAircraftDao.upsertAll(cacheSubset)
                cachedAircraftDao.pruneOlderThan(nowMillis - 30 * 60 * 1000L)
            } else if (response.code() == 429) {
                val retryAfter = (response.headers()["X-Rate-Limit-Retry-After-Seconds"]?.toIntOrNull() ?: 60)
                    .coerceIn(5, 300)
                rateLimitUntilMillis = nowMillis + retryAfter * 1000L
                loadCachedFallback("Rate limited by OpenSky (retry in ${retryAfter}s)")
                _feedStatus.value = FeedStatus.RateLimited(retryAfter, _aircraftStates.value.isNotEmpty())
            } else {
                loadCachedFallback("OpenSky API HTTP ${response.code()}")
            }
        } catch (e: Exception) {
            loadCachedFallback(e.localizedMessage ?: "Network unavailable")
        }
    }

    private fun prioritizeAircraftForViewport(
        list: List<AircraftState>,
        bounds: BoundingBox?,
        pinnedIcao24: String?,
        limit: Int
    ): List<AircraftState> {
        if (list.size <= limit) return list
        val centerLat = bounds?.let { (it.laMin + it.laMax) * 0.5 } ?: 51.35
        val centerLon = bounds?.let {
            if (it.loMin <= it.loMax) (it.loMin + it.loMax) * 0.5 else it.loMin
        } ?: 0.25
        val pinned = pinnedIcao24?.lowercase()

        return list.sortedWith(
            compareBy<AircraftState>(
                { it.icao24.lowercase() != pinned },
                { it.onGround },
                {
                    val dLat = it.latitude - centerLat
                    val dLon = (((it.longitude - centerLon) + 540.0) % 360.0) - 180.0
                    dLat * dLat + dLon * dLon
                }
            )
        ).take(limit)
    }

    private suspend fun loadCachedFallback(reason: String) {
        if (_aircraftStates.value.isEmpty()) {
            val cached = cachedAircraftDao.getCachedAircraftOnce().map { it.toDomain() }
            if (cached.isNotEmpty()) {
                _aircraftStates.value = cached
                _feedStatus.value = FeedStatus.OfflineCached(cached.size, reason)
            } else {
                _feedStatus.value = FeedStatus.Error(reason)
            }
        } else {
            val cachedMarked = _aircraftStates.value.map { it.copy(isFromCache = true) }
            _aircraftStates.value = cachedMarked
            _feedStatus.value = FeedStatus.OfflineCached(cachedMarked.size, reason)
        }
    }

    suspend fun fetchAircraftTrack(icao24: String): List<TrackPoint> = withContext(Dispatchers.IO) {
        val localTrail = _sessionTrails.value[icao24.lowercase()].orEmpty()
        try {
            val response = apiService.getTrack(icao24.lowercase())
            if (response.isSuccessful) {
                val body = response.body()?.string() ?: ""
                val remoteTrack = OpenSkyParser.parseTrackResponse(body)
                if (remoteTrack.isNotEmpty()) {
                    _sessionTrails.update { it + (icao24.lowercase() to remoteTrack) }
                    return@withContext remoteTrack
                }
            }
        } catch (_: Exception) {
            // Fall back to session trail
        }
        return@withContext localTrail
    }

    suspend fun fetchAircraftMetadata(icao24: String) = withContext(Dispatchers.IO) {
        val key = icao24.lowercase()
        val now = System.currentTimeMillis()
        val cached = aircraftMetadataDao.getByIcao(key)
        if (cached != null && now - cached.fetchedAtMillis < 7L * 24L * 3600L * 1000L) {
            return@withContext
        }
        _loadingEnrichmentIcaos.update { it + key }
        try {
            coroutineScope {
                val hexDeferred = async {
                    runCatching {
                        val resp = enrichmentApi.getHexDbAircraft(key)
                        if (resp.isSuccessful) {
                            AviationParsers.parseHexDbAircraft(key, resp.body()?.string().orEmpty())
                        } else null
                    }.getOrNull()
                }
                val photoDeferred = async {
                    runCatching {
                        val resp = enrichmentApi.getPlanespottersPhoto(key)
                        if (resp.isSuccessful) {
                            AviationParsers.parsePlanespottersPhoto(resp.body()?.string().orEmpty())
                        } else null
                    }.getOrNull()
                }

                val meta = hexDeferred.await()
                val photo = photoDeferred.await()
                if (meta != null || photo != null) {
                    val combined = (meta ?: AircraftMetadata(icao24 = key)).copy(
                        photoUrl = photo?.first ?: meta?.photoUrl,
                        photoCredit = photo?.second ?: meta?.photoCredit,
                        fetchedAtMillis = now
                    )
                    aircraftMetadataDao.upsert(AircraftMetadataEntity.fromDomain(combined))
                }
            }
        } catch (_: Exception) {
            // Leave metadata absent if network fails
        } finally {
            _loadingEnrichmentIcaos.update { it - key }
        }
    }

    suspend fun fetchMetar(airportIcao: String, forceRefresh: Boolean = false) = withContext(Dispatchers.IO) {
        val icao = airportIcao.trim().uppercase()
        if (icao.length < 3) return@withContext
        val now = System.currentTimeMillis()
        val existing = metarDao.getByIcao(icao)
        if (!forceRefresh && existing != null && now - existing.fetchedAtMillis < 15L * 60L * 1000L) {
            return@withContext
        }
        try {
            val resp = enrichmentApi.getMetar(icao)
            if (resp.isSuccessful) {
                val reports = AviationParsers.parseMetarResponse(resp.body()?.string().orEmpty())
                reports.firstOrNull()?.let { report ->
                    metarDao.upsert(MetarCacheEntity.fromDomain(report.copy(fetchedAtMillis = now)))
                }
            }
        } catch (_: Exception) {
            // Keep cached METAR if present
        }
    }

    suspend fun fetchAirportBoard(airportIcao: String, forceRefresh: Boolean = false) = withContext(Dispatchers.IO) {
        val icao = airportIcao.trim().uppercase()
        val nowMillis = System.currentTimeMillis()
        val existing = _airportBoards.value[icao]
        if (!forceRefresh && existing != null && nowMillis - existing.fetchedAtMillis < 10L * 60L * 1000L) {
            return@withContext
        }
        try {
            val endSec = nowMillis / 1000L
            val beginSec = endSec - 36L * 3600L
            coroutineScope {
                val arrDeferred = async {
                    runCatching {
                        val resp = apiService.getArrivals(icao, beginSec, endSec)
                        if (resp.isSuccessful) {
                            AviationParsers.parseOpenSkyFlights(resp.body()?.string().orEmpty(), isDeparture = false)
                        } else emptyList()
                    }.getOrDefault(emptyList())
                }
                val depDeferred = async {
                    runCatching {
                        val resp = apiService.getDepartures(icao, beginSec, endSec)
                        if (resp.isSuccessful) {
                            AviationParsers.parseOpenSkyFlights(resp.body()?.string().orEmpty(), isDeparture = true)
                        } else emptyList()
                    }.getOrDefault(emptyList())
                }
                val arrivals = arrDeferred.await().take(20)
                val departures = depDeferred.await().take(20)
                val note = if (arrivals.isEmpty() && departures.isEmpty()) {
                    "OpenSky flight-log archive returned no entries for the 36h window; live ADS-B traffic is shown below."
                } else null
                _airportBoards.update {
                    it + (icao to AirportBoardData(arrivals, departures, nowMillis, note))
                }
            }
        } catch (_: Exception) {
            if (existing == null || (existing.arrivals.isEmpty() && existing.departures.isEmpty())) {
                _airportBoards.update {
                    it + (icao to AirportBoardData(emptyList(), emptyList(), nowMillis, "Flight-log archive unavailable offline; live ADS-B shown when available."))
                }
            }
        }
    }

    suspend fun fetchAircraftRoute(
        icao24: String,
        callsign: String?,
        forceRefresh: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val key = icao24.trim().lowercase()
        if (key.isBlank()) return@withContext

        val cleanCallsign = callsign?.trim()?.uppercase()
            ?.takeIf { it.isNotBlank() && !it.equals(key, ignoreCase = true) && it.all(Char::isLetterOrDigit) }

        val existing = _aircraftRoutes.value[key]
        if (!forceRefresh && existing != null && (!existing.isHistoricalFallback || cleanCallsign == null)) {
            return@withContext
        }

        val attemptToken = "$key|${cleanCallsign.orEmpty()}"
        if (!forceRefresh && !attemptedRouteKeys.add(attemptToken)) {
            return@withContext
        }

        // 1. Live callsign-based route lookup (adsbdb.com primary, hexdb.io secondary)
        if (cleanCallsign != null) {
            val adsbdbRoute = runCatching {
                val resp = enrichmentApi.getAdsbdbRoute(cleanCallsign)
                if (resp.isSuccessful) {
                    AviationParsers.parseAdsbdbRoute(key, cleanCallsign, resp.body()?.string().orEmpty())
                } else null
            }.getOrNull()

            val liveRoute = adsbdbRoute ?: runCatching {
                val resp = enrichmentApi.getHexDbRoute(cleanCallsign)
                if (resp.isSuccessful) {
                    AviationParsers.parseHexDbRoute(key, cleanCallsign, resp.body()?.string().orEmpty())
                } else null
            }.getOrNull()

            if (liveRoute != null && liveRoute.hasAnyEndpoint) {
                val enriched = enrichRouteWithCatalog(liveRoute)
                _aircraftRoutes.update { it + (key to enriched) }
                return@withContext
            }
        }

        // 2. Fallback to OpenSky historical flights archive (enriched with local airport catalog)
        try {
            val endSec = System.currentTimeMillis() / 1000L
            val beginSec = endSec - 36L * 3600L
            val resp = apiService.getAircraftFlights(key, beginSec, endSec)
            if (resp.isSuccessful) {
                val flights = AviationParsers.parseOpenSkyFlights(resp.body()?.string().orEmpty(), isDeparture = false)
                flights.firstOrNull { !it.estDepartureAirport.isNullOrBlank() || !it.estArrivalAirport.isNullOrBlank() }
                    ?.let { flight ->
                        val fallback = FlightRoute(
                            icao24 = key,
                            callsign = cleanCallsign ?: flight.callsign.takeIf { it.isNotBlank() },
                            origin = flight.estDepartureAirport?.trim()?.uppercase()
                                ?.takeIf { it.isNotBlank() }
                                ?.let { RouteAirportEndpoint(icao = it) },
                            destination = flight.estArrivalAirport?.trim()?.uppercase()
                                ?.takeIf { it.isNotBlank() }
                                ?.let { RouteAirportEndpoint(icao = it) },
                            departureTimeSec = flight.firstSeenSec.takeIf { it > 0L },
                            arrivalTimeSec = flight.lastSeenSec.takeIf { it > 0L },
                            source = "OpenSky Archive",
                            isHistoricalFallback = true
                        )
                        val enriched = enrichRouteWithCatalog(fallback)
                        _aircraftRoutes.update { it + (key to enriched) }
                    }
            }
        } catch (_: Exception) {
            // Optional enrichment
        }
    }

    private suspend fun enrichRouteWithCatalog(route: FlightRoute): FlightRoute {
        val lookup = getCatalogLookup()
        if (lookup.isEmpty()) return route
        return route.copy(
            origin = enrichEndpoint(route.origin, lookup),
            destination = enrichEndpoint(route.destination, lookup)
        )
    }

    private fun enrichEndpoint(
        endpoint: RouteAirportEndpoint?,
        lookup: Map<String, AirportEntity>
    ): RouteAirportEndpoint? {
        if (endpoint == null) return null
        val matched = endpoint.icao?.trim()?.uppercase()?.let { lookup[it] }
            ?: endpoint.iata?.trim()?.uppercase()?.let { lookup[it] }
            ?: return endpoint
        return RouteAirportEndpoint(
            icao = endpoint.icao?.takeIf { it.isNotBlank() } ?: matched.icao.takeIf { it.isNotBlank() },
            iata = endpoint.iata?.takeIf { it.isNotBlank() } ?: matched.iata.takeIf { it.isNotBlank() },
            name = endpoint.name?.takeIf { it.isNotBlank() } ?: matched.name.takeIf { it.isNotBlank() },
            city = endpoint.city?.takeIf { it.isNotBlank() } ?: matched.city.takeIf { it.isNotBlank() },
            country = endpoint.country?.takeIf { it.isNotBlank() } ?: matched.country.takeIf { it.isNotBlank() },
            latitude = endpoint.latitude ?: matched.latitude,
            longitude = endpoint.longitude ?: matched.longitude
        )
    }

    suspend fun toggleSaveAircraft(aircraft: AircraftState, currentlySaved: Boolean) {
        if (currentlySaved) {
            savedDao.deleteSavedAircraft(aircraft.icao24)
        } else {
            savedDao.insertSavedAircraft(
                SavedAircraftEntity(
                    icao24 = aircraft.icao24,
                    callsign = aircraft.displayCallsign,
                    originCountry = aircraft.originCountry,
                    savedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun removeSavedAircraft(icao24: String) {
        savedDao.deleteSavedAircraft(icao24)
    }

    suspend fun toggleSaveAirport(iata: String, currentlySaved: Boolean) {
        if (currentlySaved) {
            savedDao.deleteSavedAirport(iata)
        } else {
            savedDao.insertSavedAirport(SavedAirportEntity(iata, System.currentTimeMillis()))
        }
    }

    suspend fun saveRegion(name: String, lat: Double, lon: Double, zoom: Float) {
        savedDao.insertSavedRegion(
            SavedRegionEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                centerLat = lat,
                centerLon = lon,
                zoom = zoom,
                savedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteRegion(id: String) {
        savedDao.deleteSavedRegion(id)
    }

    suspend fun recordSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            savedDao.insertRecentSearch(RecentSearchEntity(trimmed, System.currentTimeMillis()))
        }
    }

    suspend fun clearRecentSearches() {
        savedDao.clearRecentSearches()
    }

    suspend fun recordRecentlyViewed(aircraft: AircraftState) {
        savedDao.insertRecentlyViewed(
            RecentlyViewedEntity(
                icao24 = aircraft.icao24,
                callsign = aircraft.displayCallsign,
                subtitle = "${aircraft.originCountry} · ${aircraft.icao24.uppercase()}",
                viewedAtMillis = System.currentTimeMillis()
            )
        )
    }
}

object AircraftInterpolator {
    /**
     * Smoothly advances aircraft position for visual continuity up to a strict 15-second cap.
     * Never extrapolates stale or cached aircraft.
     */
    fun interpolate(aircraft: AircraftState, nowEpochSec: Long): Pair<Double, Double> {
        return interpolateAtMillis(aircraft, nowEpochSec * 1000L)
    }

    fun interpolateAtMillis(aircraft: AircraftState, nowEpochMillis: Long): Pair<Double, Double> {
        if (aircraft.isFromCache || aircraft.onGround) return aircraft.latitude to aircraft.longitude
        val speed = aircraft.velocityMps ?: return aircraft.latitude to aircraft.longitude
        val heading = aircraft.trueTrackDeg ?: return aircraft.latitude to aircraft.longitude
        val refTimeSec = aircraft.timePositionSec ?: aircraft.lastContactSec
        val dtSec = ((nowEpochMillis - refTimeSec * 1000L) / 1000.0).coerceIn(0.0, 15.0)
        if (dtSec <= 0.0) return aircraft.latitude to aircraft.longitude

        val distanceMeters = speed * dtSec
        val radHeading = Math.toRadians(heading)
        val dLat = (distanceMeters * cos(radHeading)) / 111_320.0
        val cosLat = cos(Math.toRadians(aircraft.latitude)).coerceAtLeast(0.1)
        val dLon = (distanceMeters * kotlin.math.sin(radHeading)) / (111_320.0 * cosLat)
        return (aircraft.latitude + dLat).coerceIn(-85.0, 85.0) to
            (((aircraft.longitude + dLon + 540.0) % 360.0) - 180.0)
    }
}
