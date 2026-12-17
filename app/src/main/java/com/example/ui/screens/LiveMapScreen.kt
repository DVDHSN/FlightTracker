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
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocalAirport
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PictureInPictureAlt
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
    isInPipMode: Boolean = false,
    onEnterPip: () -> Unit = {},
    onToggleFollowSelected: (AircraftState) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showLayersPopover by remember { mutableStateOf(false) }

    BackHandler(enabled = showLayersPopover || measureMode || selectedMapAirport != null || selectedAircraft != null) {
        when {
            showLayersPopover -> showLayersPopover = false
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
                color = SurfaceContainer.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, OutlineVariantBorder)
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
                            color = PrimaryWhite,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = "SKYTRACE RADAR · ${aircraftList.size} TRACKED",
                            style = SkyTraceMonoStyles.MonoSmall,
                            color = PrimaryWhite,
                            maxLines = 1
                        )
                    }
                }
            }
            return@Box
        }

        // TOP OVERLAY: Decluttered Frosted Search Bar + Filter Chips + Contextual Status Pills
        val showSecondaryStatusRow = feedStatus !is FeedStatus.Live ||
            (isFollowPausedByPan && selectedAircraft != null) ||
            airspaceAlerts.isNotEmpty()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SkyTraceSearchField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = "Search callsign, ICAO, or airport…",
                containerColor = SurfaceContainer.copy(alpha = 0.90f),
                onSubmit = onOpenSearchScreen,
                trailingContent = {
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
                                tint = OnSurfaceVariantZinc,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        CompactLiveBadge(
                            feedStatus = feedStatus,
                            isFollowing = isFollowingSelected,
                            onRefreshClick = onManualRefresh
                        )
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
                        compact = true,
                        containerColor = SurfaceContainer.copy(alpha = 0.88f),
                        onClick = { onTrafficFilterChange(filter) },
                        testTag = "traffic_filter_${filter.name}"
                    )
                }
            }

            // Contextual Status / Resume Follow / Overhead Alerts Row (hidden during clean live view)
            AnimatedVisibility(
                visible = showSecondaryStatusRow,
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                            color = SurfaceContainer.copy(alpha = 0.92f),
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

                    AnimatedVisibility(
                        visible = airspaceAlerts.isNotEmpty(),
                        enter = fadeIn(tween(180)) + expandHorizontally(),
                        exit = fadeOut(tween(150)) + shrinkHorizontally()
                    ) {
                        val topAlert = airspaceAlerts.firstOrNull()
                        if (topAlert != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SurfaceContainer.copy(alpha = 0.92f),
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

        // RIGHT-EDGE FLOATING MAP CAPSULES
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp, bottom = 52.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = showLayersPopover,
                enter = fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 0.85f),
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ),
                exit = fadeOut(tween(140)) + scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 0.85f)
                )
            ) {
                Surface(
                    modifier = Modifier.width(214.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceContainer.copy(alpha = 0.96f),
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Nav Capsule: Zoom +, Zoom -, Recenter
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SurfaceContainer.copy(alpha = 0.92f),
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
                                modifier = Modifier.size(20.dp)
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
                                modifier = Modifier.size(20.dp)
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
                                tint = PrimaryWhite,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Tools Capsule: Track-Up, Measure, Layers, PiP
                val trackUpTint by animateColorAsState(
                    targetValue = if (preferences.trackUpEnabled) SignalOrange else PrimaryWhite,
                    animationSpec = tween(160),
                    label = "track_up_tint"
                )
                val measureTint by animateColorAsState(
                    targetValue = if (measureMode) SignalOrange else PrimaryWhite,
                    animationSpec = tween(160),
                    label = "measure_tint"
                )
                val layersTint by animateColorAsState(
                    targetValue = if (showLayersPopover) SignalOrange else PrimaryWhite,
                    animationSpec = tween(160),
                    label = "layers_tint"
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SurfaceContainer.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.dp,
                        if (preferences.trackUpEnabled || measureMode || showLayersPopover) {
                            SignalOrange.copy(alpha = 0.55f)
                        } else OutlineVariantBorder
                    )
                ) {
                    Column(modifier = Modifier.animateContentSize()) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(onClick = onToggleTrackUp)
                                .testTag("track_up_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Explore,
                                contentDescription = "Toggle Track-Up mode",
                                tint = trackUpTint,
                                modifier = Modifier
                                    .size(19.dp)
                                    .graphicsLayer { rotationZ = -mapBearingDeg.toFloat() }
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
                                .clickable(onClick = onToggleMeasureMode)
                                .testTag("measure_tool_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Straighten,
                                contentDescription = "Measure distance and bearing",
                                tint = measureTint,
                                modifier = Modifier.size(19.dp)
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
                                .clickable { showLayersPopover = !showLayersPopover }
                                .testTag("layers_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Layers,
                                contentDescription = "Toggle map layers",
                                tint = layersTint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (selectedAircraft != null) {
                            HorizontalDivider(
                                modifier = Modifier.width(48.dp),
                                thickness = 1.dp,
                                color = OutlineVariantBorder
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
                                    tint = PrimaryWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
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
                val nearbyCount = remember(aircraftList, airport.iata) {
                    UnitFormatters.countWithinNm(airport.latitude, airport.longitude, aircraftList, 35.0)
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
                modifier = Modifier.size(48.dp)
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
                Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    IconButton(onClick = onToggleSave, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save airport",
                            tint = PrimaryWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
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
private fun CompactLiveBadge(
    feedStatus: FeedStatus,
    isFollowing: Boolean,
    onRefreshClick: () -> Unit
) {
    val label = when (feedStatus) {
        is FeedStatus.Live -> if (isFollowing) "FOLLOW" else "${feedStatus.aircraftCount} LIVE"
        is FeedStatus.Loading -> "SYNC"
        is FeedStatus.RateLimited -> "${feedStatus.retryAfterSec}s"
        is FeedStatus.OfflineCached -> "${feedStatus.cachedCount} CACHED"
        is FeedStatus.Error -> "RETRY"
    }
    val dotColor = when {
        isFollowing || feedStatus is FeedStatus.Live -> SignalOrange
        feedStatus is FeedStatus.Error -> SignalOrange
        else -> OutlineSilver
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SurfaceContainerHigh,
        border = BorderStroke(1.dp, OutlineVariantBorder),
        onClick = onRefreshClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = SkyTraceMonoStyles.MonoSmall,
                color = PrimaryWhite
            )
        }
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

    val animatedDotColor by animateColorAsState(
        targetValue = dotColor,
        animationSpec = tween(220),
        label = "feed_dot_color"
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SurfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, OutlineVariantBorder),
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
    isFollowing: Boolean,
    onToggleCollapsed: () -> Unit,
    onToggleFollow: () -> Unit,
    onDismiss: () -> Unit,
    onInspectClick: () -> Unit
) {
    val freshness = aircraft.freshness()
    val metaLine = listOfNotNull(
        metadata?.typeCode,
        metadata?.registration,
        aircraft.originCountry
    ).joinToString(" · ")
    val chevronRotation by animateFloatAsState(
        targetValue = if (isCollapsed) 180f else 0f,
        animationSpec = tween(220),
        label = "summary_chevron"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            aircraft.isEmergencySquawk -> SignalOrange
            isFollowing -> SignalOrange.copy(alpha = 0.6f)
            else -> OutlineVariantBorder
        },
        animationSpec = tween(200),
        label = "summary_border"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
            .testTag("selected_aircraft_panel"),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceContainer.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onToggleCollapsed)
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(SurfaceContainerHighest)
                        )
                        Icon(
                            imageVector = Icons.Outlined.ExpandLess,
                            contentDescription = if (isCollapsed) "Expand telemetry" else "Collapse telemetry",
                            tint = OutlineSilver,
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer { rotationZ = chevronRotation }
                        )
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
                            tint = if (isFollowing) SignalOrange else OnSurfaceVariantZinc,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dismiss_selected_aircraft_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close aircraft card",
                            tint = OnSurfaceVariantZinc,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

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
                    Column {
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
                }

                Spacer(modifier = Modifier.width(8.dp))

                PrimaryActionButton(
                    text = "Inspect",
                    onClick = onInspectClick,
                    trailingIcon = Icons.Outlined.ExpandLess,
                    minHeightDp = 42,
                    testTag = "inspect_aircraft_button"
                )
            }

            AnimatedVisibility(
                visible = !isCollapsed,
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
