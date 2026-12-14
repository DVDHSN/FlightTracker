package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.domain.model.TrackPoint
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.FreshnessTag
import com.example.ui.components.LiveSignalDot
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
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

@Composable
fun AircraftDetailsScreen(
    aircraft: AircraftState?,
    metadata: AircraftMetadata?,
    trackPoints: List<TrackPoint>,
    isSaved: Boolean,
    isFollowing: Boolean,
    preferences: UserPreferences,
    onLoadMetadata: (String) -> Unit,
    onCollapse: () -> Unit,
    onToggleSave: (AircraftState) -> Unit,
    onFollowOnMap: (AircraftState) -> Unit,
    onOpenFlightDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(aircraft?.icao24) {
        aircraft?.icao24?.let(onLoadMetadata)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundObsidian)
    ) {
        // LIVE OPENFREEMAP SNAPSHOT HEADER
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(224.dp)
                .background(BackgroundObsidian)
        ) {
            MapLibreMiniMap(
                centerLat = aircraft?.latitude ?: 51.4700,
                centerLon = aircraft?.longitude ?: -0.4543,
                zoom = 7.8f,
                focusAircraft = aircraft,
                trailPoints = trackPoints,
                showRings = preferences.showDistanceRings,
                ringRadiusNm = 35.0,
                showTrail = preferences.showFlightTrails,
                showLabel = true,
                radarSpectrumEnabled = preferences.radarSpectrumEnabled,
                terrain3dEnabled = preferences.terrain3dEnabled,
                modifier = Modifier.fillMaxSize()
            )

            // Floating collapse button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("aircraft_details_collapse_button"),
                    shape = CircleShape,
                    color = SurfaceContainer.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, OutlineVariantBorder),
                    onClick = onCollapse
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Collapse aircraft sheet",
                            tint = PrimaryWhite,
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
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = SurfaceContainer,
            border = BorderStroke(1.dp, OutlineVariantBorder)
        ) {
            if (aircraft == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Aircraft signal lost or unavailable",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryWhite
                        )
                        SecondaryActionButton(
                            text = "Back to Map",
                            onClick = onCollapse,
                            testTag = "aircraft_missing_back"
                        )
                    }
                }
            } else {
                val freshness = aircraft.freshness()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Sheet handle
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(SurfaceContainerHighest)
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
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LiveSignalDot(isLive = freshness == DataFreshness.LIVE)
                                    Text(
                                        text = aircraft.displayCallsign,
                                        style = MaterialTheme.typography.displaySmall,
                                        color = PrimaryWhite
                                    )
                                    FreshnessTag(freshness = freshness)
                                }
                                Text(
                                    text = listOfNotNull(
                                        metadata?.modelName ?: metadata?.typeCode,
                                        metadata?.operatorName ?: aircraft.originCountry
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PrimaryWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOfNotNull(
                                        metadata?.registration,
                                        "ICAO24 ${aircraft.icao24.uppercase()}",
                                        aircraft.squawk?.let { "Squawk $it" }
                                    ).joinToString(" · "),
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = OnSurfaceVariantZinc
                                )
                            }

                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("aircraft_details_bookmark_button"),
                                shape = CircleShape,
                                color = SurfaceContainerHigh,
                                border = BorderStroke(1.dp, if (isSaved) PrimaryWhite else OutlineVariantBorder),
                                onClick = { onToggleSave(aircraft) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Save aircraft",
                                        tint = PrimaryWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        // Real Planespotters Aircraft Photo (when available)
                        if (!metadata?.photoUrl.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BackgroundObsidian,
                                border = BorderStroke(1.dp, OutlineVariantBorder)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(148.dp)
                                ) {
                                    AsyncImage(
                                        model = metadata?.photoUrl,
                                        contentDescription = "${aircraft.displayCallsign} aircraft photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    metadata?.photoCredit?.let { credit ->
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            color = BackgroundObsidian.copy(alpha = 0.78f)
                                        ) {
                                            Text(
                                                text = "Photo · $credit",
                                                style = SkyTraceMonoStyles.MonoSmall,
                                                color = OnSurfaceVariantZinc,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Position & Status Strip
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceContainerLow,
                            border = BorderStroke(1.dp, OutlineVariantBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FlightTakeoff,
                                        contentDescription = null,
                                        tint = SignalOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = UnitFormatters.formatCoordinates(aircraft.latitude, aircraft.longitude),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PrimaryWhite
                                        )
                                        Text(
                                            text = metadata?.manufacturer?.let { "$it airframe" }
                                                ?: "Live ADS-B transponder coordinates",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnSurfaceVariantZinc
                                        )
                                    }
                                }
                                Text(
                                    text = if (aircraft.onGround) "Ground" else "En route",
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = OnSurfaceVariantZinc
                                )
                            }
                        }

                        // Clean 2-Col Telemetry Grid
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DetailMetricCard(
                                    label = "ALTITUDE",
                                    value = UnitFormatters.formatAltitude(
                                        aircraft.effectiveAltitudeMeters,
                                        preferences.altitudeUnit,
                                        aircraft.onGround
                                    ),
                                    large = true,
                                    modifier = Modifier.weight(1f)
                                )
                                DetailMetricCard(
                                    label = "SPEED",
                                    value = UnitFormatters.formatSpeed(aircraft.velocityMps, preferences.speedUnit),
                                    large = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DetailMetricCard(
                                    label = "HEADING",
                                    value = UnitFormatters.formatHeading(aircraft.trueTrackDeg),
                                    large = false,
                                    modifier = Modifier.weight(1f)
                                )
                                DetailMetricCard(
                                    label = "CLIMB / DESCENT",
                                    value = UnitFormatters.formatVerticalRate(aircraft.verticalRateMps, preferences.altitudeUnit),
                                    large = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DetailMetricCard(
                                    label = "REGISTRATION",
                                    value = metadata?.registration ?: (aircraft.squawk ?: "—"),
                                    large = false,
                                    modifier = Modifier.weight(1f)
                                )
                                DetailMetricCard(
                                    label = "UPDATED",
                                    value = if (aircraft.isFromCache) "Cached" else UnitFormatters.formatRelativeTime(aircraft.ageSeconds()),
                                    large = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bottom Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryActionButton(
                            text = if (isFollowing) "Following" else "Follow",
                            leadingIcon = Icons.Outlined.CenterFocusStrong,
                            isActive = isFollowing,
                            onClick = { onFollowOnMap(aircraft) },
                            testTag = "aircraft_follow_button",
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryActionButton(
                            text = "Flight Details",
                            trailingIcon = Icons.AutoMirrored.Outlined.ArrowForward,
                            onClick = { onOpenFlightDetails(aircraft.icao24) },
                            testTag = "open_flight_details_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailMetricCard(
    label: String,
    value: String,
    large: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLow,
        border = BorderStroke(1.dp, OutlineVariantBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = OutlineSilver
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = if (large) SkyTraceMonoStyles.MonoLarge else SkyTraceMonoStyles.MonoMedium,
                color = PrimaryWhite
            )
        }
    }
}
