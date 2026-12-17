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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.SignalWifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.AircraftMetadata
import com.example.domain.model.AircraftState
import com.example.domain.model.DataFreshness
import com.example.domain.model.FlightRoute
import com.example.domain.model.RecentlyViewedItem
import com.example.domain.model.SavedAircraftItem
import com.example.domain.model.TrackPoint
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.LiveSignalDot
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
import com.example.ui.map.MapLibreMiniMap
import com.example.ui.theme.SkyTraceMonoStyles

@Composable
fun AircraftDetailsScreen(
    icao24: String,
    aircraft: AircraftState?,
    savedItem: SavedAircraftItem?,
    recentItem: RecentlyViewedItem?,
    metadata: AircraftMetadata?,
    isLoadingMetadata: Boolean,
    flightRoute: FlightRoute? = null,
    trackPoints: List<TrackPoint>,
    isSaved: Boolean,
    isFollowing: Boolean,
    preferences: UserPreferences,
    onLoadMetadata: (String) -> Unit,
    onCollapse: () -> Unit,
    onToggleSave: (AircraftState) -> Unit,
    onRemoveSaved: (String) -> Unit,
    onFollowOnMap: (AircraftState) -> Unit,
    onOpenFlightDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(icao24) {
        if (icao24.isNotBlank()) {
            onLoadMetadata(icao24)
        }
    }

    val displayCallsign = aircraft?.displayCallsign
        ?: savedItem?.callsign?.takeIf { it.isNotBlank() }
        ?: recentItem?.callsign?.takeIf { it.isNotBlank() }
        ?: icao24.uppercase()

    val lastTrackPoint = trackPoints.lastOrNull()
    val mapCenterLat = aircraft?.latitude ?: lastTrackPoint?.latitude ?: 51.4700
    val mapCenterLon = aircraft?.longitude ?: lastTrackPoint?.longitude ?: -0.4543

    val bookmarkBorderColor by animateColorAsState(
        targetValue = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(180),
        label = "bookmark_border"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // LIVE OPENFREEMAP SNAPSHOT HEADER
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .background(MaterialTheme.colorScheme.background)
        ) {
            MapLibreMiniMap(
                centerLat = mapCenterLat,
                centerLon = mapCenterLon,
                zoom = if (aircraft != null || lastTrackPoint != null) 7.8f else 4.2f,
                focusAircraft = aircraft,
                trailPoints = trackPoints,
                showRings = preferences.showDistanceRings && (aircraft != null || lastTrackPoint != null),
                ringRadiusNm = 35.0,
                showTrail = preferences.showFlightTrails,
                showLabel = true,
                radarSpectrumEnabled = preferences.radarSpectrumEnabled,
                terrain3dEnabled = preferences.terrain3dEnabled,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("aircraft_details_collapse_button"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    onClick = onCollapse
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Collapse aircraft sheet",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // EXPANDED AIRCRAFT DETAILS BOTTOM SHEET
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .animateContentSize(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Sheet handle
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        )
                    }

                    // Primary Identity Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val freshness = aircraft?.freshness()
                                LiveSignalDot(isLive = freshness == DataFreshness.LIVE)
                                Text(
                                    text = displayCallsign,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (freshness) {
                                        DataFreshness.LIVE -> "LIVE"
                                        DataFreshness.DELAYED -> "DELAYED"
                                        DataFreshness.STALE -> "STALE"
                                        DataFreshness.CACHED -> "CACHED"
                                        null -> "OFFLINE"
                                    },
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = if (freshness == DataFreshness.LIVE) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }

                            val subtitleParts = listOfNotNull(
                                metadata?.typeCode ?: metadata?.modelName,
                                metadata?.registration,
                                metadata?.operatorName
                                    ?: aircraft?.originCountry
                                    ?: savedItem?.originCountry
                            )
                            if (subtitleParts.isNotEmpty()) {
                                Text(
                                    text = subtitleParts.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (aircraft?.squawk != null) {
                                Text(
                                    text = "SQ ${aircraft.squawk}",
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = if (aircraft.isEmergencySquawk) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                )
                            }
                        }

                        if (aircraft != null || isSaved) {
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("aircraft_details_bookmark_button"),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.5.dp, bookmarkBorderColor),
                                onClick = {
                                    if (aircraft != null) {
                                        onToggleSave(aircraft)
                                    } else {
                                        onRemoveSaved(icao24)
                                    }
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = if (isSaved) "Remove saved aircraft" else "Save aircraft",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Enrichment Loading Bar
                    AnimatedVisibility(
                        visible = isLoadingMetadata,
                        enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                        exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    }

                    // Real Planespotters Aircraft Photo (when available)
                    AnimatedVisibility(
                        visible = !metadata?.photoUrl.isNullOrBlank(),
                        enter = fadeIn(tween(240)) + expandVertically(tween(240)),
                        exit = fadeOut(tween(160)) + shrinkVertically(tween(160))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                            AsyncImage(
                                model = metadata?.photoUrl,
                                contentDescription = "$displayCallsign aircraft photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            metadata?.photoCredit?.let { credit ->
                                Text(
                                    text = "© $credit",
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.84f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (flightRoute != null && flightRoute.hasAnyEndpoint) {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("aircraft_details_route_card"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ROUTE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                val headerTag = listOfNotNull(
                                    flightRoute.flightNumberIata?.takeIf { it.isNotBlank() },
                                    flightRoute.airlineName?.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (headerTag.isNotBlank()) {
                                    Text(
                                        text = headerTag,
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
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
                                        text = flightRoute.origin?.primaryCode ?: "—",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    flightRoute.origin?.secondaryCode?.let { icao ->
                                        Text(
                                            text = icao,
                                            style = SkyTraceMonoStyles.MonoSmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                    val origLabel = flightRoute.origin?.city?.takeIf { it.isNotBlank() }
                                        ?: flightRoute.origin?.name
                                    if (!origLabel.isNullOrBlank()) {
                                        Text(
                                            text = origLabel,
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
                                    if (flightRoute.hasCompleteCoordinates) {
                                        val orig = flightRoute.origin!!
                                        val dest = flightRoute.destination!!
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
                                        text = flightRoute.destination?.primaryCode ?: "—",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    flightRoute.destination?.secondaryCode?.let { icao ->
                                        Text(
                                            text = icao,
                                            style = SkyTraceMonoStyles.MonoSmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                    val destLabel = flightRoute.destination?.city?.takeIf { it.isNotBlank() }
                                        ?: flightRoute.destination?.name
                                    if (!destLabel.isNullOrBlank()) {
                                        Text(
                                            text = destLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (flightRoute.isHistoricalFallback) {
                                Text(
                                    text = "Latest archive leg · ${flightRoute.callsign ?: displayCallsign}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (aircraft == null) {
                        // Offline notice (clean, compact)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SignalWifiOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (trackPoints.isNotEmpty()) {
                                    "Signal paused · ${trackPoints.size} cached track points"
                                } else {
                                    "Outside live ADS-B coverage"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DetailMetricCell(
                                label = "REGISTRATION",
                                value = metadata?.registration ?: "—",
                                large = false,
                                modifier = Modifier.weight(1f)
                            )
                            DetailMetricCell(
                                label = "TYPE",
                                value = metadata?.typeCode ?: metadata?.modelName ?: "—",
                                large = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DetailMetricCell(
                                label = "OPERATOR",
                                value = metadata?.operatorName ?: savedItem?.originCountry ?: "—",
                                large = false,
                                modifier = Modifier.weight(1f)
                            )
                            DetailMetricCell(
                                label = "TRAIL",
                                value = if (trackPoints.isEmpty()) "None" else "${trackPoints.size} pts",
                                large = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        // Coordinates hairline row
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = UnitFormatters.formatCoordinates(aircraft.latitude, aircraft.longitude),
                                style = SkyTraceMonoStyles.MonoMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (aircraft.onGround) "GROUND" else "EN ROUTE",
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = if (aircraft.onGround) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                }
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        // Borderless Tabular 2-Col Telemetry Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DetailMetricCell(
                                label = "ALTITUDE",
                                value = UnitFormatters.formatAltitude(
                                    aircraft.effectiveAltitudeMeters,
                                    preferences.altitudeUnit,
                                    aircraft.onGround
                                ),
                                large = true,
                                modifier = Modifier.weight(1f)
                            )
                            DetailMetricCell(
                                label = "SPEED",
                                value = UnitFormatters.formatSpeed(aircraft.velocityMps, preferences.speedUnit),
                                large = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DetailMetricCell(
                                label = "HEADING",
                                value = UnitFormatters.formatHeading(aircraft.trueTrackDeg),
                                large = false,
                                modifier = Modifier.weight(1f)
                            )
                            DetailMetricCell(
                                label = "V/S",
                                value = UnitFormatters.formatVerticalRate(aircraft.verticalRateMps, preferences.altitudeUnit),
                                large = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DetailMetricCell(
                                label = "REG / SQ",
                                value = metadata?.registration ?: (aircraft.squawk ?: "—"),
                                large = false,
                                modifier = Modifier.weight(1f)
                            )
                            DetailMetricCell(
                                label = "UPDATED",
                                value = if (aircraft.isFromCache) "Cached" else UnitFormatters.formatRelativeTime(aircraft.ageSeconds()),
                                large = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (aircraft != null) {
                        SecondaryActionButton(
                            text = if (isFollowing) "Following" else "Follow",
                            leadingIcon = Icons.Outlined.CenterFocusStrong,
                            isActive = isFollowing,
                            onClick = { onFollowOnMap(aircraft) },
                            testTag = "aircraft_follow_button",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SecondaryActionButton(
                            text = "Back",
                            leadingIcon = Icons.Outlined.Radar,
                            onClick = onCollapse,
                            testTag = "aircraft_missing_back",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PrimaryActionButton(
                        text = "Flight Details",
                        trailingIcon = Icons.AutoMirrored.Outlined.ArrowForward,
                        onClick = { onOpenFlightDetails(icao24) },
                        testTag = "open_flight_details_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMetricCell(
    label: String,
    value: String,
    large: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(vertical = 2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = if (large) SkyTraceMonoStyles.MonoLarge else SkyTraceMonoStyles.MonoMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
