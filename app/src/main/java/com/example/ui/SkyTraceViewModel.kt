package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alerts.AirspaceAlertNotifier
import com.example.data.local.AirportSearchEngine
import com.example.data.local.AirportViewportFilter
import com.example.data.local.PreferencesRepository
import com.example.data.local.SkyTraceDatabase
import com.example.data.remote.AviationEnrichmentApi
import com.example.data.remote.OpenSkyApiService
import com.example.data.repository.AircraftInterpolator
import com.example.data.repository.AirportBoardData
import com.example.data.repository.BoundingBox
import com.example.data.repository.FeedStatus
import com.example.data.repository.SkyTraceRepository
import com.example.domain.model.AircraftCategory
import com.example.domain.model.AircraftClassifier
import com.example.domain.model.AircraftMetadata
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.AirportFlight
import com.example.domain.model.AirspaceAlert
import com.example.domain.model.AlertSeverity
import com.example.domain.model.AltitudeUnit
import com.example.domain.model.DistanceUnit
import com.example.domain.model.FlightRoute
import com.example.domain.model.MetarReport
import com.example.domain.model.RecentSearchItem
import com.example.domain.model.RecentlyViewedItem
import com.example.domain.model.SavedAircraftItem
import com.example.domain.model.SavedRegion
import com.example.domain.model.SpeedUnit
import com.example.domain.model.ThemeMode
import com.example.domain.model.TrackPoint
import com.example.domain.model.TrafficFilter
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.map.CameraCommand
import com.example.ui.map.LatLon
import com.example.ui.map.MapCameraState
import com.example.widget.updateAllSkyTraceWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SkyTraceViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SkyTraceDatabase.getInstance(application)
    private val preferencesRepo = PreferencesRepository(application)
    private val repository = SkyTraceRepository(
        appContext = application,
        apiService = OpenSkyApiService.create(),
        enrichmentApi = AviationEnrichmentApi.create(),
        airportDao = database.airportDao(),
        savedDao = database.savedDao(),
        cachedAircraftDao = database.cachedAircraftDao(),
        aircraftMetadataDao = database.aircraftMetadataDao(),
        metarDao = database.metarDao()
    )

    val preferences: StateFlow<UserPreferences> = preferencesRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val airports: StateFlow<List<Airport>> = repository.airports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedAircraft: StateFlow<List<SavedAircraftItem>> = repository.savedAircraft
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedAirportCodes: StateFlow<Set<String>> = repository.savedAirportCodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val savedRegions: StateFlow<List<SavedRegion>> = repository.savedRegions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSearches: StateFlow<List<RecentSearchItem>> = repository.recentSearches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyViewed: StateFlow<List<RecentlyViewedItem>> = repository.recentlyViewed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aircraftMetadataMap: StateFlow<Map<String, AircraftMetadata>> = repository.aircraftMetadataMap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val metarMap: StateFlow<Map<String, MetarReport>> = repository.metarMap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val stableAircraft: StateFlow<List<AircraftState>> = repository.aircraftStates
    val airportBoards: StateFlow<Map<String, AirportBoardData>> = repository.airportBoards
    val aircraftRoutes: StateFlow<Map<String, FlightRoute>> = repository.aircraftRoutes
    val feedStatus: StateFlow<FeedStatus> = repository.feedStatus
    val sessionTrails: StateFlow<Map<String, List<TrackPoint>>> = repository.sessionTrails
    val loadingEnrichmentIcaos: StateFlow<Set<String>> = repository.loadingEnrichmentIcaos

    private val _cameraState = MutableStateFlow(MapCameraState(centerLat = 51.35, centerLon = 0.25, zoom = 6.2f))
    val cameraState: StateFlow<MapCameraState> = _cameraState.asStateFlow()

    private val _cameraCommand = MutableStateFlow<CameraCommand?>(null)
    val cameraCommand: StateFlow<CameraCommand?> = _cameraCommand.asStateFlow()

    private val _mapBearingDeg = MutableStateFlow(0.0)
    val mapBearingDeg: StateFlow<Double> = _mapBearingDeg.asStateFlow()

    private val _mapSearchQuery = MutableStateFlow("")
    val mapSearchQuery: StateFlow<String> = _mapSearchQuery.asStateFlow()

    private val _searchScreenQuery = MutableStateFlow("")
    val searchScreenQuery: StateFlow<String> = _searchScreenQuery.asStateFlow()

    private val _trafficFilter = MutableStateFlow(TrafficFilter.ALL)
    val trafficFilter: StateFlow<TrafficFilter> = _trafficFilter.asStateFlow()

    private val _selectedIcao24 = MutableStateFlow<String?>(null)
    val selectedIcao24: StateFlow<String?> = _selectedIcao24.asStateFlow()

    private val _selectedMapAirportIata = MutableStateFlow<String?>(null)
    val selectedMapAirportIata: StateFlow<String?> = _selectedMapAirportIata.asStateFlow()

    private val _isFollowingSelected = MutableStateFlow(false)
    val isFollowingSelected: StateFlow<Boolean> = _isFollowingSelected.asStateFlow()

    private val _isFollowPausedByPan = MutableStateFlow(false)
    val isFollowPausedByPan: StateFlow<Boolean> = _isFollowPausedByPan.asStateFlow()

    private val _isSummaryCollapsed = MutableStateFlow(false)
    val isSummaryCollapsed: StateFlow<Boolean> = _isSummaryCollapsed.asStateFlow()

    private val _measureMode = MutableStateFlow(false)
    val measureMode: StateFlow<Boolean> = _measureMode.asStateFlow()

    private val _measurePoints = MutableStateFlow<List<LatLon>>(emptyList())
    val measurePoints: StateFlow<List<LatLon>> = _measurePoints.asStateFlow()

    private val _userLocation = MutableStateFlow<LatLon?>(null)
    val userLocation: StateFlow<LatLon?> = _userLocation.asStateFlow()

    private val _airspaceAlerts = MutableStateFlow<List<AirspaceAlert>>(emptyList())
    val airspaceAlerts: StateFlow<List<AirspaceAlert>> = _airspaceAlerts.asStateFlow()

    private val _interpolationTickMs = MutableStateFlow(System.currentTimeMillis())
    private val _isMapSurfaceActive = MutableStateFlow(true)
    private val _isMapGesturing = MutableStateFlow(false)

    private var lastVisibleBounds: BoundingBox = BoundingBox(48.0, -4.0, 54.5, 4.5)
    private var fetchDebounceJob: Job? = null
    private var commandCounter = 0L
    private val notifiedAlertIds = HashSet<String>()
    private var lastWidgetUpdateMillis = 0L

    val displayedAircraft: StateFlow<List<AircraftState>> = combine(
        repository.aircraftStates,
        _mapSearchQuery,
        _trafficFilter,
        _interpolationTickMs,
        aircraftMetadataMap
    ) { states, query, filter, tickMs, metaMap ->
        val q = query.trim().lowercase()
        val result = ArrayList<AircraftState>(states.size)
        for (ac in states) {
            val matchesFilter = when (filter) {
                TrafficFilter.ALL -> true
                TrafficFilter.AIRBORNE -> !ac.onGround
                TrafficFilter.HIGH_ALTITUDE -> !ac.onGround && (ac.effectiveAltitudeMeters ?: 0.0) >= 6096.0
                TrafficFilter.CLIMBING -> !ac.onGround && (ac.verticalRateMps ?: 0.0) > 1.5
                TrafficFilter.DESCENDING -> !ac.onGround && (ac.verticalRateMps ?: 0.0) < -1.5
                TrafficFilter.HEAVY -> AircraftClassifier.classify(ac, metaMap[ac.icao24.lowercase()]) == AircraftCategory.HEAVY
                TrafficFilter.HELI -> AircraftClassifier.classify(ac, metaMap[ac.icao24.lowercase()]) == AircraftCategory.HELI
                TrafficFilter.EMERGENCY -> ac.isEmergencySquawk
            }
            if (!matchesFilter) continue
            if (q.isNotEmpty()) {
                val meta = metaMap[ac.icao24.lowercase()]
                val matchesQuery = ac.displayCallsign.lowercase().contains(q) ||
                    ac.icao24.lowercase().contains(q) ||
                    ac.originCountry.lowercase().contains(q) ||
                    (ac.squawk?.contains(q) == true) ||
                    (meta?.registration?.lowercase()?.contains(q) == true) ||
                    (meta?.modelName?.lowercase()?.contains(q) == true) ||
                    (meta?.typeCode?.lowercase()?.contains(q) == true)
                if (!matchesQuery) continue
            }
            val (interpLat, interpLon) = AircraftInterpolator.interpolateAtMillis(ac, tickMs)
            result.add(
                if (interpLat == ac.latitude && interpLon == ac.longitude) ac
                else ac.copy(latitude = interpLat, longitude = interpLon)
            )
        }
        result
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedAircraft: StateFlow<AircraftState?> = combine(
        displayedAircraft,
        _selectedIcao24
    ) { list, selectedId ->
        if (selectedId != null) list.firstOrNull { it.icao24 == selectedId } else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val referenceCenter: StateFlow<LatLon> = combine(_userLocation, _cameraState) { loc, cam ->
        loc ?: LatLon(cam.centerLat, cam.centerLon)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LatLon(51.4700, -0.4543))

    val visibleMapAirports: StateFlow<List<Airport>> = combine(
        airports,
        _cameraState,
        _selectedMapAirportIata
    ) { allAirports, cam, selectedCode ->
        AirportViewportFilter.selectForMap(
            airports = allAirports,
            bounds = lastVisibleBounds,
            zoom = cam.zoom,
            selectedAirportCode = selectedCode
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.initializeSeedDataAndCache()
            repository.refreshStates(lastVisibleBounds, _selectedIcao24.value)
        }

        // Periodic polling loop respecting user refresh setting
        viewModelScope.launch {
            while (isActive) {
                val intervalMs = (preferences.value.refreshIntervalSeconds * 1000L).coerceAtLeast(10_000L)
                delay(intervalMs)
                repository.refreshStates(lastVisibleBounds, _selectedIcao24.value)
            }
        }

        // Live 1-second rate-limit countdown and automatic recovery when cooldown finishes
        viewModelScope.launch {
            var wasRateLimited = false
            while (isActive) {
                delay(1000L)
                val remaining = repository.getRateLimitRemainingSeconds()
                if (remaining > 0) {
                    wasRateLimited = true
                    repository.updateRateLimitCountdown()
                } else if (wasRateLimited) {
                    wasRateLimited = false
                    repository.refreshStates(lastVisibleBounds, _selectedIcao24.value)
                }
            }
        }

        // Smooth 1s radar interpolation heartbeat (paused during active map pan/zoom gestures or non-map tabs)
        viewModelScope.launch {
            var followCounter = 0
            while (isActive) {
                delay(1000L)
                val hasAirborne = repository.aircraftStates.value.any { !it.onGround }
                if (_isMapSurfaceActive.value && !_isMapGesturing.value && hasAirborne) {
                    _interpolationTickMs.value = System.currentTimeMillis()
                    followCounter++
                    if (_isFollowingSelected.value && followCounter % 2 == 0) {
                        val ac = selectedAircraft.value
                        if (ac != null) {
                            val bearing = if (preferences.value.trackUpEnabled) ac.trueTrackDeg ?: 0.0 else null
                            issueCameraCommand(ac.latitude, ac.longitude, _cameraState.value.zoom, bearing = bearing)
                        }
                    }
                }
            }
        }

        // Auto-select one initial airborne flight & update widget (throttled on IO)
        viewModelScope.launch {
            var didInitialSelect = false
            repository.aircraftStates.collect { list ->
                if (!didInitialSelect && list.isNotEmpty() && _selectedIcao24.value == null) {
                    val cam = _cameraState.value
                    val nearest = list
                        .filter { !it.onGround }
                        .minByOrNull {
                            UnitFormatters.distanceNauticalMiles(cam.centerLat, cam.centerLon, it.latitude, it.longitude)
                        } ?: list.first()
                    _selectedIcao24.value = nearest.icao24
                    didInitialSelect = true
                    repository.fetchAircraftMetadata(nearest.icao24)
                    repository.fetchAircraftRoute(nearest.icao24, nearest.callsign)
                }
                val now = System.currentTimeMillis()
                if (list.isNotEmpty() && now - lastWidgetUpdateMillis >= 15_000L) {
                    lastWidgetUpdateMillis = now
                    launch(Dispatchers.IO) {
                        updateAllSkyTraceWidgets(getApplication())
                    }
                }
            }
        }

        // Re-evaluate airspace alerts on Default dispatcher
        viewModelScope.launch {
            combine(
                repository.aircraftStates,
                preferences,
                savedAircraft,
                referenceCenter
            ) { states, prefs, saved, ref ->
                Quad(states, prefs, saved, ref)
            }
                .flowOn(Dispatchers.Default)
                .collect { (states, prefs, saved, ref) ->
                    if (states.isNotEmpty()) {
                        evaluateAirspaceAlerts(states, prefs, saved, ref)
                    } else {
                        _airspaceAlerts.value = emptyList()
                    }
                }
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun evaluateAirspaceAlerts(
        states: List<AircraftState>,
        prefs: UserPreferences,
        saved: List<SavedAircraftItem>,
        ref: LatLon
    ) {
        val savedIds = saved.map { it.icao24 }.toSet()
        val now = System.currentTimeMillis()
        val generated = mutableListOf<AirspaceAlert>()

        for (ac in states) {
            if (prefs.squawkAlertsEnabled && ac.isEmergencySquawk) {
                val meaning = when (ac.squawk) {
                    "7500" -> "Hijack / Unlawful Interference"
                    "7600" -> "Radio Failure"
                    else -> "General Emergency"
                }
                generated.add(
                    AirspaceAlert(
                        id = "sq_${ac.icao24}_${ac.squawk}",
                        title = "Squawk ${ac.squawk} · ${ac.displayCallsign}",
                        subtitle = "$meaning · ${ac.originCountry}",
                        icao24 = ac.icao24,
                        severity = AlertSeverity.EMERGENCY,
                        timestampMillis = now
                    )
                )
            }
            if (prefs.overheadWatchEnabled && !ac.onGround) {
                val distNm = UnitFormatters.distanceNauticalMiles(ref.lat, ref.lon, ac.latitude, ac.longitude)
                if (distNm <= prefs.overheadWatchRadiusNm) {
                    generated.add(
                        AirspaceAlert(
                            id = "watch_${ac.icao24}",
                            title = "Overhead · ${ac.displayCallsign}",
                            subtitle = "${UnitFormatters.formatDistance(distNm, prefs.distanceUnit)} · ${
                                UnitFormatters.formatAltitude(ac.effectiveAltitudeMeters, prefs.altitudeUnit)
                            }",
                            icao24 = ac.icao24,
                            severity = AlertSeverity.WATCH,
                            timestampMillis = now
                        )
                    )
                }
            }
            if (savedIds.contains(ac.icao24) && !ac.onGround) {
                generated.add(
                    AirspaceAlert(
                        id = "saved_${ac.icao24}",
                        title = "Saved Flight Live · ${ac.displayCallsign}",
                        subtitle = "${UnitFormatters.formatAltitude(ac.effectiveAltitudeMeters, prefs.altitudeUnit)} · ${ac.originCountry}",
                        icao24 = ac.icao24,
                        severity = AlertSeverity.SAVED,
                        timestampMillis = now
                    )
                )
            }
        }

        val sorted = generated
            .sortedBy { it.severity.ordinal }
            .distinctBy { it.id }
            .take(15)

        _airspaceAlerts.value = sorted
        if (sorted.isNotEmpty()) {
            sorted.firstOrNull { !notifiedAlertIds.contains(it.id) }?.let { fresh ->
                notifiedAlertIds.add(fresh.id)
                if (prefs.overheadWatchEnabled || fresh.severity == AlertSeverity.EMERGENCY) {
                    AirspaceAlertNotifier.notifyAlert(getApplication(), fresh)
                }
            }
        }
    }

    private fun issueCameraCommand(
        lat: Double,
        lon: Double,
        zoom: Float,
        bearing: Double? = null,
        tilt: Double? = null
    ) {
        val clampedZoom = zoom.coerceIn(1.2f, 15.0f)
        _cameraState.value = MapCameraState(lat, lon, clampedZoom)
        _cameraCommand.value = CameraCommand(++commandCounter, lat, lon, clampedZoom, bearing, tilt)
    }

    fun setMapSurfaceActive(active: Boolean) {
        _isMapSurfaceActive.value = active
        if (active) {
            _interpolationTickMs.value = System.currentTimeMillis()
        } else {
            _isMapGesturing.value = false
        }
    }

    fun setMapGesturing(gesturing: Boolean) {
        _isMapGesturing.value = gesturing
    }

    fun onMapCameraIdle(centerLat: Double, centerLon: Double, zoom: Float, bearing: Double, bounds: BoundingBox) {
        _isMapGesturing.value = false
        _cameraState.value = MapCameraState(centerLat, centerLon, zoom)
        _mapBearingDeg.value = bearing
        lastVisibleBounds = bounds
        scheduleViewportRefresh()
    }

    fun onUserPanGesture() {
        _isMapGesturing.value = true
        if (_isFollowingSelected.value) {
            _isFollowingSelected.value = false
            _isFollowPausedByPan.value = true
        }
    }

    fun resumeFollowing() {
        val ac = selectedAircraft.value ?: return
        _isFollowingSelected.value = true
        _isFollowPausedByPan.value = false
        val bearing = if (preferences.value.trackUpEnabled) ac.trueTrackDeg ?: 0.0 else null
        issueCameraCommand(ac.latitude, ac.longitude, maxOf(_cameraState.value.zoom, 6.8f), bearing = bearing)
    }

    fun resetNorthUp() {
        viewModelScope.launch {
            preferencesRepo.setTrackUpEnabled(false)
            val cam = _cameraState.value
            issueCameraCommand(cam.centerLat, cam.centerLon, cam.zoom, bearing = 0.0)
        }
    }

    fun toggleTrackUp() {
        val next = !preferences.value.trackUpEnabled
        viewModelScope.launch {
            preferencesRepo.setTrackUpEnabled(next)
            val ac = selectedAircraft.value
            val cam = _cameraState.value
            val bearing = if (next && ac?.trueTrackDeg != null) ac.trueTrackDeg else 0.0
            issueCameraCommand(cam.centerLat, cam.centerLon, cam.zoom, bearing = bearing)
        }
    }

    fun zoomIn() {
        val cam = _cameraState.value
        issueCameraCommand(cam.centerLat, cam.centerLon, cam.zoom + 1.0f)
    }

    fun zoomOut() {
        val cam = _cameraState.value
        issueCameraCommand(cam.centerLat, cam.centerLon, cam.zoom - 1.0f)
    }

    fun recenterOnLocationOrHome() {
        val target = _userLocation.value ?: LatLon(51.4700, -0.4543)
        _isFollowingSelected.value = false
        _isFollowPausedByPan.value = false
        issueCameraCommand(target.lat, target.lon, 6.2f, bearing = 0.0)
    }

    fun updateUserLocation(lat: Double, lon: Double) {
        _userLocation.value = LatLon(lat, lon)
        _isFollowingSelected.value = false
        _isFollowPausedByPan.value = false
        issueCameraCommand(lat, lon, 6.4f, bearing = 0.0)
    }

    fun focusOnCoordinates(lat: Double, lon: Double, zoom: Float = 7.2f) {
        _isFollowingSelected.value = false
        _isFollowPausedByPan.value = false
        issueCameraCommand(lat, lon, zoom)
    }

    fun focusOnAircraft(icao24: String) {
        _selectedIcao24.value = icao24
        _selectedMapAirportIata.value = null
        _isSummaryCollapsed.value = false
        _isFollowPausedByPan.value = false
        val target = displayedAircraft.value.firstOrNull { it.icao24 == icao24 }
            ?: repository.aircraftStates.value.firstOrNull { it.icao24.equals(icao24, ignoreCase = true) }
        if (target != null) {
            issueCameraCommand(target.latitude, target.longitude, maxOf(_cameraState.value.zoom, 6.5f))
        }
        loadAircraftDetails(icao24, target?.callsign)
    }

    fun selectAircraftByIcao(icao24: String?) {
        if (icao24 == null) {
            selectAircraft(null)
            _selectedMapAirportIata.value = null
        } else {
            val found = displayedAircraft.value.firstOrNull { it.icao24 == icao24 }
                ?: repository.aircraftStates.value.firstOrNull { it.icao24.equals(icao24, ignoreCase = true) }
            selectAircraft(found)
        }
    }

    fun selectAircraft(aircraft: AircraftState?) {
        _selectedIcao24.value = aircraft?.icao24
        _selectedMapAirportIata.value = null
        _isFollowingSelected.value = false
        _isFollowPausedByPan.value = false
        if (aircraft != null) {
            _isSummaryCollapsed.value = false
            viewModelScope.launch {
                repository.recordRecentlyViewed(aircraft)
                loadAircraftDetails(aircraft.icao24, aircraft.callsign)
            }
        }
    }

    fun selectMapAirport(code: String?) {
        val ap = if (code != null) {
            airports.value.firstOrNull {
                it.displayCode.equals(code, ignoreCase = true) ||
                    it.iata.equals(code, ignoreCase = true) ||
                    it.icao.equals(code, ignoreCase = true)
            }
        } else null
        _selectedMapAirportIata.value = ap?.displayCode ?: code
        if (ap != null) {
            _selectedIcao24.value = null
            loadAirportEnrichment(ap)
        } else if (code != null) {
            _selectedIcao24.value = null
        }
    }

    fun loadAirportEnrichment(airport: Airport, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            repository.fetchMetar(airport.icao, forceRefresh = forceRefresh)
            repository.fetchAirportBoard(airport.icao, forceRefresh = forceRefresh)
        }
    }

    fun loadAircraftDetails(icao24: String, callsign: String? = null) {
        if (icao24.isBlank()) return
        val resolvedCallsign = callsign
            ?: displayedAircraft.value.firstOrNull { it.icao24.equals(icao24, ignoreCase = true) }?.callsign
            ?: repository.aircraftStates.value.firstOrNull { it.icao24.equals(icao24, ignoreCase = true) }?.callsign
        viewModelScope.launch {
            repository.fetchAircraftTrack(icao24)
            repository.fetchAircraftMetadata(icao24)
            repository.fetchAircraftRoute(icao24, resolvedCallsign)
        }
    }

    fun toggleMeasureMode() {
        val next = !_measureMode.value
        _measureMode.value = next
        if (!next) {
            _measurePoints.value = emptyList()
        }
    }

    fun addMeasurePoint(point: LatLon) {
        _measureMode.value = true
        _measurePoints.update { current ->
            when {
                current.isEmpty() -> listOf(point)
                current.size == 1 -> current + point
                else -> listOf(point)
            }
        }
    }

    fun clearMeasurePoints() {
        _measurePoints.value = emptyList()
        _measureMode.value = false
    }

    fun toggleSummaryCollapsed() {
        _isSummaryCollapsed.update { !it }
    }

    fun toggleFollowSelected(aircraft: AircraftState) {
        val newFollow = !(_isFollowingSelected.value && _selectedIcao24.value == aircraft.icao24)
        _selectedIcao24.value = aircraft.icao24
        _isFollowingSelected.value = newFollow
        _isFollowPausedByPan.value = false
        if (newFollow) {
            val bearing = if (preferences.value.trackUpEnabled) aircraft.trueTrackDeg ?: 0.0 else null
            issueCameraCommand(aircraft.latitude, aircraft.longitude, maxOf(_cameraState.value.zoom, 6.8f), bearing = bearing)
        }
    }

    fun loadTrackForAircraft(icao24: String) {
        loadAircraftDetails(icao24)
    }

    fun setMapSearchQuery(query: String) {
        _mapSearchQuery.value = query
    }

    fun setSearchScreenQuery(query: String) {
        _searchScreenQuery.value = query
    }

    /**
     * Submits the map search bar query: if an exact aircraft or airport match exists, focuses on it;
     * otherwise syncs the query into the dedicated Search tab and returns true so the UI can navigate.
     */
    fun submitMapSearch(): Boolean {
        val q = _mapSearchQuery.value.trim()
        if (q.isEmpty()) {
            _searchScreenQuery.value = ""
            return true
        }
        val lower = q.lowercase()
        val exactAc = displayedAircraft.value.firstOrNull {
            it.displayCallsign.equals(q, ignoreCase = true) ||
                it.icao24.equals(q, ignoreCase = true)
        }
        if (exactAc != null) {
            focusOnAircraft(exactAc.icao24)
            recordSearch(q)
            return false
        }
        val exactAirport = airports.value.firstOrNull {
            (it.iata.isNotBlank() && it.iata.equals(q, ignoreCase = true)) ||
                (it.icao.isNotBlank() && it.icao.equals(q, ignoreCase = true)) ||
                it.city.equals(lower, ignoreCase = true)
        } ?: if (q.length >= 3) {
            val ref = referenceCenter.value
            AirportSearchEngine.search(airports.value, q, ref.lat, ref.lon, limit = 1)
                .firstOrNull { it.city.equals(q, ignoreCase = true) || it.name.equals(q, ignoreCase = true) }
        } else null
        if (exactAirport != null) {
            focusOnCoordinates(exactAirport.latitude, exactAirport.longitude, zoom = 10.5f)
            selectMapAirport(exactAirport.displayCode)
            recordSearch(q)
            return false
        }
        _searchScreenQuery.value = q
        recordSearch(q)
        return true
    }

    fun setTrafficFilter(filter: TrafficFilter) {
        _trafficFilter.value = filter
    }

    fun manualRefresh() {
        viewModelScope.launch {
            repository.refreshStates(lastVisibleBounds, _selectedIcao24.value)
        }
    }

    private fun scheduleViewportRefresh() {
        fetchDebounceJob?.cancel()
        fetchDebounceJob = viewModelScope.launch {
            delay(750L)
            repository.refreshStates(lastVisibleBounds, _selectedIcao24.value)
        }
    }

    fun toggleSaveAircraft(aircraft: AircraftState) {
        viewModelScope.launch {
            val isSaved = savedAircraft.value.any { it.icao24 == aircraft.icao24 }
            repository.toggleSaveAircraft(aircraft, isSaved)
        }
    }

    fun removeSavedAircraft(icao24: String) {
        viewModelScope.launch {
            repository.removeSavedAircraft(icao24)
        }
    }

    fun toggleSaveAirport(iata: String) {
        viewModelScope.launch {
            val isSaved = savedAirportCodes.value.contains(iata)
            repository.toggleSaveAirport(iata, isSaved)
        }
    }

    fun saveCurrentMapRegion(name: String) {
        val cam = _cameraState.value
        viewModelScope.launch {
            repository.saveRegion(name, cam.centerLat, cam.centerLon, cam.zoom)
        }
    }

    fun deleteRegion(id: String) {
        viewModelScope.launch {
            repository.deleteRegion(id)
        }
    }

    fun recordSearch(query: String) {
        viewModelScope.launch {
            repository.recordSearch(query)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            repository.clearRecentSearches()
        }
    }

    fun setAltitudeUnit(unit: AltitudeUnit) = viewModelScope.launch { preferencesRepo.setAltitudeUnit(unit) }
    fun setSpeedUnit(unit: SpeedUnit) = viewModelScope.launch { preferencesRepo.setSpeedUnit(unit) }
    fun setDistanceUnit(unit: DistanceUnit) = viewModelScope.launch { preferencesRepo.setDistanceUnit(unit) }
    fun setShowFlightLabels(show: Boolean) = viewModelScope.launch { preferencesRepo.setShowFlightLabels(show) }
    fun setShowDistanceRings(show: Boolean) = viewModelScope.launch { preferencesRepo.setShowDistanceRings(show) }
    fun setShowFlightTrails(show: Boolean) = viewModelScope.launch { preferencesRepo.setShowFlightTrails(show) }
    fun setRefreshIntervalSeconds(sec: Int) = viewModelScope.launch { preferencesRepo.setRefreshIntervalSeconds(sec) }
    fun setRadarSpectrumEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setRadarSpectrumEnabled(enabled) }
    fun setTerrain3dEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setTerrain3dEnabled(enabled) }
    fun setTrackUpEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setTrackUpEnabled(enabled) }
    fun setOverheadWatchEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setOverheadWatchEnabled(enabled) }
    fun setOverheadWatchRadiusNm(radiusNm: Int) = viewModelScope.launch { preferencesRepo.setOverheadWatchRadiusNm(radiusNm) }
    fun setSquawkAlertsEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setSquawkAlertsEnabled(enabled) }
    fun setAircraftClusteringEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setAircraftClusteringEnabled(enabled) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferencesRepo.setThemeMode(mode) }
}
