package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlightLand
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AirportSearchEngine
import com.example.data.repository.AirportBoardData
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.AirportFlight
import com.example.domain.model.MetarReport
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.MinimalTabStrip
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SkyTraceSearchField
import com.example.ui.map.LatLon
import com.example.ui.map.MapLibreMiniMap
import com.example.ui.theme.SkyTraceMonoStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AirportBoardTab(val label: String) {
    NEARBY("Nearby"),
    ARRIVALS("Arrivals"),
    DEPARTURES("Departures")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirportsScreen(
    airports: List<Airport>,
    aircraftList: List<AircraftState>,
    savedAirportCodes: Set<String>,
    metarMap: Map<String, MetarReport>,
    airportBoards: Map<String, AirportBoardData>,
    referenceCenter: LatLon,
    preferences: UserPreferences,
    onLoadAirportEnrichment: (Airport) -> Unit,
    onViewAirportOnMap: (Airport) -> Unit,
    onToggleSaveAirport: (String) -> Unit,
    onSelectAircraft: (AircraftState) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterQuery by remember { mutableStateOf("") }
    var inspectedAirport by remember { mutableStateOf<Airport?>(null) }

    val sortedAirports = remember(airports, referenceCenter, filterQuery) {
        val q = filterQuery.trim()
        if (q.isEmpty()) {
            airports.sortedBy {
                UnitFormatters.distanceNauticalMiles(referenceCenter.lat, referenceCenter.lon, it.latitude, it.longitude)
            }
        } else {
            AirportSearchEngine.search(
                airports = airports,
                query = q,
                refLat = referenceCenter.lat,
                refLon = referenceCenter.lon,
                limit = 40
            )
        }
    }

    val nearestHub = sortedAirports.firstOrNull { it.isMajorHub } ?: sortedAirports.firstOrNull()
    val nearbyGrid = remember(sortedAirports, nearestHub) {
        sortedAirports.filter { it.displayCode != nearestHub?.displayCode }.take(20)
    }
    val nearbyCounts = remember(aircraftList, nearbyGrid) {
        nearbyGrid.associate { ap ->
            ap.displayCode to UnitFormatters.countWithinNm(ap.latitude, ap.longitude, aircraftList, 35.0)
        }
    }

    LaunchedEffect(nearestHub?.icao) {
        nearestHub?.let(onLoadAirportEnrichment)
    }

    LaunchedEffect(inspectedAirport?.icao) {
        inspectedAirport?.let(onLoadAirportEnrichment)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Airports",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            SkyTraceSearchField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = "Search IATA, city, or country",
                trailingContent = {
                    if (filterQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { filterQuery = "" },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear airport filter",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("airports_search_field")
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (nearestHub != null) {
                item(key = "nearest_hub_${nearestHub.icao}") {
                    val nearbyAircraft = remember(aircraftList, nearestHub) {
                        UnitFormatters.filterWithinNm(
                            nearestHub.latitude,
                            nearestHub.longitude,
                            aircraftList,
                            40.0
                        )
                    }
                    val distNm = UnitFormatters.distanceNauticalMiles(
                        referenceCenter.lat,
                        referenceCenter.lon,
                        nearestHub.latitude,
                        nearestHub.longitude
                    )
                    val isSaved = savedAirportCodes.contains(nearestHub.displayCode)
                    val metar = metarMap[nearestHub.icao.uppercase()]
                    val board = airportBoards[nearestHub.icao.uppercase()]

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nearest_hub_card"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NEAREST HUB",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                text = UnitFormatters.formatDistance(distNm, preferences.distanceUnit),
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(96.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            key(nearestHub.icao) {
                                MapLibreMiniMap(
                                    centerLat = nearestHub.latitude,
                                    centerLon = nearestHub.longitude,
                                    zoom = 12.6f,
                                    focusAirport = nearestHub,
                                    nearbyAircraft = nearbyAircraft,
                                    showRings = true,
                                    ringRadiusNm = 15.0,
                                    showTrail = false,
                                    radarSpectrumEnabled = preferences.radarSpectrumEnabled,
                                    terrain3dEnabled = preferences.terrain3dEnabled,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            val catPrefix = metar?.flightCategory?.uppercase()?.let { "$it · " } ?: ""
                            Text(
                                text = "$catPrefix${nearbyAircraft.size} nearby",
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = nearestHub.displayCode,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${nearestHub.city} · ${nearestHub.country}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onToggleSaveAirport(nearestHub.displayCode) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("save_nearest_hub_button")
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Save ${nearestHub.displayCode} airport",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onViewAirportOnMap(nearestHub) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("view_nearest_hub_on_map")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Radar,
                                        contentDescription = "View ${nearestHub.displayCode} on map",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (metar != null) {
                            MetarWeatherStrip(metar = metar)
                        }

                        AirportOperationsBoard(
                            airport = nearestHub,
                            nearbyAircraft = nearbyAircraft,
                            board = board,
                            preferences = preferences,
                            onSelectAircraft = onSelectAircraft
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            if (nearbyGrid.isNotEmpty()) {
                item(key = "nearby_airports_header") {
                    Text(
                        text = "NEARBY AIRPORTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                items(nearbyGrid.size, key = { idx -> nearbyGrid[idx].displayCode }) { idx ->
                    val ap = nearbyGrid[idx]
                    val dist = remember(referenceCenter, ap) {
                        UnitFormatters.distanceNauticalMiles(
                            referenceCenter.lat,
                            referenceCenter.lon,
                            ap.latitude,
                            ap.longitude
                        )
                    }
                    NearbyAirportListRow(
                        airport = ap,
                        distanceText = UnitFormatters.formatDistance(dist, preferences.distanceUnit),
                        flightsCount = nearbyCounts[ap.displayCode] ?: 0,
                        metarCategory = metarMap[ap.icao.uppercase()]?.flightCategory,
                        onClick = { inspectedAirport = ap },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            if (sortedAirports.isEmpty()) {
                item(key = "empty_airports_filter") {
                    Text(
                        text = "No matching airports.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
        }
    }

    inspectedAirport?.let { ap ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val nearbyForSheet = remember(aircraftList, ap) {
            UnitFormatters.filterWithinNm(ap.latitude, ap.longitude, aircraftList, 40.0)
        }
        val metar = metarMap[ap.icao.uppercase()]
        val board = airportBoards[ap.icao.uppercase()]
        val isSaved = savedAirportCodes.contains(ap.displayCode)

        ModalBottomSheet(
            onDismissRequest = { inspectedAirport = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                text = if (ap.iata.isNotBlank()) "${ap.iata} / ${ap.icao}" else ap.icao,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            metar?.flightCategory?.let { FlightCategoryPill(it) }
                        }
                        Text(
                            text = "${ap.name} · ${ap.city}, ${ap.country}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onToggleSaveAirport(ap.displayCode) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Save ${ap.displayCode} airport",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { inspectedAirport = null },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close airport sheet",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    key(ap.icao) {
                        MapLibreMiniMap(
                            centerLat = ap.latitude,
                            centerLon = ap.longitude,
                            zoom = 12.6f,
                            focusAirport = ap,
                            nearbyAircraft = nearbyForSheet,
                            showRings = true,
                            ringRadiusNm = 15.0,
                            showTrail = false,
                            radarSpectrumEnabled = preferences.radarSpectrumEnabled,
                            terrain3dEnabled = preferences.terrain3dEnabled,
                            interactive = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (metar != null) {
                    MetarWeatherStrip(metar = metar)
                }

                AirportOperationsBoard(
                    airport = ap,
                    nearbyAircraft = nearbyForSheet,
                    board = board,
                    preferences = preferences,
                    onSelectAircraft = { ac ->
                        inspectedAirport = null
                        onSelectAircraft(ac)
                    }
                )

                PrimaryActionButton(
                    text = "View ${ap.displayCode} on Live Map",
                    leadingIcon = Icons.Outlined.Radar,
                    onClick = {
                        inspectedAirport = null
                        onViewAirportOnMap(ap)
                    },
                    minHeightDp = 48,
                    testTag = "sheet_view_airport_${ap.displayCode}",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MetarWeatherStrip(metar: MetarReport) {
    var showRaw by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { showRaw = !showRaw }
            .animateContentSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(2.dp))

        val windPart = when {
            metar.windSpeedKt == null -> null
            metar.windGustKt != null -> "Wind ${metar.windDirDeg?.let { "%03d°".format(it) } ?: "VRB"} ${metar.windSpeedKt}G${metar.windGustKt}kt"
            else -> "Wind ${metar.windDirDeg?.let { "%03d°".format(it) } ?: "VRB"} ${metar.windSpeedKt}kt"
        }
        val visPart = metar.visibilityStr?.let { "Vis $it" }
        val tempPart = if (metar.tempC != null) {
            val dp = metar.dewpointC?.let { "/${it.toInt()}" } ?: ""
            "${metar.tempC.toInt()}${dp}°C"
        } else null
        val qnhPart = metar.altimeterHpa?.let { "${it.toInt()} hPa" }

        Text(
            text = listOfNotNull(windPart, visPart, tempPart, qnhPart, metar.wxString?.takeIf { it.isNotBlank() })
                .joinToString(" · ")
                .ifBlank { "Weather observation active" },
            style = SkyTraceMonoStyles.MonoSmall,
            color = MaterialTheme.colorScheme.primary
        )

        AnimatedVisibility(visible = showRaw) {
            Text(
                text = metar.rawOb,
                style = SkyTraceMonoStyles.MonoSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AirportOperationsBoard(
    airport: Airport,
    nearbyAircraft: List<AircraftState>,
    board: AirportBoardData?,
    preferences: UserPreferences,
    onSelectAircraft: (AircraftState) -> Unit
) {
    var activeTab by remember { mutableStateOf(AirportBoardTab.NEARBY) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val liveInbound = remember(nearbyAircraft) {
        nearbyAircraft.filter { !it.onGround && ((it.verticalRateMps ?: 0.0) < -1.0 || (it.effectiveAltitudeMeters ?: 99999.0) < 3200.0) }
    }
    val liveOutbound = remember(nearbyAircraft) {
        nearbyAircraft.filter { !it.onGround && (it.verticalRateMps ?: 0.0) > 1.0 }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        MinimalTabStrip(
            tabs = AirportBoardTab.entries.map { tab ->
                val countSuffix = when (tab) {
                    AirportBoardTab.NEARBY -> " (${nearbyAircraft.size})"
                    AirportBoardTab.ARRIVALS -> {
                        val c = board?.arrivals?.takeIf { it.isNotEmpty() }?.size ?: liveInbound.size
                        if (c > 0) " ($c)" else ""
                    }
                    AirportBoardTab.DEPARTURES -> {
                        val c = board?.departures?.takeIf { it.isNotEmpty() }?.size ?: liveOutbound.size
                        if (c > 0) " ($c)" else ""
                    }
                }
                Triple(tab, "${tab.label}$countSuffix", "airport_board_${airport.displayCode}_${tab.name.lowercase()}")
            },
            selected = activeTab,
            onSelect = { activeTab = it }
        )

        Box(modifier = Modifier.animateContentSize()) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "airport_board_tab"
            ) { tab ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    when (tab) {
                        AirportBoardTab.NEARBY -> {
                            if (nearbyAircraft.isEmpty()) {
                                Text(
                                    text = "No live traffic within 40 nm.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            } else {
                                nearbyAircraft.take(3).forEach { ac ->
                                    LiveAirportTrafficRow(ac = ac, preferences = preferences, onClick = { onSelectAircraft(ac) })
                                }
                            }
                        }

                        AirportBoardTab.ARRIVALS -> {
                            val arrivals = board?.arrivals.orEmpty()
                            when {
                                arrivals.isNotEmpty() -> {
                                    arrivals.take(3).forEach { flight ->
                                        AirportFlightRow(
                                            flight = flight,
                                            airportIcao = airport.icao,
                                            timeText = timeFormat.format(Date(flight.lastSeenSec * 1000L)),
                                            isArrival = true
                                        )
                                    }
                                }
                                liveInbound.isNotEmpty() -> {
                                    liveInbound.take(3).forEach { ac ->
                                        LiveAirportTrafficRow(ac = ac, preferences = preferences, onClick = { onSelectAircraft(ac) })
                                    }
                                }
                                else -> {
                                    Text(
                                        text = board?.statusNote ?: "No recent arrivals or inbound traffic.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        AirportBoardTab.DEPARTURES -> {
                            val departures = board?.departures.orEmpty()
                            when {
                                departures.isNotEmpty() -> {
                                    departures.take(3).forEach { flight ->
                                        AirportFlightRow(
                                            flight = flight,
                                            airportIcao = airport.icao,
                                            timeText = timeFormat.format(Date(flight.firstSeenSec * 1000L)),
                                            isArrival = false
                                        )
                                    }
                                }
                                liveOutbound.isNotEmpty() -> {
                                    liveOutbound.take(3).forEach { ac ->
                                        LiveAirportTrafficRow(ac = ac, preferences = preferences, onClick = { onSelectAircraft(ac) })
                                    }
                                }
                                else -> {
                                    Text(
                                        text = board?.statusNote ?: "No recent departures or outbound traffic.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 4.dp)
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

@Composable
private fun LiveAirportTrafficRow(
    ac: AircraftState,
    preferences: UserPreferences,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = ac.displayCallsign,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${ac.originCountry} · ${UnitFormatters.formatSpeed(ac.velocityMps, preferences.speedUnit)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = UnitFormatters.formatAltitude(
                ac.effectiveAltitudeMeters,
                preferences.altitudeUnit,
                ac.onGround
            ),
            style = SkyTraceMonoStyles.MonoSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun AirportFlightRow(
    flight: AirportFlight,
    airportIcao: String,
    timeText: String,
    isArrival: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (isArrival) Icons.Outlined.FlightLand else Icons.Outlined.FlightTakeoff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = flight.callsign,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val from = if (isArrival) (flight.estDepartureAirport ?: "----") else airportIcao
                    val to = if (isArrival) airportIcao else (flight.estArrivalAirport ?: "----")
                    Text(from, style = SkyTraceMonoStyles.MonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(to, style = SkyTraceMonoStyles.MonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text(
            text = "${timeText}Z",
            style = SkyTraceMonoStyles.MonoSmall,
            color = MaterialTheme.colorScheme.outline
        )
    }
}

@Composable
private fun NearbyAirportListRow(
    airport: Airport,
    distanceText: String,
    flightsCount: Int,
    metarCategory: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("airport_bento_${airport.displayCode}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(vertical = 8.dp),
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
                    text = airport.displayCode,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = airport.city,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$distanceText · $flightsCount",
                style = SkyTraceMonoStyles.MonoSmall,
                color = MaterialTheme.colorScheme.outline,
                maxLines = 1
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}
