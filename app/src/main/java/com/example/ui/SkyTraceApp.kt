package com.example.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.SkyTraceBottomNavBar
import com.example.ui.components.TopLevelTab
import com.example.ui.screens.AircraftDetailsScreen
import com.example.ui.screens.AirportsScreen
import com.example.ui.screens.FlightDetailsScreen
import com.example.ui.screens.LiveMapScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen

private object Routes {
    const val LIVE_MAP = "live_map"
    const val SEARCH = "search"
    const val AIRPORTS = "airports"
    const val SAVED = "saved"
    const val SETTINGS = "settings"
    const val AIRCRAFT_DETAILS = "aircraft_details/{icao24}"
    const val FLIGHT_DETAILS = "flight_details/{icao24}"

    fun aircraftDetails(icao24: String) = "aircraft_details/$icao24"
    fun flightDetails(icao24: String) = "flight_details/$icao24"
}

@Composable
fun SkyTraceApp(
    isInPipMode: Boolean = false,
    onEnterPip: () -> Unit = {},
    onUpdateAutoPip: (Boolean) -> Unit = {},
    viewModel: SkyTraceViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val camera by viewModel.cameraState.collectAsStateWithLifecycle()
    val cameraCommand by viewModel.cameraCommand.collectAsStateWithLifecycle()
    val mapBearingDeg by viewModel.mapBearingDeg.collectAsStateWithLifecycle()
    val aircraftList by viewModel.displayedAircraft.collectAsStateWithLifecycle()
    val stableAircraft by viewModel.stableAircraft.collectAsStateWithLifecycle()
    val selectedAircraft by viewModel.selectedAircraft.collectAsStateWithLifecycle()
    val selectedIcao24 by viewModel.selectedIcao24.collectAsStateWithLifecycle()
    val selectedMapAirportIata by viewModel.selectedMapAirportIata.collectAsStateWithLifecycle()
    val isFollowingSelected by viewModel.isFollowingSelected.collectAsStateWithLifecycle()
    val isFollowPausedByPan by viewModel.isFollowPausedByPan.collectAsStateWithLifecycle()
    val isSummaryCollapsed by viewModel.isSummaryCollapsed.collectAsStateWithLifecycle()
    val mapSearchQuery by viewModel.mapSearchQuery.collectAsStateWithLifecycle()
    val searchScreenQuery by viewModel.searchScreenQuery.collectAsStateWithLifecycle()
    val trafficFilter by viewModel.trafficFilter.collectAsStateWithLifecycle()
    val measureMode by viewModel.measureMode.collectAsStateWithLifecycle()
    val measurePoints by viewModel.measurePoints.collectAsStateWithLifecycle()
    val referenceCenter by viewModel.referenceCenter.collectAsStateWithLifecycle()

    val airports by viewModel.airports.collectAsStateWithLifecycle()
    val visibleMapAirports by viewModel.visibleMapAirports.collectAsStateWithLifecycle()
    val savedAircraft by viewModel.savedAircraft.collectAsStateWithLifecycle()
    val savedAirportCodes by viewModel.savedAirportCodes.collectAsStateWithLifecycle()
    val savedRegions by viewModel.savedRegions.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val recentlyViewed by viewModel.recentlyViewed.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val feedStatus by viewModel.feedStatus.collectAsStateWithLifecycle()
    val sessionTrails by viewModel.sessionTrails.collectAsStateWithLifecycle()
    val aircraftMetadataMap by viewModel.aircraftMetadataMap.collectAsStateWithLifecycle()
    val metarMap by viewModel.metarMap.collectAsStateWithLifecycle()
    val airportBoards by viewModel.airportBoards.collectAsStateWithLifecycle()
    val aircraftRoutes by viewModel.aircraftRoutes.collectAsStateWithLifecycle()
    val airspaceAlerts by viewModel.airspaceAlerts.collectAsStateWithLifecycle()
    val loadingEnrichmentIcaos by viewModel.loadingEnrichmentIcaos.collectAsStateWithLifecycle()

    val activeTab = when (currentRoute) {
        Routes.LIVE_MAP -> TopLevelTab.MAP
        Routes.SEARCH -> TopLevelTab.SEARCH
        Routes.AIRPORTS -> TopLevelTab.AIRPORTS
        Routes.SAVED -> TopLevelTab.SAVED
        Routes.SETTINGS -> TopLevelTab.SETTINGS
        else -> null
    }

    val isMapActive = currentRoute == null || currentRoute == Routes.LIVE_MAP
    LaunchedEffect(isMapActive) {
        viewModel.setMapSurfaceActive(isMapActive)
    }

    LaunchedEffect(isFollowingSelected, activeTab) {
        onUpdateAutoPip(isFollowingSelected && activeTab == TopLevelTab.MAP)
    }

    fun navigateToTab(tab: TopLevelTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.LIVE_MAP,
                enterTransition = { fadeIn(animationSpec = tween(150)) },
                exitTransition = { fadeOut(animationSpec = tween(110)) },
                popEnterTransition = { fadeIn(animationSpec = tween(150)) },
                popExitTransition = { fadeOut(animationSpec = tween(110)) }
            ) {
                composable(Routes.LIVE_MAP) {
                    val track = selectedAircraft?.let { sessionTrails[it.icao24].orEmpty() }.orEmpty()
                    val selectedRoute = selectedAircraft?.let { aircraftRoutes[it.icao24.lowercase()] }
                    val selectedMapAirport = selectedMapAirportIata?.let { code ->
                        airports.firstOrNull {
                            it.displayCode.equals(code, ignoreCase = true) ||
                                it.iata.equals(code, ignoreCase = true) ||
                                it.icao.equals(code, ignoreCase = true)
                        }
                    }
                    val selectedMetadata = selectedAircraft?.let {
                        aircraftMetadataMap[it.icao24.lowercase()]
                    }
                    val selectedAirportMetar = selectedMapAirport?.let {
                        metarMap[it.icao.uppercase()]
                    }

                    LiveMapScreen(
                        camera = camera,
                        cameraCommand = cameraCommand,
                        mapBearingDeg = mapBearingDeg,
                        aircraftList = aircraftList,
                        airports = visibleMapAirports,
                        selectedAircraft = selectedAircraft,
                        selectedAircraftMetadata = selectedMetadata,
                        selectedTrack = track,
                        selectedRoute = selectedRoute,
                        selectedMapAirport = selectedMapAirport,
                        selectedAirportMetar = selectedAirportMetar,
                        isSelectedAirportSaved = selectedMapAirport?.let { savedAirportCodes.contains(it.displayCode) } == true,
                        airspaceAlerts = airspaceAlerts,
                        preferences = preferences,
                        feedStatus = feedStatus,
                        searchQuery = mapSearchQuery,
                        trafficFilter = trafficFilter,
                        isSummaryCollapsed = isSummaryCollapsed,
                        isFollowingSelected = isFollowingSelected,
                        isFollowPausedByPan = isFollowPausedByPan,
                        measureMode = measureMode,
                        measurePoints = measurePoints,
                        ringCenter = referenceCenter,
                        isInPipMode = isInPipMode,
                        onEnterPip = onEnterPip,
                        onToggleFollowSelected = viewModel::toggleFollowSelected,
                        onSearchQueryChange = viewModel::setMapSearchQuery,
                        onOpenSearchScreen = {
                            if (viewModel.submitMapSearch()) {
                                navigateToTab(TopLevelTab.SEARCH)
                            }
                        },
                        onTrafficFilterChange = viewModel::setTrafficFilter,
                        onCameraIdle = viewModel::onMapCameraIdle,
                        onUserPanGesture = viewModel::onUserPanGesture,
                        onResumeFollow = viewModel::resumeFollowing,
                        onToggleTrackUp = viewModel::toggleTrackUp,
                        onSelectAircraftIcao = viewModel::selectAircraftByIcao,
                        onSelectAirportIata = { iata -> viewModel.selectMapAirport(iata) },
                        onDismissAirportSheet = { viewModel.selectMapAirport(null) },
                        onToggleSaveAirport = viewModel::toggleSaveAirport,
                        onOpenAirportsScreen = {
                            viewModel.selectMapAirport(null)
                            navigateToTab(TopLevelTab.AIRPORTS)
                        },
                        onZoomIntoAirport = { ap ->
                            viewModel.focusOnCoordinates(ap.latitude, ap.longitude, zoom = 13.0f)
                        },
                        onZoomIn = viewModel::zoomIn,
                        onZoomOut = viewModel::zoomOut,
                        onZoomIntoCluster = { lat, lon, nextZoom ->
                            viewModel.focusOnCoordinates(lat, lon, zoom = nextZoom.toFloat())
                        },
                        onRecenter = viewModel::recenterOnLocationOrHome,
                        onLocationObtained = viewModel::updateUserLocation,
                        onToggleFlightTrails = viewModel::setShowFlightTrails,
                        onToggleDistanceRings = viewModel::setShowDistanceRings,
                        onToggleFlightLabels = viewModel::setShowFlightLabels,
                        onToggleClustering = viewModel::setAircraftClusteringEnabled,
                        onToggleRadarSpectrum = viewModel::setRadarSpectrumEnabled,
                        onToggleTerrain3d = viewModel::setTerrain3dEnabled,
                        onToggleOverheadWatch = viewModel::setOverheadWatchEnabled,
                        onToggleMeasureMode = viewModel::toggleMeasureMode,
                        onAddMeasurePoint = viewModel::addMeasurePoint,
                        onClearMeasure = viewModel::clearMeasurePoints,
                        onToggleSummaryCollapsed = viewModel::toggleSummaryCollapsed,
                        onInspectAircraft = { icao24 ->
                            navController.navigate(Routes.aircraftDetails(icao24))
                        },
                        onManualRefresh = viewModel::manualRefresh
                    )
                }

                composable(Routes.SEARCH) {
                    SearchScreen(
                        query = searchScreenQuery,
                        onQueryChange = viewModel::setSearchScreenQuery,
                        aircraftList = stableAircraft,
                        airports = airports,
                        aircraftMetadataMap = aircraftMetadataMap,
                        recentSearches = recentSearches,
                        referenceCenter = referenceCenter,
                        preferences = preferences,
                        onSelectAircraft = { ac ->
                            viewModel.selectAircraft(ac)
                            navController.navigate(Routes.aircraftDetails(ac.icao24))
                        },
                        onSelectAirport = { ap ->
                            viewModel.focusOnCoordinates(ap.latitude, ap.longitude, zoom = 10.0f)
                            viewModel.selectMapAirport(ap.displayCode)
                            navigateToTab(TopLevelTab.MAP)
                        },
                        onRecordSearch = viewModel::recordSearch,
                        onClearRecentSearches = viewModel::clearRecentSearches
                    )
                }

                composable(Routes.AIRPORTS) {
                    AirportsScreen(
                        airports = airports,
                        aircraftList = stableAircraft,
                        savedAirportCodes = savedAirportCodes,
                        metarMap = metarMap,
                        airportBoards = airportBoards,
                        referenceCenter = referenceCenter,
                        preferences = preferences,
                        onLoadAirportEnrichment = viewModel::loadAirportEnrichment,
                        onViewAirportOnMap = { ap ->
                            viewModel.focusOnCoordinates(ap.latitude, ap.longitude, zoom = 11.2f)
                            viewModel.selectMapAirport(ap.displayCode)
                            navigateToTab(TopLevelTab.MAP)
                        },
                        onToggleSaveAirport = viewModel::toggleSaveAirport,
                        onSelectAircraft = { ac ->
                            viewModel.selectAircraft(ac)
                            navController.navigate(Routes.aircraftDetails(ac.icao24))
                        }
                    )
                }

                composable(Routes.SAVED) {
                    SavedScreen(
                        savedAircraft = savedAircraft,
                        savedAirportCodes = savedAirportCodes,
                        savedRegions = savedRegions,
                        recentlyViewed = recentlyViewed,
                        liveAircraft = stableAircraft,
                        allAirports = airports,
                        airspaceAlerts = airspaceAlerts,
                        preferences = preferences,
                        onInspectAircraft = { icao24 ->
                            viewModel.focusOnAircraft(icao24)
                            navController.navigate(Routes.aircraftDetails(icao24))
                        },
                        onRemoveSavedAircraft = viewModel::removeSavedAircraft,
                        onViewAirportOnMap = { ap ->
                            viewModel.focusOnCoordinates(ap.latitude, ap.longitude, zoom = 11.2f)
                            viewModel.selectMapAirport(ap.displayCode)
                            navigateToTab(TopLevelTab.MAP)
                        },
                        onOpenRegionOnMap = { region ->
                            viewModel.focusOnCoordinates(region.centerLat, region.centerLon, region.zoom)
                            navigateToTab(TopLevelTab.MAP)
                        },
                        onSaveCurrentRegion = viewModel::saveCurrentMapRegion,
                        onDeleteRegion = viewModel::deleteRegion,
                        onToggleOverheadWatch = viewModel::setOverheadWatchEnabled,
                        onSetOverheadRadius = viewModel::setOverheadWatchRadiusNm
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        preferences = preferences,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetAltitudeUnit = viewModel::setAltitudeUnit,
                        onSetSpeedUnit = viewModel::setSpeedUnit,
                        onSetDistanceUnit = viewModel::setDistanceUnit,
                        onSetShowFlightLabels = viewModel::setShowFlightLabels,
                        onSetClustering = viewModel::setAircraftClusteringEnabled,
                        onSetShowDistanceRings = viewModel::setShowDistanceRings,
                        onSetShowFlightTrails = viewModel::setShowFlightTrails,
                        onSetRadarSpectrum = viewModel::setRadarSpectrumEnabled,
                        onSetTerrain3d = viewModel::setTerrain3dEnabled,
                        onSetTrackUp = viewModel::setTrackUpEnabled,
                        onSetOverheadWatch = viewModel::setOverheadWatchEnabled,
                        onSetOverheadRadius = viewModel::setOverheadWatchRadiusNm,
                        onSetSquawkAlerts = viewModel::setSquawkAlertsEnabled,
                        onSetRefreshInterval = viewModel::setRefreshIntervalSeconds
                    )
                }

                composable(
                    route = Routes.AIRCRAFT_DETAILS,
                    arguments = listOf(navArgument("icao24") { type = NavType.StringType }),
                    enterTransition = {
                        slideInVertically(animationSpec = tween(260)) { it / 4 } + fadeIn(tween(220))
                    },
                    exitTransition = { fadeOut(tween(160)) },
                    popEnterTransition = { fadeIn(tween(180)) },
                    popExitTransition = {
                        slideOutVertically(animationSpec = tween(220)) { it / 4 } + fadeOut(tween(180))
                    }
                ) { entry ->
                    val icao24 = entry.arguments?.getString("icao24").orEmpty()
                    val aircraft = stableAircraft.firstOrNull { it.icao24.equals(icao24, ignoreCase = true) }
                    val savedItem = savedAircraft.firstOrNull { it.icao24.equals(icao24, ignoreCase = true) }
                    val recentItem = recentlyViewed.firstOrNull { it.icao24.equals(icao24, ignoreCase = true) }
                    val isSaved = savedItem != null
                    val metadata = aircraftMetadataMap[icao24.lowercase()]
                    val flightRoute = aircraftRoutes[icao24.lowercase()]
                    val track = sessionTrails[icao24.lowercase()].orEmpty()
                    val isLoadingMeta = loadingEnrichmentIcaos.contains(icao24.lowercase())
                    AircraftDetailsScreen(
                        icao24 = icao24,
                        aircraft = aircraft,
                        savedItem = savedItem,
                        recentItem = recentItem,
                        metadata = metadata,
                        isLoadingMetadata = isLoadingMeta,
                        flightRoute = flightRoute,
                        trackPoints = track,
                        isSaved = isSaved,
                        isFollowing = isFollowingSelected && selectedIcao24 == icao24,
                        preferences = preferences,
                        onLoadMetadata = viewModel::loadAircraftDetails,
                        onCollapse = { navController.popBackStack() },
                        onToggleSave = viewModel::toggleSaveAircraft,
                        onRemoveSaved = viewModel::removeSavedAircraft,
                        onFollowOnMap = { ac ->
                            viewModel.toggleFollowSelected(ac)
                            navigateToTab(TopLevelTab.MAP)
                        },
                        onOpenFlightDetails = { id ->
                            navController.navigate(Routes.flightDetails(id))
                        }
                    )
                }

                composable(
                    route = Routes.FLIGHT_DETAILS,
                    arguments = listOf(navArgument("icao24") { type = NavType.StringType }),
                    enterTransition = {
                        slideInVertically(animationSpec = tween(260)) { it / 4 } + fadeIn(tween(220))
                    },
                    exitTransition = { fadeOut(tween(160)) },
                    popEnterTransition = { fadeIn(tween(180)) },
                    popExitTransition = {
                        slideOutVertically(animationSpec = tween(220)) { it / 4 } + fadeOut(tween(180))
                    }
                ) { entry ->
                    val icao24 = entry.arguments?.getString("icao24").orEmpty()
                    val aircraft = stableAircraft.firstOrNull { it.icao24.equals(icao24, ignoreCase = true) }
                    val savedItem = savedAircraft.firstOrNull { it.icao24.equals(icao24, ignoreCase = true) }
                    val isSaved = savedItem != null
                    val track = sessionTrails[icao24.lowercase()].orEmpty()
                    val metadata = aircraftMetadataMap[icao24.lowercase()]
                    val route = aircraftRoutes[icao24.lowercase()]
                    val isLoadingMeta = loadingEnrichmentIcaos.contains(icao24.lowercase())
                    FlightDetailsScreen(
                        icao24 = icao24,
                        aircraft = aircraft,
                        savedCallsign = savedItem?.callsign,
                        metadata = metadata,
                        isLoadingMetadata = isLoadingMeta,
                        route = route,
                        trackPoints = track,
                        isSaved = isSaved,
                        preferences = preferences,
                        onLoadTrack = viewModel::loadTrackForAircraft,
                        onBack = { navController.popBackStack() },
                        onToggleSave = viewModel::toggleSaveAircraft,
                        onShowOnLiveMap = { id ->
                            viewModel.focusOnAircraft(id)
                            navController.popBackStack(Routes.LIVE_MAP, inclusive = false)
                        }
                    )
                }
            }
        }

        if (activeTab != null && !isInPipMode) {
            SkyTraceBottomNavBar(
                currentTab = activeTab,
                onSelectTab = ::navigateToTab
            )
        }
    }
}
