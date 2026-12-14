package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocalAirport
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.repository.BoundingBox
import com.example.data.repository.FeedStatus
import com.example.domain.model.AircraftMetadata
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.AirspaceAlert
import com.example.domain.model.DataFreshness
import com.example.domain.model.MetarReport
import com.example.domain.model.TrackPoint
import com.example.domain.model.TrafficFilter
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.FilterChipPill
import com.example.ui.components.FreshnessTag
import com.example.ui.components.LiveSignalDot
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SkyTraceSearchField
import com.example.ui.map.CameraCommand
import com.example.ui.map.LatLon
import com.example.ui.map.MapCameraState
import com.example.ui.map.MapLibreRadarMap
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.OnSurfaceVariantZinc
import com.example.ui.theme.OutlineSilver
import com.example.ui.theme.OutlineVariantBorder
import com.example.ui.theme.PrimaryWhite
import com.example.ui.theme.SignalOrange
import com.example.ui.theme.SkyTraceMonoStyles
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceContainerHighest

@Composable
fun LiveMapScreen(
    camera: MapCameraState,
    cameraCommand: CameraCommand?,
    mapBearingDeg: Double,
    aircraftList: List<AircraftState>,
    airports: List<Airport>,
    selectedAircraft: AircraftState?,
    selectedAircraftMetadata: AircraftMetadata?,
    selectedTrack: List<TrackPoint>,
    selectedMapAirport: Airport?,
    selectedAirportMetar: MetarReport?,
    isSelectedAirportSaved: Boolean,
    airspaceAlerts: List<AirspaceAlert>,
    preferences: UserPreferences,
    feedStatus: FeedStatus,
    searchQuery: String,
    trafficFilter: TrafficFilter,
    isSummaryCollapsed: Boolean,
    isFollowingSelected: Boolean,
    isFollowPausedByPan: Boolean,
    measureMode: Boolean,
    measurePoints: List<LatLon>,
    ringCenter: LatLon,
    onSearchQueryChange: (String) -> Unit,
    onOpenSearchScreen: () -> Unit,
    onTrafficFilterChange: (TrafficFilter) -> Unit,
    onCameraIdle: (Double, Double, Float, Double, BoundingBox) -> Unit,
    onUserPanGesture: () -> Unit,
    onResumeFollow: () -> Unit,
    onToggleTrackUp: () -> Unit,
    onSelectAircraftIcao: (String?) -> Unit,
    onSelectAirportIata: (String) -> Unit,
    onDismissAirportSheet: () -> Unit,
    onToggleSaveAirport: (String) -> Unit,
    onOpenAirportsScreen: () -> Unit,
    onZoomIntoAirport: (Airport) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIntoCluster: (Double, Double, Double) -> Unit,
    onRecenter: () -> Unit,
    onLocationObtained: (Double, Double) -> Unit,
    onToggleFlightTrails: (Boolean) -> Unit,
    onToggleDistanceRings: (Boolean) -> Unit,
    onToggleFlightLabels: (Boolean) -> Unit,
    onToggleRadarSpectrum: (Boolean) -> Unit,
    onToggleTerrain3d: (Boolean) -> Unit,
    onToggleOverheadWatch: (Boolean) -> Unit,
    onToggleMeasureMode: () -> Unit,
    onAddMeasurePoint: (LatLon) -> Unit,
    onClearMeasure: () -> Unit,
    onToggleSummaryCollapsed: () -> Unit,
    onInspectAircraft: (String) -> Unit,
    onManualRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showLayersPopover by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val loc = getBestLastKnownLocation(context)
            if (loc != null) {
                onLocationObtained(loc.first, loc.second)
            } else {
                onRecenter()
            }
        } else {
            onRecenter()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Full-Screen MapLibre + OpenFreeMap Dark Radar Map
        MapLibreRadarMap(
            initialCamera = camera,
            cameraCommand = cameraCommand,
            aircraftList = aircraftList,
            airports = airports,
            selectedAircraft = selectedAircraft,
            selectedTrack = selectedTrack,
            showFlightTrails = preferences.showFlightTrails,
            showDistanceRings = preferences.showDistanceRings,
            showFlightLabels = preferences.showFlightLabels,
            radarSpectrumEnabled = preferences.radarSpectrumEnabled,
            terrain3dEnabled = preferences.terrain3dEnabled,
            overheadWatchEnabled = preferences.overheadWatchEnabled,
            overheadWatchRadiusNm = preferences.overheadWatchRadiusNm,
            measureMode = measureMode,
            measurePoints = measurePoints,
            ringCenter = ringCenter,
            onCameraIdle = onCameraIdle,
            onUserPanGesture = onUserPanGesture,
            onSelectAircraftIcao = onSelectAircraftIcao,
            onSelectAirportIata = onSelectAirportIata,
            onZoomIntoCluster = onZoomIntoCluster,
            onAddMeasurePoint = onAddMeasurePoint,
            modifier = Modifier.fillMaxSize()
        )

        // TOP OVERLAY: Search Bar + Quick Filter Chips + Status & Measure Pills
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SkyTraceSearchField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = "Search flight, airline, or airport…",
                onSubmit = onOpenSearchScreen,
                trailingContent = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("map_search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                tint = OnSurfaceVariantZinc,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("map_search_bar")
            )

            // Quick Filter Chips Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TrafficFilter.entries.forEach { filter ->
                    FilterChipPill(
                        label = filter.label,
                        selected = filter == trafficFilter,
                        onClick = { onTrafficFilterChange(filter) },
                        testTag = "traffic_filter_${filter.name}"
                    )
                }
            }

            // Status / Resume Follow / Overhead Alerts Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeedStatusChip(
                    feedStatus = feedStatus,
                    isFollowing = isFollowingSelected,
                    onRefreshClick = onManualRefresh
                )

                if (isFollowPausedByPan && selectedAircraft != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SurfaceContainer.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, SignalOrange),
                        onClick = onResumeFollow,
                        modifier = Modifier.testTag("resume_follow_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CenterFocusStrong,
                                contentDescription = "Resume follow",
                                tint = SignalOrange,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "RESUME",
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = PrimaryWhite
                            )
                        }
                    }
                }

                if (airspaceAlerts.isNotEmpty()) {
                    val topAlert = airspaceAlerts.first()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SurfaceContainer.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, SignalOrange.copy(alpha = 0.7f)),
                        onClick = { onSelectAircraftIcao(topAlert.icao24) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = "Airspace alert",
                                tint = SignalOrange,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${airspaceAlerts.size} ALERT${if (airspaceAlerts.size > 1) "S" else ""}",
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = PrimaryWhite
                            )
                        }
                    }
                }
            }

            // Great-Circle Measure Telemetry Pill
            AnimatedVisibility(
                visible = measureMode || measurePoints.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                MeasureTelemetryCard(
                    points = measurePoints,
                    selectedAircraft = selectedAircraft,
                    preferences = preferences,
                    onClear = onClearMeasure
                )
            }
        }

        // RIGHT-EDGE FLOATING MAP CONTROLS
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(visible = showLayersPopover, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    modifier = Modifier.width(214.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, OutlineVariantBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "MAP LAYERS",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnSurfaceVariantZinc
                        )
                        LayerCheckboxRow(
                            label = "Flight trails",
                            checked = preferences.showFlightTrails,
                            onCheckedChange = onToggleFlightTrails,
                            testTag = "layer_trails_checkbox"
                        )
                        LayerCheckboxRow(
                            label = "Distance rings",
                            checked = preferences.showDistanceRings,
                            onCheckedChange = onToggleDistanceRings,
                            testTag = "layer_rings_checkbox"
                        )
                        LayerCheckboxRow(
                            label = "Flight labels",
                            checked = preferences.showFlightLabels,
                            onCheckedChange = onToggleFlightLabels,
                            testTag = "layer_labels_checkbox"
                        )
                        HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                        LayerCheckboxRow(
                            label = "Radar spectrum",
                            checked = preferences.radarSpectrumEnabled,
                            onCheckedChange = onToggleRadarSpectrum,
                            testTag = "layer_spectrum_checkbox"
                        )
                        LayerCheckboxRow(
                            label = "3D buildings",
                            checked = preferences.terrain3dEnabled,
                            onCheckedChange = onToggleTerrain3d,
                            testTag = "layer_3d_checkbox"
                        )
                        LayerCheckboxRow(
                            label = "Overhead watch",
                            checked = preferences.overheadWatchEnabled,
                            onCheckedChange = onToggleOverheadWatch,
                            testTag = "layer_watch_checkbox"
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Zoom +/- Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, OutlineVariantBorder)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(onClick = onZoomIn)
                                .testTag("zoom_in_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Zoom in",
                                tint = PrimaryWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.width(48.dp),
                            thickness = 1.dp,
                            color = OutlineVariantBorder
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(onClick = onZoomOut)
                                .testTag("zoom_out_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Remove,
                                contentDescription = "Zoom out",
                                tint = PrimaryWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Recenter on my location
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("recenter_button"),
                    shape = CircleShape,
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, OutlineVariantBorder),
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) {
                            val loc = getBestLastKnownLocation(context)
                            if (loc != null) {
                                onLocationObtained(loc.first, loc.second)
                            } else {
                                onRecenter()
                            }
                        } else {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = "Center on my location",
                            tint = PrimaryWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Track-Up / Compass toggle
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("track_up_button"),
                    shape = CircleShape,
                    color = if (preferences.trackUpEnabled) SurfaceContainerHigh else SurfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (preferences.trackUpEnabled) SignalOrange else OutlineVariantBorder
                    ),
                    onClick = onToggleTrackUp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = "Toggle Track-Up mode",
                            tint = if (preferences.trackUpEnabled) SignalOrange else PrimaryWhite,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = -mapBearingDeg.toFloat() }
                        )
                    }
                }

                // Great-Circle Measure Ruler Tool
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("measure_tool_button"),
                    shape = CircleShape,
                    color = if (measureMode) SurfaceContainerHigh else SurfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (measureMode) SignalOrange else OutlineVariantBorder
                    ),
                    onClick = onToggleMeasureMode
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Straighten,
                            contentDescription = "Measure distance and bearing",
                            tint = if (measureMode) SignalOrange else PrimaryWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Map Layers button
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("layers_button"),
                    shape = CircleShape,
                    color = if (showLayersPopover) SurfaceContainerHigh else SurfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (showLayersPopover) PrimaryWhite else OutlineVariantBorder
                    ),
                    onClick = { showLayersPopover = !showLayersPopover }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = "Toggle map layers",
                            tint = PrimaryWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // BOTTOM PANEL: Tapped Airport Quick Sheet OR Selected Aircraft Summary Card
        AnimatedVisibility(
            visible = selectedMapAirport != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            selectedMapAirport?.let { airport ->
                val nearbyCount = aircraftList.count {
                    UnitFormatters.distanceNauticalMiles(airport.latitude, airport.longitude, it.latitude, it.longitude) <= 35.0
                }
                MapAirportQuickCard(
                    airport = airport,
                    metar = selectedAirportMetar,
                    nearbyFlights = nearbyCount,
                    isSaved = isSelectedAirportSaved,
                    onDismiss = onDismissAirportSheet,
                    onToggleSave = { onToggleSaveAirport(airport.iata) },
                    onZoomRunways = { onZoomIntoAirport(airport) },
                    onOpenBoard = onOpenAirportsScreen
                )
            }
        }

        AnimatedVisibility(
            visible = selectedAircraft != null && selectedMapAirport == null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            selectedAircraft?.let { ac ->
                SelectedAircraftSummaryCard(
                    aircraft = ac,
                    metadata = selectedAircraftMetadata,
                    preferences = preferences,
                    isCollapsed = isSummaryCollapsed,
                    onToggleCollapsed = onToggleSummaryCollapsed,
                    onInspectClick = { onInspectAircraft(ac.icao24) }
                )
            }
        }
    }
}

