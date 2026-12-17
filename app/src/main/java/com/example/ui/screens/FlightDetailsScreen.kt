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
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.domain.model.FlightRoute
import com.example.domain.model.TrackPoint
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.PrimaryActionButton
import com.example.ui.map.MapLibreMiniMap
import com.example.ui.theme.SkyTraceMonoStyles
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
    route: FlightRoute?,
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
        targetValue = if (isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(180),
        label = "replay_border"
    )
    val playButtonTint by animateColorAsState(
        targetValue = if (isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        animationSpec = tween(180),
        label = "replay_tint"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // CONTEXTUAL TOP BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("flight_details_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val topSubtitle = metadata?.modelName ?: aircraft?.originCountry
                    if (!topSubtitle.isNullOrBlank()) {
                        Text(
                            text = topSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (aircraft != null) {
                IconButton(
                    onClick = { onToggleSave(aircraft) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("flight_details_bookmark_button")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save aircraft",
                        tint = if (isSaved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        AnimatedVisibility(
            visible = isLoadingMetadata,
            enter = fadeIn(tween(150)) + expandVertically(tween(180)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
        ) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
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
            // OPENFREEMAP FLIGHT TRAIL & PLAYBACK REPLAY
            item(key = "trail_playback_map_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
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
                            Text(
                                text = "${timeFormatter.format(Date(playbackPoint.timestampSec * 1000L))} · ${
                                    UnitFormatters.formatAltitude(playbackPoint.baroAltitudeMeters, preferences.altitudeUnit)
                                }",
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (trackPoints.size >= 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("trail_replay_play_button"),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(0.5.dp, playButtonBorder),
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
                                        thumbColor = MaterialTheme.colorScheme.secondary,
                                        activeTrackColor = MaterialTheme.colorScheme.secondary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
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
                                        text = "REPLAY",
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Text(
                                        text = "${playbackIndex + 1} / ${trackPoints.size}",
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // AIRCRAFT IDENTIFICATION (Clean borderless tabular block)
            item(key = "aircraft_id_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "AIRCRAFT",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ICAO24", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = (aircraft?.icao24 ?: icao24).uppercase(),
                                style = SkyTraceMonoStyles.MonoMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("REGISTRATION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = metadata?.registration ?: "—",
                                style = SkyTraceMonoStyles.MonoMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MODEL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = metadata?.modelName ?: metadata?.typeCode ?: aircraft?.originCountry ?: "Unknown",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OPERATOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = metadata?.operatorName ?: aircraft?.originCountry ?: "—",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // ROUTE & SCHEDULE (Concise hairline section)
            item(key = "route_integrity_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )
                        .testTag("route_integrity_card"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ROUTE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                    if (route != null && route.hasAnyEndpoint) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = route.origin?.primaryCode ?: "—",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                route.origin?.secondaryCode?.let { icao ->
                                    Text(
                                        text = icao,
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                val origDesc = listOfNotNull(
                                    route.origin?.city?.takeIf { it.isNotBlank() },
                                    route.origin?.name?.takeIf { it.isNotBlank() && it != route.origin?.city }
                                ).firstOrNull()
                                if (!origDesc.isNullOrBlank()) {
                                    Text(
                                        text = origDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "Route direction",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (route.hasCompleteCoordinates) {
                                    val orig = route.origin!!
                                    val dest = route.destination!!
                                    val distNm = UnitFormatters.distanceNauticalMiles(
                                        orig.latitude!!,
                                        orig.longitude!!,
                                        dest.latitude!!,
                                        dest.longitude!!
                                    )
                                    Text(
                                        text = UnitFormatters.formatDistance(distNm, preferences.distanceUnit),
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = route.destination?.primaryCode ?: "—",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                route.destination?.secondaryCode?.let { icao ->
                                    Text(
                                        text = icao,
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                val destDesc = listOfNotNull(
                                    route.destination?.city?.takeIf { it.isNotBlank() },
                                    route.destination?.name?.takeIf { it.isNotBlank() && it != route.destination?.city }
                                ).firstOrNull()
                                if (!destDesc.isNullOrBlank()) {
                                    Text(
                                        text = destDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        val metaSub = listOfNotNull(
                            route.flightNumberIata?.takeIf { it.isNotBlank() },
                            route.airlineName?.takeIf { it.isNotBlank() },
                            route.callsign?.takeIf { it.isNotBlank() },
                            if (route.isHistoricalFallback) "Latest archive leg" else null,
                            route.source.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        if (metaSub.isNotBlank()) {
                            Text(
                                text = metaSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "Route unavailable for this callsign",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // CURRENT POSITION & TELEMETRY
            if (aircraft != null) {
                item(key = "current_position_card") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TELEMETRY",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                text = UnitFormatters.formatCoordinates(aircraft.latitude, aircraft.longitude),
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ALTITUDE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    text = UnitFormatters.formatAltitude(
                                        aircraft.effectiveAltitudeMeters,
                                        preferences.altitudeUnit,
                                        aircraft.onGround
                                    ),
                                    style = SkyTraceMonoStyles.MonoMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SPEED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    text = UnitFormatters.formatSpeed(aircraft.velocityMps, preferences.speedUnit),
                                    style = SkyTraceMonoStyles.MonoMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("HEADING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    text = UnitFormatters.formatHeading(aircraft.trueTrackDeg),
                                    style = SkyTraceMonoStyles.MonoMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            // ALTITUDE PROFILE SPARKLINE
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

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ALTITUDE PROFILE (${validPoints.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = trendLabel,
                            style = SkyTraceMonoStyles.MonoSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (validPoints.size >= 2) {
                        val minAlt = validPoints.minOf { it.baroAltitudeMeters!! }
                        val maxAlt = validPoints.maxOf { it.baroAltitudeMeters!! }
                        val range = (maxAlt - minAlt).coerceAtLeast(100.0)
                        val gridLineColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        val accentColor = MaterialTheme.colorScheme.secondary
                        val headColor = MaterialTheme.colorScheme.primary

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                        ) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                            drawLine(
                                color = gridLineColor,
                                start = Offset(0f, size.height * 0.25f),
                                end = Offset(size.width, size.height * 0.25f),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dash
                            )
                            drawLine(
                                color = gridLineColor,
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
                                color = accentColor,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )

                            if (activeValidIdx in validPoints.indices) {
                                drawLine(
                                    color = headColor.copy(alpha = 0.28f),
                                    start = Offset(playheadOffset.x, 4.dp.toPx()),
                                    end = Offset(playheadOffset.x, size.height - 4.dp.toPx()),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawCircle(
                                    color = accentColor.copy(alpha = 0.28f),
                                    radius = 7.dp.toPx(),
                                    center = playheadOffset
                                )
                                drawCircle(
                                    color = headColor,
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
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                text = if (activeValidIdx == validPoints.lastIndex) {
                                    "Now · ${UnitFormatters.formatAltitude(activeAlt, preferences.altitudeUnit)}"
                                } else {
                                    "Cursor · ${UnitFormatters.formatAltitude(activeAlt, preferences.altitudeUnit)}"
                                },
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        Text(
                            text = "Altitude: ${
                                UnitFormatters.formatAltitude(
                                    aircraft?.effectiveAltitudeMeters,
                                    preferences.altitudeUnit,
                                    aircraft?.onGround == true
                                )
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // BOTTOM ACTION BAR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
        ) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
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
