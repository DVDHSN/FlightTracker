package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.AirspaceAlert
import com.example.domain.model.RecentlyViewedItem
import com.example.domain.model.SavedAircraftItem
import com.example.domain.model.SavedRegion
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.LiveSignalDot
import com.example.ui.components.MinimalTabStrip
import com.example.ui.map.MapCameraState
import com.example.ui.map.MercatorProjection
import com.example.ui.map.WorldLandmasses
import com.example.ui.theme.BackgroundObsidian
import com.example.ui.theme.MapLandmassFill
import com.example.ui.theme.MapLandmassStroke
import com.example.ui.theme.MapRingInner
import com.example.ui.theme.MapSeaFill
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.OnSurfaceVariantZinc
import com.example.ui.theme.OutlineSilver
import com.example.ui.theme.OutlineVariantBorder
import com.example.ui.theme.PrimaryWhite
import com.example.ui.theme.SignalOrange
import com.example.ui.theme.SkyTraceMonoStyles
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh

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
        allAirports.filter {
            savedAirportCodes.contains(it.displayCode) ||
                (it.iata.isNotBlank() && savedAirportCodes.contains(it.iata)) ||
                savedAirportCodes.contains(it.icao)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundObsidian)
    ) {
        // COMPACT HEADER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 16.dp, end = 16.dp, top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Saved",
                style = MaterialTheme.typography.headlineMedium,
                color = PrimaryWhite
            )
            MinimalTabStrip(
                tabs = SavedTabFilter.entries.map { tab ->
                    Triple(tab, tab.label, "saved_tab_${tab.name.lowercase()}")
                },
                selected = activeTab,
                onSelect = { activeTab = it }
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // OVERHEAD WATCH & AIRSPACE ALERTS
            if (activeTab == SavedTabFilter.ALL || activeTab == SavedTabFilter.ALERTS) {
                item(key = "overhead_alerts_section") {
                    Column(
                        modifier = Modifier
                            .animateItem()
                            .animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Overhead Watch",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PrimaryWhite
                                )
                                Text(
                                    text = if (preferences.overheadWatchEnabled) {
                                        "Within ${preferences.overheadWatchRadiusNm} nm"
                                    } else {
                                        "Off"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurfaceVariantZinc
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (preferences.overheadWatchEnabled) PrimaryWhite else SurfaceContainerHigh,
                                border = BorderStroke(0.5.dp, OutlineVariantBorder),
                                onClick = { handleToggleOverheadWatch(!preferences.overheadWatchEnabled) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("saved_overhead_watch_toggle")
                            ) {
                                Text(
                                    text = if (preferences.overheadWatchEnabled) "ON" else "OFF",
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = if (preferences.overheadWatchEnabled) OnPrimaryObsidian else OnSurfaceVariantZinc,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = preferences.overheadWatchEnabled,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(140)) + shrinkVertically()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Radius",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurfaceVariantZinc,
                                    modifier = Modifier.weight(1f)
                                )
                                listOf(10, 25, 50).forEach { radius ->
                                    val selected = preferences.overheadWatchRadiusNm == radius
                                    Surface(
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (selected) PrimaryWhite else BackgroundObsidian,
                                        border = BorderStroke(0.5.dp, OutlineVariantBorder),
                                        onClick = { onSetOverheadRadius(radius) }
                                    ) {
                                        Text(
                                            text = "${radius}nm",
                                            style = SkyTraceMonoStyles.MonoSmall,
                                            color = if (selected) OnPrimaryObsidian else OnSurfaceVariantZinc,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                            Column {
                                airspaceAlerts.take(5).forEach { alert ->
                                    HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { onInspectAircraft(alert.icao24) }
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = SignalOrange,
                                            modifier = Modifier.size(15.dp)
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
                        if (activeTab == SavedTabFilter.ALERTS && airspaceAlerts.isEmpty()) {
                            Text(
                                text = "No active airspace alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariantZinc,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)
                    }
                }
            }

            // TRACKED FLIGHTS
            if (activeTab == SavedTabFilter.ALL || activeTab == SavedTabFilter.FLIGHTS) {
                item(key = "tracked_flights_section") {
                    Column(
                        modifier = Modifier.animateItem(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "TRACKED FLIGHTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = OutlineSilver
                        )
                        if (savedAircraft.isEmpty()) {
                            EmptySavedRow("No tracked flights yet")
                        } else {
                            savedAircraft.forEach { item ->
                                val liveMatch = liveAircraft.firstOrNull { it.icao24 == item.icao24 }
                                val isAirborne = liveMatch != null && !liveMatch.onGround
                                val rowTag = if (isAirborne) {
                                    "saved_flight_live_${item.icao24}"
                                } else {
                                    "saved_flight_offline_${item.icao24}"
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clickable { onInspectAircraft(item.icao24) }
                                        .padding(vertical = 6.dp)
                                        .testTag(rowTag),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        LiveSignalDot(isLive = isAirborne)
                                        Column {
                                            Text(
                                                text = liveMatch?.displayCallsign ?: item.callsign,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = PrimaryWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val sub = if (isAirborne && liveMatch != null) {
                                                "${
                                                    UnitFormatters.formatAltitude(
                                                        liveMatch.effectiveAltitudeMeters,
                                                        preferences.altitudeUnit
                                                    )
                                                } · ${UnitFormatters.formatSpeed(liveMatch.velocityMps, preferences.speedUnit)} · ${
                                                    UnitFormatters.formatHeadingShort(liveMatch.trueTrackDeg)
                                                }"
                                            } else {
                                                "${item.originCountry} · ${if (liveMatch?.onGround == true) "On ground" else "Out of range"}"
                                            }
                                            Text(
                                                text = sub,
                                                style = if (isAirborne) SkyTraceMonoStyles.MonoSmall else MaterialTheme.typography.bodySmall,
                                                color = OnSurfaceVariantZinc,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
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
                                HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)
                            }
                        }
                    }
                }
            }

            // SAVED AIRPORTS (Clean 1-col hairline list)
            if (activeTab == SavedTabFilter.ALL || activeTab == SavedTabFilter.AIRPORTS) {
                item(key = "saved_airports_section") {
                    val savedAirportCounts = remember(liveAircraft, savedAirports) {
                        savedAirports.associate { ap ->
                            ap.displayCode to UnitFormatters.countWithinNm(ap.latitude, ap.longitude, liveAircraft, 35.0)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "SAVED AIRPORTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = OutlineSilver
                        )
                        if (savedAirports.isEmpty()) {
                            EmptySavedRow("No saved airports")
                        } else {
                            savedAirports.forEach { ap ->
                                val count = savedAirportCounts[ap.displayCode] ?: 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clickable { onViewAirportOnMap(ap) }
                                        .padding(vertical = 8.dp)
                                        .testTag("saved_airport_card_${ap.displayCode}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = ap.displayCode,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PrimaryWhite
                                        )
                                        Text(
                                            text = ap.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OnSurfaceVariantZinc,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "$count live",
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = OutlineSilver
                                    )
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)
                            }
                        }
                    }
                }
            }

            // SAVED REGIONS
            if (activeTab == SavedTabFilter.ALL || activeTab == SavedTabFilter.REGIONS) {
                item(key = "saved_regions_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    .minimumInteractiveComponentSize()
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
                                    text = "Pin map",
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable { onOpenRegionOnMap(region) }
                                    .padding(vertical = 6.dp)
                                    .testTag("saved_region_card_${region.id}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = region.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PrimaryWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${regionAircraft.size} nearby",
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = OnSurfaceVariantZinc
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .width(84.dp)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(0.5.dp, OutlineVariantBorder, RoundedCornerShape(8.dp))
                                            .background(MapSeaFill)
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
                            HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)
                        }
                    }
                }
            }

            // RECENTLY VIEWED
            if (activeTab == SavedTabFilter.ALL && recentlyViewed.isNotEmpty()) {
                item(key = "recently_viewed_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "RECENTLY VIEWED",
                            style = MaterialTheme.typography.labelMedium,
                            color = OutlineSilver
                        )
                        val nowMillis = remember(recentlyViewed) { System.currentTimeMillis() }
                        recentlyViewed.take(4).forEach { item ->
                            val ageSec = ((nowMillis - item.viewedAtMillis) / 1000L).coerceAtLeast(0L)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onInspectAircraft(item.icao24) }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = item.callsign,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PrimaryWhite
                                    )
                                    Text(
                                        text = item.subtitle.substringBefore(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurfaceVariantZinc,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = UnitFormatters.formatRelativeTime(ageSec),
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = OutlineSilver
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)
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
private fun EmptySavedRow(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = OnSurfaceVariantZinc,
        modifier = Modifier.padding(vertical = 8.dp)
    )
    HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)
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
    val landColor = MapLandmassFill
    val seaColor = MapSeaFill
    val landStroke = MapLandmassStroke
    val ringColor = MapRingInner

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
                drawRect(color = seaColor)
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

