package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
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
import com.example.domain.model.FlightRoute
import com.example.domain.model.MetarReport
import com.example.domain.model.TrackPoint
import com.example.domain.model.TrafficFilter
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.FilterChipPill
import com.example.ui.components.LiveSignalDot
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SkyTraceSearchField
import com.example.ui.map.CameraCommand
import com.example.ui.map.LatLon
import com.example.ui.map.MapCameraState
import com.example.ui.map.MapLibreRadarMap
import com.example.ui.theme.LocalSkyTraceRadarColors
import com.example.ui.theme.SkyTraceMonoStyles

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
    selectedRoute: FlightRoute? = null,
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
    onToggleClustering: (Boolean) -> Unit,
    onToggleRadarSpectrum: (Boolean) -> Unit,
    onToggleTerrain3d: (Boolean) -> Unit,
    onToggleOverheadWatch: (Boolean) -> Unit,
    onToggleMeasureMode: () -> Unit,
    onAddMeasurePoint: (LatLon) -> Unit,
    onClearMeasure: () -> Unit,
    onToggleSummaryCollapsed: () -> Unit,
    onInspectAircraft: (String) -> Unit,
    onManualRefresh: () -> Unit,
    isInPipMode: Boolean = false,
    onEnterPip: () -> Unit = {},
    onToggleFollowSelected: (AircraftState) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showLayersPopover by remember { mutableStateOf(false) }
    var showFilterStrip by remember { mutableStateOf(false) }

    BackHandler(enabled = showLayersPopover || showFilterStrip || measureMode || selectedMapAirport != null || selectedAircraft != null) {
        when {
            showLayersPopover -> showLayersPopover = false
            showFilterStrip -> showFilterStrip = false
            measureMode -> onClearMeasure()
            selectedMapAirport != null -> onDismissAirportSheet()
            selectedAircraft != null -> onSelectAircraftIcao(null)
        }
    }

    val resolveUserLocation: () -> Unit = {
        val last = getBestLastKnownLocation(context)
        if (last != null) {
            onLocationObtained(last.first, last.second)
        } else {
            onRecenter()
            requestFreshLocation(context) { lat, lon ->
                onLocationObtained(lat, lon)
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            resolveUserLocation()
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
            selectedRoute = selectedRoute,
            showFlightTrails = preferences.showFlightTrails,
            showDistanceRings = preferences.showDistanceRings,
            showFlightLabels = preferences.showFlightLabels,
            aircraftClusteringEnabled = preferences.aircraftClusteringEnabled,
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
            isInPipMode = isInPipMode,
            modifier = Modifier.fillMaxSize()
        )

        if (isInPipMode) {
            // Ultra-compact PiP telemetry badge
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveSignalDot(isLive = feedStatus is FeedStatus.Live)
                    val tracked = selectedAircraft
                    if (tracked != null) {
                        Text(
                            text = "${tracked.displayCallsign} · ${
                                UnitFormatters.formatAltitude(
                                    tracked.effectiveAltitudeMeters,
                                    preferences.altitudeUnit,
                                    tracked.onGround
                                )
                            } · ${UnitFormatters.formatSpeed(tracked.velocityMps, preferences.speedUnit)}",
                            style = SkyTraceMonoStyles.MonoSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = "FLIGHTTRACKER RADAR · ${aircraftList.size} TRACKED",
                            style = SkyTraceMonoStyles.MonoSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
            return@Box
        }

        // TOP OVERLAY: Single Minimal Search Bar + On-Demand Filter Strip + Contextual Alerts
        val showSecondaryStatusRow = feedStatus !is FeedStatus.Live ||
            (isFollowPausedByPan && selectedAircraft != null) ||
            airspaceAlerts.isNotEmpty() ||
            (!showFilterStrip && trafficFilter != TrafficFilter.ALL)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SkyTraceSearchField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = "Search callsign or airport",
                containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                onSubmit = onOpenSearchScreen,
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("map_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { showFilterStrip = !showFilterStrip },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("map_filter_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Toggle traffic filters",
                                tint = if (showFilterStrip || trafficFilter != TrafficFilter.ALL) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("map_search_bar")
            )

            // Expandable Traffic Filter Strip (hidden by default for clean radar view)
            AnimatedVisibility(
                visible = showFilterStrip,
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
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
                            compact = true,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                            onClick = { onTrafficFilterChange(filter) },
                            testTag = "traffic_filter_${filter.name}"
                        )
                    }
                }
            }

            // Contextual Status / Active Filter / Resume Follow / Alerts Row (hidden during clean live view)
            AnimatedVisibility(
                visible = showSecondaryStatusRow,
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!showFilterStrip && trafficFilter != TrafficFilter.ALL) {
                        Surface(
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                            onClick = { onTrafficFilterChange(TrafficFilter.ALL) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = trafficFilter.label,
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear traffic filter",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    if (feedStatus !is FeedStatus.Live) {
                        FeedStatusChip(
                            feedStatus = feedStatus,
                            isFollowing = isFollowingSelected,
                            onRefreshClick = onManualRefresh
                        )
                    }

                    AnimatedVisibility(
                        visible = isFollowPausedByPan && selectedAircraft != null,
                        enter = fadeIn(tween(180)) + expandHorizontally(),
                        exit = fadeOut(tween(150)) + shrinkHorizontally()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                            onClick = onResumeFollow,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("resume_follow_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CenterFocusStrong,
                                    contentDescription = "Resume follow",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "RESUME",
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = airspaceAlerts.isNotEmpty(),
                        enter = fadeIn(tween(180)) + expandHorizontally(),
                        exit = fadeOut(tween(150)) + shrinkHorizontally()
                    ) {
                        val topAlert = airspaceAlerts.firstOrNull()
                        if (topAlert != null) {
                            Surface(
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
                                onClick = { onSelectAircraftIcao(topAlert.icao24) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = "Airspace alert",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${airspaceAlerts.size} ALERT${if (airspaceAlerts.size > 1) "S" else ""}",
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Great-Circle Measure Telemetry Pill
            AnimatedVisibility(
                visible = measureMode || measurePoints.isNotEmpty(),
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                MeasureTelemetryCard(
                    points = measurePoints,
                    selectedAircraft = selectedAircraft,
                    preferences = preferences,
                    onClear = onClearMeasure
                )
            }
        }

        if (showLayersPopover) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showLayersPopover = false }
            )
        }

        // MINIMAL RIGHT-EDGE CAPSULE (Recenter + Layers/Tools, plus PiP when flight selected)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 14.dp,
                    bottom = if (selectedAircraft != null || selectedMapAirport != null) 144.dp else 18.dp
                ),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = showLayersPopover,
                enter = fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 0.9f),
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ),
                exit = fadeOut(tween(140)) + scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 0.9f)
                )
            ) {
                Surface(
                    modifier = Modifier.width(196.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LAYERS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onZoomOut)
                                        .testTag("zoom_out_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Remove,
                                        contentDescription = "Zoom out",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onZoomIn)
                                        .testTag("zoom_in_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Zoom in",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        LayerCheckboxRow(
                            label = "Trails",
                            checked = preferences.showFlightTrails,
                            onCheckedChange = onToggleFlightTrails,
                            testTag = "layer_trails_checkbox"
                        )
                        LayerCheckboxRow(
                            label = "Rings",
                            checked = preferences.showDistanceRings,
                            onCheckedChange = onToggleDistanceRings,
                            testTag = "layer_rings_checkbox"
                        )
                        LayerCheckboxRow(
                            label = "Labels",
                            checked = preferences.showFlightLabels,
                            onCheckedChange = onToggleFlightLabels,
                            testTag = "layer_labels_checkbox"
                        )
                        LayerCheckboxRow(
                            label = "Clustering",
                            checked = preferences.aircraftClusteringEnabled,
                            onCheckedChange = onToggleClustering,
                            testTag = "layer_clustering_checkbox"
                        )
                        LayerCheckboxRow(
                            label = "Spectrum",
                            checked = preferences.radarSpectrumEnabled,
                            onCheckedChange = onToggleRadarSpectrum,
                            testTag = "layer_spectrum_checkbox"
                        )
                        LayerCheckboxRow(
                            label = "3D",
                            checked = preferences.terrain3dEnabled,
                            onCheckedChange = onToggleTerrain3d,
                            testTag = "layer_3d_checkbox"
                        )
                        LayerCheckboxRow(
                            label = "Watch",
                            checked = preferences.overheadWatchEnabled,
                            onCheckedChange = onToggleOverheadWatch,
                            testTag = "layer_watch_checkbox"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val accent = MaterialTheme.colorScheme.secondary
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(38.dp)
                                    .testTag("track_up_button"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (preferences.trackUpEnabled) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (preferences.trackUpEnabled) accent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                onClick = onToggleTrackUp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Explore,
                                        contentDescription = "Toggle Track-Up",
                                        tint = if (preferences.trackUpEnabled) accent else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .graphicsLayer { rotationZ = -mapBearingDeg.toFloat() }
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Track-Up",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (preferences.trackUpEnabled) accent else MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(38.dp)
                                    .testTag("measure_tool_button"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (measureMode) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (measureMode) accent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                onClick = {
                                    onToggleMeasureMode()
                                    showLayersPopover = false
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Straighten,
                                        contentDescription = "Measure distance",
                                        tint = if (measureMode) accent else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Measure",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (measureMode) accent else MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val accent = MaterialTheme.colorScheme.secondary
            val layersTint by animateColorAsState(
                targetValue = if (showLayersPopover || measureMode || preferences.trackUpEnabled) accent else MaterialTheme.colorScheme.primary,
                animationSpec = tween(160),
                label = "layers_tint"
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                border = BorderStroke(
                    0.8.dp,
                    if (showLayersPopover || measureMode || preferences.trackUpEnabled) {
                        accent.copy(alpha = 0.6f)
                    } else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.animateContentSize()) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable {
                                val hasFine = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                val hasCoarse = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasFine || hasCoarse) {
                                    resolveUserLocation()
                                } else {
                                    locationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            }
                            .testTag("recenter_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = "Center on my location",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.width(48.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { showLayersPopover = !showLayersPopover }
                            .testTag("layers_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = "Map layers and tools",
                            tint = layersTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (selectedAircraft != null) {
                        HorizontalDivider(
                            modifier = Modifier.width(48.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(onClick = onEnterPip)
                                .testTag("pip_mode_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureInPictureAlt,
                                contentDescription = "Picture in picture",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
                val nearbyCount = remember(aircraftList, airport.displayCode) {
                    UnitFormatters.countWithinNm(airport.latitude, airport.longitude, aircraftList, 35.0)
                }
                MapAirportQuickCard(
                    airport = airport,
                    metar = selectedAirportMetar,
                    nearbyFlights = nearbyCount,
                    isSaved = isSelectedAirportSaved,
                    onDismiss = onDismissAirportSheet,
                    onToggleSave = { onToggleSaveAirport(airport.displayCode) },
                    onZoomRunways = { onZoomIntoAirport(airport) },
                    onOpenBoard = onOpenAirportsScreen
                )
            }
        }

        AnimatedVisibility(
            visible = selectedAircraft != null && selectedMapAirport == null,
            enter = slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically { it } + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            selectedAircraft?.let { ac ->
                SelectedAircraftSummaryCard(
                    aircraft = ac,
                    metadata = selectedAircraftMetadata,
                    route = selectedRoute,
                    preferences = preferences,
                    isCollapsed = isSummaryCollapsed,
                    isFollowing = isFollowingSelected,
                    onToggleCollapsed = onToggleSummaryCollapsed,
                    onToggleFollow = { onToggleFollowSelected(ac) },
                    onDismiss = { onSelectAircraftIcao(null) },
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
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f))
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
                    color = MaterialTheme.colorScheme.primary,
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
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (selectedAircraft != null && ete != "—") {
                            "Great-circle leg at ${selectedAircraft.displayCallsign} groundspeed"
                        } else {
                            "Great-circle vector · Tap map to reset"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close measure tool",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_airport_quick_card")
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                        Text(
                            text = if (airport.iata.isNotBlank()) "${airport.iata} / ${airport.icao}" else airport.icao,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        metar?.flightCategory?.let { cat ->
                            Text(
                                text = cat.uppercase(),
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Text(
                        text = "${airport.city} · $nearbyFlights live",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row {
                    IconButton(onClick = onToggleSave, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save airport",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss airport card",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (metar != null) {
                val windText = if (metar.windSpeedKt != null) {
                    "${metar.windDirDeg?.let { "%03d°".format(it) } ?: "VRB"} ${metar.windSpeedKt}kt"
                } else null
                val visText = metar.visibilityStr?.let { "Vis $it" }
                val qnhText = metar.altimeterHpa?.let { "${it.toInt()} hPa" }
                val summary = listOfNotNull(windText, visText, qnhText).joinToString(" · ")
                if (summary.isNotBlank()) {
                    Text(
                        text = summary,
                        style = SkyTraceMonoStyles.MonoSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                    onClick = onZoomRunways
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Runways", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
                PrimaryActionButton(
                    text = "Board",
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
    val radarColors = LocalSkyTraceRadarColors.current
    val color = when (category.uppercase()) {
        "VFR" -> radarColors.vfrGreen
        "MVFR" -> radarColors.mvfrBlue
        "IFR" -> radarColors.signalAccent
        "LIFR" -> radarColors.lifrRed
        else -> MaterialTheme.colorScheme.outline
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
    val accent = MaterialTheme.colorScheme.secondary
    val (text, dotColor, showRefresh) = when (feedStatus) {
        is FeedStatus.Loading -> Triple("SYNCING OPENSKY…", MaterialTheme.colorScheme.outline, false)
        is FeedStatus.Live -> Triple(
            if (isFollowing) "FOLLOWING · ${feedStatus.aircraftCount} LIVE" else "${feedStatus.aircraftCount} LIVE",
            accent,
            false
        )
        is FeedStatus.RateLimited -> Triple(
            "RATE LIMITED · ${feedStatus.retryAfterSec}s",
            MaterialTheme.colorScheme.outline,
            false
        )
        is FeedStatus.OfflineCached -> Triple(
            "CACHED · ${feedStatus.cachedCount}",
            MaterialTheme.colorScheme.onSurfaceVariant,
            true
        )
        is FeedStatus.Error -> Triple("OFFLINE · TAP TO RETRY", accent, true)
    }

    val animatedDotColor by animateColorAsState(
        targetValue = dotColor,
        animationSpec = tween(220),
        label = "feed_dot_color"
    )

    Surface(
        modifier = Modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = { if (showRefresh) onRefreshClick() }
    ) {
        Row(
            modifier = Modifier
                .animateContentSize()
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(animatedDotColor)
            )
            Text(
                text = text,
                style = SkyTraceMonoStyles.MonoSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (showRefresh) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Refresh radar feed",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val dotColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(140),
        label = "layer_dot"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 6.dp, vertical = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

@Composable
private fun SelectedAircraftSummaryCard(
    aircraft: AircraftState,
    metadata: AircraftMetadata?,
    route: FlightRoute? = null,
    preferences: UserPreferences,
    isCollapsed: Boolean,
    isFollowing: Boolean,
    onToggleCollapsed: () -> Unit,
    onToggleFollow: () -> Unit,
    onDismiss: () -> Unit,
    onInspectClick: () -> Unit
) {
    val freshness = aircraft.freshness()
    val metaLine = listOfNotNull(
        metadata?.typeCode ?: metadata?.registration,
        metadata?.operatorName ?: aircraft.originCountry
    ).joinToString(" · ")
    val routeLine = if (route != null && route.hasAnyEndpoint) {
        val orig = route.origin?.primaryCode ?: "—"
        val dest = route.destination?.primaryCode ?: "—"
        val flightTag = route.flightNumberIata?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
        "$orig → $dest$flightTag"
    } else null
    val accent = MaterialTheme.colorScheme.secondary
    val borderColor by animateColorAsState(
        targetValue = when {
            aircraft.isEmergencySquawk -> accent
            isFollowing -> accent.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(200),
        label = "summary_border"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
            .testTag("selected_aircraft_panel"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
        border = BorderStroke(0.6.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onToggleCollapsed)
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = aircraft.icao24,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                    label = "selected_aircraft_identity",
                    modifier = Modifier.weight(1f)
                ) { _ ->
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            LiveSignalDot(isLive = freshness == DataFreshness.LIVE)
                            Text(
                                text = aircraft.displayCallsign,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (aircraft.isEmergencySquawk) {
                                Text(
                                    text = "SQ ${aircraft.squawk}",
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = accent
                                )
                            }
                        }
                        if (routeLine != null) {
                            Text(
                                text = routeLine,
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (metaLine.isNotBlank()) {
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleFollow,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("summary_follow_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CenterFocusStrong,
                            contentDescription = if (isFollowing) "Stop following aircraft" else "Follow aircraft",
                            tint = if (isFollowing) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    PrimaryActionButton(
                        text = "Inspect",
                        onClick = onInspectClick,
                        minHeightDp = 36,
                        testTag = "inspect_aircraft_button"
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dismiss_selected_aircraft_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close aircraft card",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !isCollapsed,
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ALT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = UnitFormatters.formatAltitude(
                                    aircraft.effectiveAltitudeMeters,
                                    preferences.altitudeUnit,
                                    aircraft.onGround
                                ),
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SPD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = UnitFormatters.formatSpeed(aircraft.velocityMps, preferences.speedUnit),
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("HDG", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = UnitFormatters.formatHeadingShort(aircraft.trueTrackDeg),
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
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

@SuppressLint("MissingPermission")
private fun requestFreshLocation(context: Context, onResult: (Double, Double) -> Unit) {
    runCatching {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val provider = when {
            manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.getCurrentLocation(provider, null as CancellationSignal?, context.mainExecutor) { loc ->
                if (loc != null) {
                    onResult(loc.latitude, loc.longitude)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            manager.requestSingleUpdate(
                provider,
                object : LocationListener {
                    override fun onLocationChanged(location: android.location.Location) {
                        onResult(location.latitude, location.longitude)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(p: String?, status: Int, extras: Bundle?) {}
                },
                Looper.getMainLooper()
            )
        }
    }
}
