package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Air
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
import androidx.compose.material3.Surface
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
import com.example.data.repository.AirportBoardData
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.AirportFlight
import com.example.domain.model.MetarReport
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.FilterChipPill
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SkyTraceSearchField
import com.example.ui.map.LatLon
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
import com.example.ui.theme.SurfaceContainerLow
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
        val q = filterQuery.trim().lowercase()
        airports
            .filter { ap ->
                q.isEmpty() ||
                    ap.iata.lowercase().contains(q) ||
                    ap.icao.lowercase().contains(q) ||
                    ap.name.lowercase().contains(q) ||
                    ap.city.lowercase().contains(q) ||
                    ap.country.lowercase().contains(q)
            }
            .sortedBy {
                UnitFormatters.distanceNauticalMiles(referenceCenter.lat, referenceCenter.lon, it.latitude, it.longitude)
            }
    }

    val nearestHub = sortedAirports.firstOrNull { it.isMajorHub } ?: sortedAirports.firstOrNull()
    val nearbyGrid = remember(sortedAirports, nearestHub) {
        sortedAirports.filter { it.iata != nearestHub?.iata }.take(14)
    }
    val nearbyRows = remember(nearbyGrid) { nearbyGrid.chunked(2) }
    val nearbyCounts = remember(aircraftList, nearbyGrid) {
        nearbyGrid.associate { ap ->
            ap.iata to UnitFormatters.countWithinNm(ap.latitude, ap.longitude, aircraftList, 35.0)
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
            .background(BackgroundObsidian)
    ) {
        // HEADER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceContainerLow)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "Airports",
                    style = MaterialTheme.typography.headlineLarge,
                    color = PrimaryWhite
                )
                Text(
                    text = nearestHub?.let { "Near ${it.city}" } ?: "Worldwide",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariantZinc
                )
            }
            SkyTraceSearchField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = "Filter global airports (IATA, city, country)…",
                trailingContent = {
                    if (filterQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { filterQuery = "" },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear airport filter",
                                tint = OnSurfaceVariantZinc,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("airports_search_field")
            )
        }
        HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                    val isSaved = savedAirportCodes.contains(nearestHub.iata)
                    val metar = metarMap[nearestHub.icao.uppercase()]
                    val board = airportBoards[nearestHub.icao.uppercase()]

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "NEAREST HUB",
                            style = MaterialTheme.typography.labelMedium,
                            color = OutlineSilver
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("nearest_hub_card"),
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceContainer,
                            border = BorderStroke(1.dp, OutlineVariantBorder)
                        ) {
                            Column {
                                // Live OpenFreeMap + MapLibre Airport Runway & Approach Preview
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(148.dp)
                                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                        .background(BackgroundObsidian)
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

                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        metar?.flightCategory?.let { cat ->
                                            FlightCategoryPill(cat)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = SurfaceContainer.copy(alpha = 0.92f),
                                            border = BorderStroke(1.dp, OutlineVariantBorder)
                                        ) {
                                            Text(
                                                text = "${nearbyAircraft.size} nearby",
                                                style = SkyTraceMonoStyles.MonoSmall,
                                                color = PrimaryWhite,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)

                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = nearestHub.iata,
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = PrimaryWhite
                                            )
                                            Text(
                                                text = nearestHub.icao,
                                                style = SkyTraceMonoStyles.MonoSmall,
                                                color = OnSurfaceVariantZinc
                                            )
                                        }
                                        Text(
                                            text = nearestHub.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PrimaryWhite
                                        )
                                        Text(
                                            text = "${UnitFormatters.formatDistance(distNm, preferences.distanceUnit)} away · ${nearestHub.city}, ${nearestHub.country}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnSurfaceVariantZinc
                                        )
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

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PrimaryActionButton(
                                            text = "View on Map",
                                            leadingIcon = Icons.Outlined.Radar,
                                            onClick = { onViewAirportOnMap(nearestHub) },
                                            minHeightDp = 48,
                                            testTag = "view_nearest_hub_on_map",
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("save_nearest_hub_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = SurfaceContainerHigh,
                                            border = BorderStroke(1.dp, if (isSaved) PrimaryWhite else OutlineVariantBorder),
                                            onClick = { onToggleSaveAirport(nearestHub.iata) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                                    contentDescription = "Save ${nearestHub.iata} airport",
                                                    tint = PrimaryWhite,
                                                    modifier = Modifier.size(20.dp)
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

            if (nearbyGrid.isNotEmpty()) {
                item(key = "nearby_airports_header") {
                    Text(
                        text = "NEARBY AIRPORTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = OutlineSilver
                    )
                }

                items(nearbyRows.size, key = { idx -> nearbyRows[idx].joinToString("_") { it.iata } }) { rowIdx ->
                    val pair = nearbyRows[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { ap ->
                            val dist = remember(referenceCenter, ap) {
                                UnitFormatters.distanceNauticalMiles(
                                    referenceCenter.lat,
                                    referenceCenter.lon,
                                    ap.latitude,
                                    ap.longitude
                                )
                            }
                            NearbyAirportBentoCard(
                                airport = ap,
                                distanceText = UnitFormatters.formatDistance(dist, preferences.distanceUnit),
                                flightsCount = nearbyCounts[ap.iata] ?: 0,
                                metarCategory = metarMap[ap.icao.uppercase()]?.flightCategory,
                                onClick = { inspectedAirport = ap },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (sortedAirports.isEmpty()) {
                item(key = "empty_airports_filter") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceContainerLow,
                        border = BorderStroke(1.dp, OutlineVariantBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No matching airports",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryWhite
                            )
                            Text(
                                text = "Try searching by 3-letter IATA, 4-letter ICAO, city, or country.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariantZinc
                            )
                        }
                    }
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
        val isSaved = savedAirportCodes.contains(ap.iata)

        ModalBottomSheet(
            onDismissRequest = { inspectedAirport = null },
            sheetState = sheetState,
            containerColor = SurfaceContainer,
            contentColor = PrimaryWhite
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
                                text = "${ap.iata} / ${ap.icao}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PrimaryWhite
                            )
                            metar?.flightCategory?.let { FlightCategoryPill(it) }
                        }
                        Text(
                            text = "${ap.name} · ${ap.city}, ${ap.country}",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariantZinc,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onToggleSaveAirport(ap.iata) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Save ${ap.iata} airport",
                                tint = PrimaryWhite
                            )
                        }
                        IconButton(
                            onClick = { inspectedAirport = null },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close airport sheet",
                                tint = OnSurfaceVariantZinc
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BackgroundObsidian)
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
                    text = "View ${ap.iata} on Live Map",
                    leadingIcon = Icons.Outlined.Radar,
                    onClick = {
                        inspectedAirport = null
                        onViewAirportOnMap(ap)
                    },
                    minHeightDp = 48,
                    testTag = "sheet_view_airport_${ap.iata}",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MetarWeatherStrip(metar: MetarReport) {
    var showRaw by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLow,
        border = BorderStroke(1.dp, OutlineVariantBorder),
        onClick = { showRaw = !showRaw }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Air,
                        contentDescription = null,
                        tint = SignalOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "LIVE METAR",
                        style = MaterialTheme.typography.labelMedium,
                        color = OutlineSilver
                    )
                }
                metar.flightCategory?.let { FlightCategoryPill(it) }
            }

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
                color = PrimaryWhite
            )

            AnimatedVisibility(visible = showRaw) {
                Text(
                    text = metar.rawOb,
                    style = SkyTraceMonoStyles.MonoSmall,
                    color = OnSurfaceVariantZinc
                )
            }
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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AirportBoardTab.entries.forEach { tab ->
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
                FilterChipPill(
                    label = "${tab.label}$countSuffix",
                    selected = tab == activeTab,
                    compact = true,
                    onClick = { activeTab = tab },
                    testTag = "airport_board_${airport.iata}_${tab.name.lowercase()}"
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceContainerLow,
            border = BorderStroke(1.dp, OutlineVariantBorder),
            modifier = Modifier.animateContentSize()
        ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "airport_board_tab"
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (tab) {
                        AirportBoardTab.NEARBY -> {
                            if (nearbyAircraft.isEmpty()) {
                                Text(
                                    text = "No live ADS-B traffic within 40 nm right now.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurfaceVariantZinc
                                )
                            } else {
                                nearbyAircraft.take(5).forEach { ac ->
                                    LiveAirportTrafficRow(ac = ac, preferences = preferences, onClick = { onSelectAircraft(ac) })
                                }
                            }
                        }

                        AirportBoardTab.ARRIVALS -> {
                            val arrivals = board?.arrivals.orEmpty()
                            when {
                                arrivals.isNotEmpty() -> {
                                    arrivals.take(6).forEach { flight ->
                                        AirportFlightRow(
                                            flight = flight,
                                            airportIcao = airport.icao,
                                            timeText = timeFormat.format(Date(flight.lastSeenSec * 1000L)),
                                            isArrival = true
                                        )
                                    }
                                }
                                liveInbound.isNotEmpty() -> {
                                    Text(
                                        text = "LIVE ADS-B INBOUND / APPROACH",
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = OutlineSilver
                                    )
                                    liveInbound.take(5).forEach { ac ->
                                        LiveAirportTrafficRow(ac = ac, preferences = preferences, onClick = { onSelectAircraft(ac) })
                                    }
                                }
                                else -> {
                                    Text(
                                        text = board?.statusNote ?: "No recent arrivals or descending ADS-B traffic recorded nearby.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurfaceVariantZinc
                                    )
                                }
                            }
                        }

                        AirportBoardTab.DEPARTURES -> {
                            val departures = board?.departures.orEmpty()
                            when {
                                departures.isNotEmpty() -> {
                                    departures.take(6).forEach { flight ->
                                        AirportFlightRow(
                                            flight = flight,
                                            airportIcao = airport.icao,
                                            timeText = timeFormat.format(Date(flight.firstSeenSec * 1000L)),
                                            isArrival = false
                                        )
                                    }
                                }
                                liveOutbound.isNotEmpty() -> {
                                    Text(
                                        text = "LIVE ADS-B CLIMBING / OUTBOUND",
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = OutlineSilver
                                    )
                                    liveOutbound.take(5).forEach { ac ->
                                        LiveAirportTrafficRow(ac = ac, preferences = preferences, onClick = { onSelectAircraft(ac) })
                                    }
                                }
                                else -> {
                                    Text(
                                        text = board?.statusNote ?: "No recent departures or climbing ADS-B traffic recorded nearby.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurfaceVariantZinc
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
                color = PrimaryWhite
            )
            Text(
                text = "${ac.originCountry} · ${UnitFormatters.formatSpeed(ac.velocityMps, preferences.speedUnit)}",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariantZinc
            )
        }
        Text(
            text = UnitFormatters.formatAltitude(
                ac.effectiveAltitudeMeters,
                preferences.altitudeUnit,
                ac.onGround
            ),
            style = SkyTraceMonoStyles.MonoSmall,
            color = PrimaryWhite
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
                tint = SignalOrange,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = flight.callsign,
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryWhite
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val from = if (isArrival) (flight.estDepartureAirport ?: "----") else airportIcao
                    val to = if (isArrival) airportIcao else (flight.estArrivalAirport ?: "----")
                    Text(from, style = SkyTraceMonoStyles.MonoSmall, color = OnSurfaceVariantZinc)
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = OutlineSilver,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(to, style = SkyTraceMonoStyles.MonoSmall, color = OnSurfaceVariantZinc)
                }
            }
        }
        Text(
            text = "${timeText}Z",
            style = SkyTraceMonoStyles.MonoSmall,
            color = OutlineSilver
        )
    }
}

@Composable
private fun NearbyAirportBentoCard(
    airport: Airport,
    distanceText: String,
    flightsCount: Int,
    metarCategory: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("airport_bento_${airport.iata}"),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariantBorder),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = airport.iata,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PrimaryWhite
                )
                if (metarCategory != null) {
                    FlightCategoryPill(metarCategory)
                } else {
                    Text(
                        text = distanceText,
                        style = SkyTraceMonoStyles.MonoSmall,
                        color = OutlineSilver
                    )
                }
            }
            Column {
                Text(
                    text = airport.city,
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$distanceText · $flightsCount flights",
                    style = SkyTraceMonoStyles.MonoSmall,
                    color = OnSurfaceVariantZinc,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