@Composable
private fun MeasureTelemetryCard(
    points: List<LatLon>,
    selectedAircraft: AircraftState?,
    preferences: UserPreferences,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainer.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, SignalOrange.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (points.size < 2) {
                Text(
                    text = if (points.isEmpty()) {
                        "Tap map (or long-press) to place Point A"
                    } else {
                        "Point A set · Tap Point B for great-circle bearing"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = PrimaryWhite,
                    modifier = Modifier.weight(1f)
                )
            } else {
                val a = points[0]
                val b = points[1]
                val distNm = UnitFormatters.distanceNauticalMiles(a.lat, a.lon, b.lat, b.lon)
                val bearing = UnitFormatters.initialBearingDeg(a.lat, a.lon, b.lat, b.lon)
                val ete = UnitFormatters.formatEte(distNm, selectedAircraft?.velocityMps)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${UnitFormatters.formatDistance(distNm, preferences.distanceUnit)} · BRG ${UnitFormatters.formatHeading(bearing)}" +
                            if (ete != "—") " · ETE $ete" else "",
                        style = SkyTraceMonoStyles.MonoSmall,
                        color = PrimaryWhite
                    )
                    Text(
                        text = if (selectedAircraft != null && ete != "—") {
                            "Great-circle leg at ${selectedAircraft.displayCallsign} groundspeed"
                        } else {
                            "Great-circle vector · Tap map to reset"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariantZinc
                    )
                }
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close measure tool",
                    tint = OnSurfaceVariantZinc,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun MapAirportQuickCard(
    airport: Airport,
    metar: MetarReport?,
    nearbyFlights: Int,
    isSaved: Boolean,
    onDismiss: () -> Unit,
    onToggleSave: () -> Unit,
    onZoomRunways: () -> Unit,
    onOpenBoard: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariantBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_airport_quick_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(SurfaceContainerHigh, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalAirport,
                            contentDescription = null,
                            tint = SignalOrange,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${airport.iata} / ${airport.icao}",
                                style = MaterialTheme.typography.titleLarge,
                                color = PrimaryWhite
                            )
                            metar?.flightCategory?.let { cat ->
                                FlightCategoryPill(cat)
                            }
                        }
                        Text(
                            text = "${airport.name} · $nearbyFlights nearby",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariantZinc,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onToggleSave, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save airport",
                            tint = PrimaryWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss airport card",
                            tint = OnSurfaceVariantZinc,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (metar != null) {
                val windText = if (metar.windSpeedKt != null) {
                    "${metar.windDirDeg?.let { "%03d°".format(it) } ?: "VRB"} ${metar.windSpeedKt}kt"
                } else "Wind —"
                val visText = metar.visibilityStr?.let { "Vis $it" } ?: ""
                val qnhText = metar.altimeterHpa?.let { "${it.toInt()} hPa" } ?: ""
                Text(
                    text = listOfNotNull(windText, visText.ifBlank { null }, qnhText.ifBlank { null }).joinToString(" · "),
                    style = SkyTraceMonoStyles.MonoSmall,
                    color = OnSurfaceVariantZinc
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceContainerHigh,
                    border = BorderStroke(1.dp, OutlineVariantBorder),
                    onClick = onZoomRunways
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Zoom Runways", style = MaterialTheme.typography.labelLarge, color = PrimaryWhite)
                    }
                }
                PrimaryActionButton(
                    text = "Airport Board",
                    onClick = onOpenBoard,
                    minHeightDp = 42,
                    testTag = "map_open_airport_board",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun FlightCategoryPill(category: String) {
    val color = when (category.uppercase()) {
        "VFR" -> Color(0xFF22C55E)
        "MVFR" -> Color(0xFF38BDF8)
        "IFR" -> SignalOrange
        "LIFR" -> Color(0xFFF43F5E)
        else -> OutlineSilver
    }
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = category.uppercase(),
            style = SkyTraceMonoStyles.MonoSmall,
            color = color
        )
    }
}

@Composable
private fun FeedStatusChip(
    feedStatus: FeedStatus,
    isFollowing: Boolean,
    onRefreshClick: () -> Unit
) {
    val (text, dotColor, showRefresh) = when (feedStatus) {
        is FeedStatus.Loading -> Triple("SYNCING OPENSKY…", OutlineSilver, false)
        is FeedStatus.Live -> Triple(
            if (isFollowing) "FOLLOWING · ${feedStatus.aircraftCount} LIVE" else "${feedStatus.aircraftCount} LIVE",
            SignalOrange,
            false
        )
        is FeedStatus.RateLimited -> Triple(
            "RATE LIMITED · ${feedStatus.retryAfterSec}s",
            OutlineSilver,
            false
        )
        is FeedStatus.OfflineCached -> Triple(
            "CACHED · ${feedStatus.cachedCount}",
            OnSurfaceVariantZinc,
            true
        )
        is FeedStatus.Error -> Triple("OFFLINE · TAP TO RETRY", SignalOrange, true)
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SurfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, OutlineVariantBorder),
        onClick = { if (showRefresh) onRefreshClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = text,
                style = SkyTraceMonoStyles.MonoSmall,
                color = PrimaryWhite
            )
            if (showRefresh) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Refresh radar feed",
                    tint = OnSurfaceVariantZinc,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun LayerCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = PrimaryWhite
        )
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = PrimaryWhite,
                checkmarkColor = OnPrimaryObsidian,
                uncheckedColor = OutlineVariantBorder
            ),
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun SelectedAircraftSummaryCard(
    aircraft: AircraftState,
    metadata: AircraftMetadata?,
    preferences: UserPreferences,
    isCollapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onInspectClick: () -> Unit
) {
    val freshness = aircraft.freshness()
    val metaLine = listOfNotNull(
        metadata?.typeCode,
        metadata?.registration,
        aircraft.originCountry
    ).joinToString(" · ")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_aircraft_panel"),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, if (aircraft.isEmergencySquawk) SignalOrange else OutlineVariantBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleCollapsed),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(SurfaceContainerHighest)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiveSignalDot(isLive = freshness == DataFreshness.LIVE)
                        Text(
                            text = aircraft.displayCallsign,
                            style = MaterialTheme.typography.titleLarge,
                            color = PrimaryWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (aircraft.isEmergencySquawk) {
                            Box(
                                modifier = Modifier
                                    .background(SignalOrange.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text("SQ ${aircraft.squawk}", style = SkyTraceMonoStyles.MonoSmall, color = SignalOrange)
                            }
                        } else if (freshness != DataFreshness.LIVE) {
                            FreshnessTag(freshness = freshness)
                        }
                    }
                    Text(
                        text = "$metaLine · ICAO ${aircraft.icao24.uppercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariantZinc,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                PrimaryActionButton(
                    text = "Inspect",
                    onClick = onInspectClick,
                    trailingIcon = Icons.Outlined.ExpandLess,
                    minHeightDp = 40,
                    testTag = "inspect_aircraft_button"
                )
            }

            if (!isCollapsed) {
                HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMiniStat(
                        label = "ALTITUDE",
                        value = UnitFormatters.formatAltitude(
                            aircraft.effectiveAltitudeMeters,
                            preferences.altitudeUnit,
                            aircraft.onGround
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMiniStat(
                        label = "SPEED",
                        value = UnitFormatters.formatSpeed(aircraft.velocityMps, preferences.speedUnit),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMiniStat(
                        label = "HEADING",
                        value = UnitFormatters.formatHeadingShort(aircraft.trueTrackDeg),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = OutlineSilver
        )
        Text(
            text = value,
            style = SkyTraceMonoStyles.MonoMedium,
            color = PrimaryWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@SuppressLint("MissingPermission")
private fun getBestLastKnownLocation(context: Context): Pair<Double, Double>? {
    return try {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = manager.getProviders(true)
        var best: android.location.Location? = null
        for (provider in providers) {
            val loc = manager.getLastKnownLocation(provider) ?: continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }
        best?.let { it.latitude to it.longitude }
    } catch (_: Exception) {
        null
    }
}
