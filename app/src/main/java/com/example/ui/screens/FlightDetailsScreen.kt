package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AircraftMetadata
import com.example.domain.model.AircraftState
import com.example.domain.model.AirportFlight
import com.example.domain.model.TrackPoint
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.PrimaryActionButton
import com.example.ui.map.MapLibreMiniMap
import com.example.ui.theme.BackgroundObsidian
import com.example.ui.theme.OnSurfaceVariantZinc
import com.example.ui.theme.OutlineSilver
import com.example.ui.theme.OutlineVariantBorder
import com.example.ui.theme.PrimaryWhite
import com.example.ui.theme.SignalOrange
import com.example.ui.theme.SkyTraceMonoStyles
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceContainerHighest
import com.example.ui.theme.SurfaceContainerLow
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FlightDetailsScreen(
    icao24: String,
    aircraft: AircraftState?,
    savedCallsign: String? = null,
    metadata: AircraftMetadata?,
    isLoadingMetadata: Boolean = false,
    recentRoute: AirportFlight?,
    trackPoints: List<TrackPoint>,
    isSaved: Boolean,
    preferences: UserPreferences,
    onLoadTrack: (String) -> Unit,
    onBack: () -> Unit,
    onToggleSave: (AircraftState) -> Unit,
    onShowOnLiveMap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(icao24) {
        if (icao24.isNotBlank()) {
            onLoadTrack(icao24)
        }
    }

    var playbackIndex by remember(trackPoints.size) {
        mutableIntStateOf((trackPoints.size - 1).coerceAtLeast(0))
    }
    var isPlaying by remember { mutableStateOf(false) }

    LaunchedEffect(isPlaying, trackPoints.size) {
        if (isPlaying && trackPoints.size >= 2) {
            if (playbackIndex >= trackPoints.lastIndex) {
                playbackIndex = 0
            }
            while (isPlaying && playbackIndex < trackPoints.lastIndex) {
                delay(450L)
                playbackIndex++
            }
            isPlaying = false
        }
    }

    val playbackPoint = trackPoints.getOrNull(playbackIndex)
    val playbackAircraft = remember(aircraft, playbackPoint, trackPoints.size) {
        if (aircraft != null && playbackPoint != null && trackPoints.size >= 2) {
            aircraft.copy(
                latitude = playbackPoint.latitude,
                longitude = playbackPoint.longitude,
                baroAltitudeMeters = playbackPoint.baroAltitudeMeters ?: aircraft.baroAltitudeMeters,
                trueTrackDeg = playbackPoint.trueTrackDeg ?: aircraft.trueTrackDeg
            )
        } else aircraft
    }

    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    val displayTitle = aircraft?.displayCallsign
        ?: savedCallsign?.takeIf { it.isNotBlank() }
        ?: icao24.uppercase()

    val playButtonBorder by animateColorAsState(
        targetValue = if (isPlaying) SignalOrange else OutlineVariantBorder,
        animationSpec = tween(180),
        label = "replay_border"
    )
    val playButtonTint by animateColorAsState(
        targetValue = if (isPlaying) SignalOrange else PrimaryWhite,
        animationSpec = tween(180),
        label = "replay_tint"
    )
    val bookmarkBorder by animateColorAsState(
        targetValue = if (isSaved) PrimaryWhite else OutlineVariantBorder,
        animationSpec = tween(180),
        label = "flight_bookmark_border"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundObsidian)
    ) {
        // CONTEXTUAL TOP BAR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceContainerLow)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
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
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("flight_details_back_button"),
                        shape = CircleShape,
                        color = SurfaceContainer,
                        border = BorderStroke(1.dp, OutlineVariantBorder),
                        onClick = onBack
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = PrimaryWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = metadata?.modelName
                                ?: aircraft?.originCountry
                                ?: "ADS-B Aircraft Telemetry",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariantZinc,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (aircraft != null) {
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("flight_details_bookmark_button"),
                        shape = CircleShape,
                        color = SurfaceContainer,
                        border = BorderStroke(1.dp, bookmarkBorder),
                        onClick = { onToggleSave(aircraft) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Save aircraft",
                                tint = PrimaryWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)

        AnimatedVisibility(
            visible = isLoadingMetadata,
            enter = fadeIn(tween(150)) + expandVertically(tween(180)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
        ) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = SignalOrange,
                trackColor = SurfaceContainerHigh
            )
        }

        // MAIN CONTENT
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // OPENFREEMAP FLIGHT TRAIL & PLAYBACK REPLAY CARD
            item(key = "trail_playback_map_card") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, OutlineVariantBorder),
                    modifier = Modifier.animateContentSize(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    )
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .background(BackgroundObsidian)
                        ) {
                            val centerLat = playbackPoint?.latitude ?: aircraft?.latitude ?: 51.4700
                            val centerLon = playbackPoint?.longitude ?: aircraft?.longitude ?: -0.4543
                            val slicedTrack = if (trackPoints.size >= 2) {
                                trackPoints.take((playbackIndex + 1).coerceIn(1, trackPoints.size))
                            } else trackPoints

                            MapLibreMiniMap(
                                centerLat = centerLat,
                                centerLon = centerLon,
                                zoom = if (playbackPoint != null || aircraft != null) 6.6f else 4.0f,
                                focusAircraft = playbackAircraft,
                                trailPoints = slicedTrack,
                                showRings = false,
                                showTrail = true,
                                showLabel = true,
                                radarSpectrumEnabled = preferences.radarSpectrumEnabled,
                                terrain3dEnabled = preferences.terrain3dEnabled,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (playbackPoint != null) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    color = SurfaceContainer.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, OutlineVariantBorder)
                                ) {
                                    Text(
                                        text = "${timeFormatter.format(Date(playbackPoint.timestampSec * 1000L))} · ${
                                            UnitFormatters.formatAltitude(playbackPoint.baroAltitudeMeters, preferences.altitudeUnit)
                                        }",
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = PrimaryWhite,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (trackPoints.size >= 2) {
                            HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("trail_replay_play_button"),
                                    shape = CircleShape,
                                    color = SurfaceContainerHigh,
                                    border = BorderStroke(1.dp, playButtonBorder),
                                    onClick = { isPlaying = !isPlaying }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause trail replay" else "Play trail replay",
                                            tint = playButtonTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Slider(
                                        value = playbackIndex.toFloat(),
                                        onValueChange = {
                                            isPlaying = false
                                            playbackIndex = it.toInt().coerceIn(0, trackPoints.lastIndex)
                                        },
                                        valueRange = 0f..trackPoints.lastIndex.toFloat(),
                                        colors = SliderDefaults.colors(
                                            thumbColor = SignalOrange,
                                            activeTrackColor = SignalOrange,
                                            inactiveTrackColor = SurfaceContainerHighest
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(28.dp)
                                            .testTag("trail_replay_slider")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "TRAIL REPLAY",
                                            style = SkyTraceMonoStyles.MonoSmall,
                                            color = OutlineSilver
                                        )
                                        Text(
                                            text = "${playbackIndex + 1} / ${trackPoints.size} pts",
                                            style = SkyTraceMonoStyles.MonoSmall,
                                            color = OnSurfaceVariantZinc
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // AIRCRAFT IDENTIFICATION CARD
            item(key = "aircraft_id_card") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, OutlineVariantBorder),
                    modifier = Modifier.animateContentSize(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "AIRCRAFT",
                            style = MaterialTheme.typography.labelMedium,
                            color = OutlineSilver
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ICAO24 Hex", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantZinc)
                                Text(
                                    text = (aircraft?.icao24 ?: icao24).uppercase(),
                                    style = SkyTraceMonoStyles.MonoMedium,
                                    color = PrimaryWhite
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Registration", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantZinc)
                                Text(
                                    text = metadata?.registration ?: "Unavailable",
                                    style = SkyTraceMonoStyles.MonoMedium,
                                    color = PrimaryWhite
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Model / Type", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantZinc)
                                Text(
                                    text = metadata?.modelName ?: metadata?.typeCode ?: aircraft?.originCountry ?: "Unknown",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PrimaryWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Operator", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantZinc)
                                Text(
                                    text = metadata?.operatorName ?: aircraft?.originCountry ?: "Unavailable",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PrimaryWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // ROUTE & SCHEDULE (Real OpenSky flight leg when available, honest fallback otherwise)
            item(key = "route_integrity_card") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (recentRoute != null) SurfaceContainer else SurfaceContainerLow,
                    border = BorderStroke(1.dp, OutlineVariantBorder),
                    modifier = Modifier.animateContentSize(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "ROUTE & SCHEDULE",
                            style = MaterialTheme.typography.labelMedium,
                            color = OutlineSilver
                        )
                        if (recentRoute != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = recentRoute.estDepartureAirport ?: "----",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PrimaryWhite
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    tint = SignalOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = recentRoute.estArrivalAirport ?: "----",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PrimaryWhite
                                )
                            }
                            Text(
                                text = "Latest logged OpenSky leg (${recentRoute.callsign}) · Live ADS-B coordinates update independently.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariantZinc
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = OnSurfaceVariantZinc,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(20.dp)
                                )
                                Text(
                                    text = "Origin, destination, and schedule are unavailable from live ADS-B telemetry for this flight. Live position and altitude continue updating when in range.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurfaceVariantZinc
                                )
                            }
                        }
                    }
                }
            }

            // CURRENT POSITION & TELEMETRY
            if (aircraft != null) {
                item(key = "current_position_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceContainer,
                        border = BorderStroke(1.dp, OutlineVariantBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CURRENT POSITION",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OutlineSilver
                                )
                                Text(
                                    text = UnitFormatters.formatCoordinates(aircraft.latitude, aircraft.longitude),
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = OnSurfaceVariantZinc
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ALTITUDE", style = MaterialTheme.typography.labelSmall, color = OutlineSilver)
                                    Text(
                                        text = UnitFormatters.formatAltitude(
                                            aircraft.effectiveAltitudeMeters,
                                            preferences.altitudeUnit,
                                            aircraft.onGround
                                        ),
                                        style = SkyTraceMonoStyles.MonoMedium,
                                        color = PrimaryWhite
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SPEED", style = MaterialTheme.typography.labelSmall, color = OutlineSilver)
                                    Text(
                                        text = UnitFormatters.formatSpeed(aircraft.velocityMps, preferences.speedUnit),
                                        style = SkyTraceMonoStyles.MonoMedium,
                                        color = PrimaryWhite
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("HEADING", style = MaterialTheme.typography.labelSmall, color = OutlineSilver)
                                    Text(
                                        text = UnitFormatters.formatHeading(aircraft.trueTrackDeg),
                                        style = SkyTraceMonoStyles.MonoMedium,
                                        color = PrimaryWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ALTITUDE PROFILE SPARKLINE (synchronized with Trail Replay cursor)
            item(key = "altitude_profile_card") {
                val validPoints = remember(trackPoints) {
                    trackPoints.filter { it.baroAltitudeMeters != null }
                }
                val activeValidIdx = remember(playbackPoint, validPoints) {
                    if (validPoints.isEmpty()) -1
                    else if (playbackPoint == null) validPoints.lastIndex
                    else {
                        val exact = validPoints.indexOfFirst { it.timestampSec >= playbackPoint.timestampSec }
                        if (exact >= 0) exact else validPoints.lastIndex
                    }
                }
                val trendLabel = when {
                    aircraft == null && validPoints.size >= 2 -> {
                        val delta = (validPoints.last().baroAltitudeMeters ?: 0.0) - (validPoints.first().baroAltitudeMeters ?: 0.0)
                        when {
                            delta > 150.0 -> "Climbing"
                            delta < -150.0 -> "Descending"
                            else -> "Level"
                        }
                    }
                    aircraft == null -> "Offline"
                    aircraft.onGround -> "On Ground"
                    (aircraft.verticalRateMps ?: 0.0) > 1.5 -> "Climbing"
                    (aircraft.verticalRateMps ?: 0.0) < -1.5 -> "Descending"
                    else -> "Cruising"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, OutlineVariantBorder),
                    modifier = Modifier.animateContentSize(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ALTITUDE PROFILE (${validPoints.size} SAMPLES)",
                                style = MaterialTheme.typography.labelMedium,
                                color = OutlineSilver
                            )
                            Text(
                                text = trendLabel,
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = PrimaryWhite
                            )
                        }

                        if (validPoints.size >= 2) {
                            val minAlt = validPoints.minOf { it.baroAltitudeMeters!! }
                            val maxAlt = validPoints.maxOf { it.baroAltitudeMeters!! }
                            val range = (maxAlt - minAlt).coerceAtLeast(100.0)

                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                            ) {
                                val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                                drawLine(
                                    color = SurfaceContainerHighest,
                                    start = Offset(0f, size.height * 0.25f),
                                    end = Offset(size.width, size.height * 0.25f),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = dash
                                )
                                drawLine(
                                    color = SurfaceContainerHighest,
                                    start = Offset(0f, size.height * 0.75f),
                                    end = Offset(size.width, size.height * 0.75f),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = dash
                                )

                                val path = Path()
                                var playheadOffset = Offset.Zero
                                validPoints.forEachIndexed { idx, pt ->
                                    val x = (idx.toFloat() / (validPoints.size - 1).toFloat()) * size.width
                                    val normY = ((pt.baroAltitudeMeters!! - minAlt) / range).toFloat()
                                    val y = size.height - (normY * (size.height - 18.dp.toPx()) + 9.dp.toPx())
                                    val off = Offset(x, y)
                                    if (idx == 0) path.moveTo(off.x, off.y) else path.lineTo(off.x, off.y)
                                    if (idx == activeValidIdx) {
                                        playheadOffset = off
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = SignalOrange,
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                )

                                if (activeValidIdx in validPoints.indices) {
                                    drawLine(
                                        color = PrimaryWhite.copy(alpha = 0.28f),
                                        start = Offset(playheadOffset.x, 4.dp.toPx()),
                                        end = Offset(playheadOffset.x, size.height - 4.dp.toPx()),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    drawCircle(
                                        color = SignalOrange.copy(alpha = 0.28f),
                                        radius = 7.dp.toPx(),
                                        center = playheadOffset
                                    )
                                    drawCircle(
                                        color = PrimaryWhite,
                                        radius = 3.5.dp.toPx(),
                                        center = playheadOffset
                                    )
                                }
                            }

                            val firstAlt = validPoints.first().baroAltitudeMeters
                            val activeAlt = validPoints.getOrNull(activeValidIdx)?.baroAltitudeMeters
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Start · ${UnitFormatters.formatAltitude(firstAlt, preferences.altitudeUnit)}",
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = OutlineSilver
                                )
                                Text(
                                    text = if (activeValidIdx == validPoints.lastIndex) {
                                        "Now · ${UnitFormatters.formatAltitude(activeAlt, preferences.altitudeUnit)}"
                                    } else {
                                        "Cursor · ${UnitFormatters.formatAltitude(activeAlt, preferences.altitudeUnit)}"
                                    },
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = PrimaryWhite
                                )
                            }
                        } else {
                            Text(
                                text = "Current recorded altitude: ${
                                    UnitFormatters.formatAltitude(
                                        aircraft?.effectiveAltitudeMeters,
                                        preferences.altitudeUnit,
                                        aircraft?.onGround == true
                                    )
                                }. Live samples will plot here as new track points arrive.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariantZinc
                            )
                        }
                    }
                }
            }
        }

        // BOTTOM ACTION BAR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceContainerLow)
        ) {
            HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                PrimaryActionButton(
                    text = "Show on Live Map",
                    leadingIcon = Icons.Outlined.Radar,
                    onClick = { onShowOnLiveMap(icao24) },
                    testTag = "show_on_live_map_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
