package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.AirspaceAlert
import com.example.domain.model.AlertSeverity
import com.example.domain.model.RecentlyViewedItem
import com.example.domain.model.SavedAircraftItem
import com.example.domain.model.SavedRegion
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.FilterChipPill
import com.example.ui.components.LiveSignalDot
import com.example.ui.map.MapCameraState
import com.example.ui.map.MercatorProjection
import com.example.ui.map.WorldLandmasses
import com.example.ui.theme.BackgroundObsidian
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
import com.example.ui.theme.SurfaceContainerLow

private enum class SavedTabFilter(val label: String) {
    ALL("All"),
    FLIGHTS("Flights"),
    AIRPORTS("Airports"),
    REGIONS("Regions"),
    ALERTS("Alerts")
}

@Composable
fun SavedScreen(
    savedAircraft: List<SavedAircraftItem>,
    savedAirportCodes: Set<String>,
    savedRegions: List<SavedRegion>,
    recentlyViewed: List<RecentlyViewedItem>,
    liveAircraft: List<AircraftState>,
    allAirports: List<Airport>,
    airspaceAlerts: List<AirspaceAlert>,
    preferences: UserPreferences,
    onInspectAircraft: (String) -> Unit,
    onRemoveSavedAircraft: (String) -> Unit,
    onViewAirportOnMap: (Airport) -> Unit,
    onOpenRegionOnMap: (SavedRegion) -> Unit,
    onSaveCurrentRegion: (String) -> Unit,
    onDeleteRegion: (String) -> Unit,
    onToggleOverheadWatch: (Boolean) -> Unit,
    onSetOverheadRadius: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(SavedTabFilter.ALL) }
    var showAddRegionDialog by remember { mutableStateOf(false) }
    var newRegionName by remember { mutableStateOf("") }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onToggleOverheadWatch(true)
    }

    val handleToggleOverheadWatch: (Boolean) -> Unit = { enable ->
        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                onToggleOverheadWatch(true)
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            onToggleOverheadWatch(enable)
        }
    }

    val savedAirports = remember(allAirports, savedAirportCodes) {
        allAirports.filter { savedAirportCodes.contains(it.iata) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundObsidian)
    ) {
        // HEADER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceContainerLow)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Saved",
                style = MaterialTheme.typography.headlineLarge,
                color = PrimaryWhite
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SavedTabFilter.entries.forEach { tab ->
                    val label = if (tab == SavedTabFilter.ALERTS && airspaceAlerts.isNotEmpty()) {
                        "Alerts (${airspaceAlerts.size})"
                    } else tab.label
                    FilterChipPill(
                        label = label,
                        selected = tab == activeTab,
                        onClick = { activeTab = tab },
                        testTag = "saved_tab_${tab.name.lowercase()}"
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // OVERHEAD WATCH & AIRSPACE ALERTS
            if (activeTab == SavedTabFilter.ALL || activeTab == SavedTabFilter.ALERTS) {
                item(key = "overhead_alerts_section") {
                    val watchBorderColor by animateColorAsState(
                        targetValue = if (preferences.overheadWatchEnabled) SignalOrange.copy(alpha = 0.65f) else OutlineVariantBorder,
                        animationSpec = tween(200),
                        label = "watch_border"
                    )
                    Column(
                        modifier = Modifier.animateItem(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "AIRSPACE ALERTS & OVERHEAD WATCH",
                            style = MaterialTheme.typography.labelMedium,
                            color = OutlineSilver
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceContainer,
                            border = BorderStroke(1.dp, watchBorderColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(14.dp)
                                    .animateContentSize(),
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
                                        Icon(
                                            imageVector = Icons.Outlined.NotificationsActive,
                                            contentDescription = null,
                                            tint = if (preferences.overheadWatchEnabled) SignalOrange else OutlineSilver,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Overhead Watch",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = PrimaryWhite
                                            )
                                            Text(
                                                text = if (preferences.overheadWatchEnabled) {
                                                    "Notifying within ${preferences.overheadWatchRadiusNm} nm"
                                                } else {
                                                    "Tap ON to monitor nearby overhead flights"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = OnSurfaceVariantZinc
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (preferences.overheadWatchEnabled) PrimaryWhite else SurfaceContainerHigh,
                                        border = BorderStroke(1.dp, OutlineVariantBorder),
                                        onClick = { handleToggleOverheadWatch(!preferences.overheadWatchEnabled) },
                                        modifier = Modifier.testTag("saved_overhead_watch_toggle")
                                    ) {
                                        Text(
                                            text = if (preferences.overheadWatchEnabled) "ON" else "OFF",
                                            style = SkyTraceMonoStyles.MonoSmall,
                                            color = if (preferences.overheadWatchEnabled) OnPrimaryObsidian else OnSurfaceVariantZinc,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = preferences.overheadWatchEnabled,
                                    enter = fadeIn(tween(180)) + expandVertically(),
                                    exit = fadeOut(tween(140)) + shrinkVertically()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Watch radius",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnSurfaceVariantZinc,
                                            modifier = Modifier.weight(1f)
                                        )
                                        listOf(10, 25, 50).forEach { radius ->
                                            val selected = preferences.overheadWatchRadiusNm == radius
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (selected) PrimaryWhite else BackgroundObsidian,
                                                border = BorderStroke(1.dp, OutlineVariantBorder),
                                                onClick = { onSetOverheadRadius(radius) }
                                            ) {
                                                Text(
                                                    text = "${radius}nm",
                                                    style = SkyTraceMonoStyles.MonoSmall,
                                                    color = if (selected) OnPrimaryObsidian else OnSurfaceVariantZinc,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = airspaceAlerts.isNotEmpty(),
                                    enter = fadeIn(tween(180)) + expandVertically(),
                                    exit = fadeOut(tween(140)) + shrinkVertically()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                                        airspaceAlerts.take(5).forEach { alert ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SurfaceContainerLow,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (alert.severity == AlertSeverity.EMERGENCY) SignalOrange else OutlineVariantBorder
                                                ),
                                                onClick = { onInspectAircraft(alert.icao24) }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.WarningAmber,
                                                        contentDescription = null,
                                                        tint = SignalOrange,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = alert.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = PrimaryWhite,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = alert.subtitle,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = OnSurfaceVariantZinc,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (activeTab == SavedTabFilter.ALERTS && airspaceAlerts.isEmpty()) {
                                    HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                                    Text(
                                        text = "No active airspace alerts right now. Emergency squawks (7500/7600/7700) and overhead watch matches will appear here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurfaceVariantZinc
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // TRACKED FLIGHTS
            if (activeTab == SavedTabFilter.ALL || activeTab == SavedTabFilter.FLIGHTS) {
                item(key = "tracked_flights_section") {
                    Column(
                        modifier = Modifier.animateItem(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TRACKED FLIGHTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = OutlineSilver
                        )
                        if (savedAircraft.isEmpty()) {
                            EmptySavedCard(
                                title = "No tracked flights yet",
                                subtitle = "Bookmark any aircraft on the map or details sheet to monitor its live status here."
                            )
                        } else {
                            savedAircraft.forEach { item ->
                                val liveMatch = liveAircraft.firstOrNull { it.icao24 == item.icao24 }
                                if (liveMatch != null && !liveMatch.onGround) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("saved_flight_live_${item.icao24}"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = SurfaceContainer,
                                        border = BorderStroke(1.dp, OutlineVariantBorder),
                                        onClick = { onInspectAircraft(item.icao24) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Column {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        LiveSignalDot(isLive = true)
                                                        Text(
                                                            text = liveMatch.displayCallsign,
                                                            style = MaterialTheme.typography.titleLarge,
                                                            color = PrimaryWhite
                                                        )
                                                    }
                                                    Text(
                                                        text = "${liveMatch.originCountry} · ICAO ${liveMatch.icao24.uppercase()}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = OnSurfaceVariantZinc
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "In flight · ${UnitFormatters.formatAltitude(liveMatch.effectiveAltitudeMeters, preferences.altitudeUnit)}",
                                                        style = SkyTraceMonoStyles.MonoSmall,
                                                        color = PrimaryWhite
                                                    )
                                                    IconButton(
                                                        onClick = { onRemoveSavedAircraft(item.icao24) },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Close,
                                                            contentDescription = "Remove saved flight",
                                                            tint = OnSurfaceVariantZinc,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(
                                                    text = UnitFormatters.formatSpeed(liveMatch.velocityMps, preferences.speedUnit),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = PrimaryWhite
                                                )
                                                Canvas(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(20.dp)
                                                ) {
                                                    val cy = size.height / 2f
                                                    drawLine(
                                                        color = SurfaceContainerHighest,
                                                        start = Offset(6.dp.toPx(), cy),
                                                        end = Offset(size.width - 6.dp.toPx(), cy),
                                                        strokeWidth = 1.5.dp.toPx(),
                                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                                                    )
                                                    val midX = size.width * 0.55f
                                                    drawLine(
                                                        color = SignalOrange,
                                                        start = Offset(6.dp.toPx(), cy),
                                                        end = Offset(midX, cy),
                                                        strokeWidth = 2.dp.toPx()
                                                    )
                                                    drawCircle(SignalOrange, 3.5.dp.toPx(), Offset(midX, cy))
                                                }
                                                Text(
                                                    text = UnitFormatters.formatHeadingShort(liveMatch.trueTrackDeg),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = PrimaryWhite
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("saved_flight_offline_${item.icao24}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = SurfaceContainer,
                                        border = BorderStroke(1.dp, OutlineVariantBorder),
                                        onClick = { onInspectAircraft(item.icao24) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.callsign,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = PrimaryWhite
                                                )
                                                Text(
                                                    text = "${item.originCountry} · ${if (liveMatch?.onGround == true) "On ground" else "Not currently in range"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = OnSurfaceVariantZinc
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(OutlineVariantBorder)
                                                )
                                                IconButton(
                                                    onClick = { onRemoveSavedAircraft(item.icao24) },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Close,
                                                        contentDescription = "Remove saved aircraft",
                                                        tint = OnSurfaceVariantZinc,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SAVED AIRPORTS 2-Col Grid
            if (activeTab == SavedTabFilter.ALL || activeTab == SavedTabFilter.AIRPORTS) {
                item(key = "saved_airports_section") {
                    val savedAirportCounts = remember(liveAircraft, savedAirports) {
                        savedAirports.associate { ap ->
                            ap.iata to UnitFormatters.countWithinNm(ap.latitude, ap.longitude, liveAircraft, 35.0)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "SAVED AIRPORTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = OutlineSilver
                        )
                        if (savedAirports.isEmpty()) {
                            EmptySavedCard(
                                title = "No saved airports",
                                subtitle = "Tap the bookmark icon on any airport in Airports to pin it here."
                            )
                        } else {
                            savedAirports.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { ap ->
                                        val count = savedAirportCounts[ap.iata] ?: 0
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("saved_airport_card_${ap.iata}"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = SurfaceContainer,
                                            border = BorderStroke(1.dp, OutlineVariantBorder),
                                            onClick = { onViewAirportOnMap(ap) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = ap.iata,
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    color = PrimaryWhite
                                                )
                                                Column {
                                                    Text(
                                                        text = ap.name,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = OnSurfaceVariantZinc,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "$count flights",
                                                        style = SkyTraceMonoStyles.MonoSmall,
                                                        color = OnSurfaceVariantZinc
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // SAVED REGIONS with Live OpenFreeMap MapLibre Mini-Map Thumbnails
            if (activeTab == SavedTabFilter.ALL || activeTab == SavedTabFilter.REGIONS) {
                item(key = "saved_regions_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SAVED REGIONS",
                                style = MaterialTheme.typography.labelMedium,
                                color = OutlineSilver
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showAddRegionDialog = true }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("save_current_region_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = PrimaryWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Pin current map",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryWhite
                                )
                            }
                        }

                        val regionAircraftMap = remember(liveAircraft, savedRegions) {
                            savedRegions.associate { region ->
                                region.id to UnitFormatters.filterWithinNm(
                                    region.centerLat,
                                    region.centerLon,
                                    liveAircraft,
                                    120.0,
                                    limit = 50
                                )
                            }
                        }

                        savedRegions.forEach { region ->
                            val regionAircraft = regionAircraftMap[region.id].orEmpty()
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("saved_region_card_${region.id}"),
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceContainer,
                                border = BorderStroke(1.dp, OutlineVariantBorder),
                                onClick = { onOpenRegionOnMap(region) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = region.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PrimaryWhite
                                        )
                                        Text(
                                            text = "${regionAircraft.size} flights nearby",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnSurfaceVariantZinc
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(120.dp)
                                                .height(76.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(BackgroundObsidian)
                                        ) {
                                            RadarRegionPreviewCanvas(
                                                region = region,
                                                nearbyAircraft = regionAircraft,
                                                showRings = preferences.showDistanceRings,
                                                radarSpectrumEnabled = preferences.radarSpectrumEnabled,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        if (savedRegions.size > 1) {
                                            IconButton(
                                                onClick = { onDeleteRegion(region.id) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Delete region",
                                                    tint = OnSurfaceVariantZinc,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // RECENTLY VIEWED
            if (activeTab == SavedTabFilter.ALL && recentlyViewed.isNotEmpty()) {
                item(key = "recently_viewed_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "RECENTLY VIEWED",
                            style = MaterialTheme.typography.labelMedium,
                            color = OutlineSilver
                        )
                        val nowMillis = remember(recentlyViewed) { System.currentTimeMillis() }
                        recentlyViewed.take(4).chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { item ->
                                    val ageSec = ((nowMillis - item.viewedAtMillis) / 1000L).coerceAtLeast(0L)
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = SurfaceContainerLow,
                                        border = BorderStroke(1.dp, OutlineVariantBorder),
                                        onClick = { onInspectAircraft(item.icao24) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = item.callsign,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = PrimaryWhite
                                            )
                                            Text(
                                                text = "${item.subtitle.substringBefore(" · ")} · ${UnitFormatters.formatRelativeTime(ageSec)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = OnSurfaceVariantZinc,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRegionDialog) {
        AlertDialog(
            onDismissRequest = { showAddRegionDialog = false },
            containerColor = SurfaceContainer,
            titleContentColor = PrimaryWhite,
            textContentColor = OnSurfaceVariantZinc,
            title = { Text("Save Current Map Region", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = newRegionName,
                    onValueChange = { newRegionName = it },
                    placeholder = { Text("e.g. North Atlantic") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newRegionName.trim()
                        if (trimmed.isNotEmpty()) {
                            onSaveCurrentRegion(trimmed)
                            newRegionName = ""
                            showAddRegionDialog = false
                        }
                    }
                ) {
                    Text("Save", color = PrimaryWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddRegionDialog = false }) {
                    Text("Cancel", color = OnSurfaceVariantZinc)
                }
            }
        )
    }
}

@Composable
private fun EmptySavedCard(
    title: String,
    subtitle: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLow,
        border = BorderStroke(1.dp, OutlineVariantBorder)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.BookmarkBorder,
                contentDescription = null,
                tint = OnSurfaceVariantZinc,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryWhite
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariantZinc
                )
            }
        }
    }
}

@Composable
private fun RadarRegionPreviewCanvas(
    region: SavedRegion,
    nearbyAircraft: List<AircraftState>,
    showRings: Boolean,
    radarSpectrumEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val cam = remember(region.centerLat, region.centerLon, region.zoom) {
        MapCameraState(
            centerLat = region.centerLat,
            centerLon = region.centerLon,
            zoom = (region.zoom - 1.5f).coerceIn(2.2f, 6.2f)
        )
    }
    val landColor = Color(0xFF1A1A20)
    val landStroke = Color(0xFF2B2B34)
    val ringColor = Color(0xFF2E2E38)

    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val cachedPaths = WorldLandmasses.polygons.mapNotNull { poly ->
                if (poly.size < 3) null
                else Path().apply {
                    for (i in poly.indices) {
                        val pt = MercatorProjection.projectToScreen(poly[i].lat, poly[i].lon, cam, w, h)
                        if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                    close()
                }
            }
            val landStrokeStyle = Stroke(width = 0.8.dp.toPx())
            val ringStrokeStyle = Stroke(width = 0.8.dp.toPx())
            val center = Offset(w / 2f, h / 2f)
            val rOuter = minOf(w, h) * 0.42f
            val rInner = rOuter * 0.55f
            val dotRadius = 2.dp.toPx()

            onDrawBehind {
                for (path in cachedPaths) {
                    drawPath(path, color = landColor)
                    drawPath(path, color = landStroke, style = landStrokeStyle)
                }

                if (showRings) {
                    drawCircle(color = ringColor, radius = rOuter, center = center, style = ringStrokeStyle)
                    drawCircle(color = ringColor, radius = rInner, center = center, style = ringStrokeStyle)
                }
                drawCircle(color = SignalOrange.copy(alpha = 0.65f), radius = dotRadius, center = center)

                val limit = minOf(nearbyAircraft.size, 36)
                for (i in 0 until limit) {
                    val ac = nearbyAircraft[i]
                    val pos = MercatorProjection.projectToScreen(ac.latitude, ac.longitude, cam, w, h)
                    if (pos.x in -4f..(w + 4f) && pos.y in -4f..(h + 4f)) {
                        val alt = ac.effectiveAltitudeMeters ?: 0.0
                        val dotColor = when {
                            ac.isEmergencySquawk -> SignalOrange
                            radarSpectrumEnabled && alt > 8500.0 -> PrimaryWhite
                            radarSpectrumEnabled && alt > 3000.0 -> Color(0xFFA78BFA)
                            radarSpectrumEnabled -> Color(0xFF38BDF8)
                            i == 0 -> SignalOrange
                            else -> PrimaryWhite.copy(alpha = 0.85f)
                        }
                        drawCircle(color = dotColor, radius = dotRadius, center = pos)
                    }
                }
            }
        }
    )
}

