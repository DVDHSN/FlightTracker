package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalAirport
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
import androidx.compose.ui.draw.drawWithCache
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
import com.example.domain.model.Airport
import com.example.domain.model.RecentSearchItem
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.FilterChipPill
import com.example.ui.components.LiveSignalDot
import com.example.ui.components.SkyTraceSearchField
import com.example.ui.map.LatLon
import com.example.ui.map.drawPlaneMarker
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

private enum class SearchCategoryFilter(val label: String) {
    ALL("All"),
    FLIGHTS("Flights"),
    AIRCRAFT("Aircraft"),
    AIRPORTS("Airports"),
    EMERGENCY("Alerts 7xxx")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    aircraftList: List<AircraftState>,
    airports: List<Airport>,
    aircraftMetadataMap: Map<String, AircraftMetadata>,
    recentSearches: List<RecentSearchItem>,
    referenceCenter: LatLon,
    preferences: UserPreferences,
    onSelectAircraft: (AircraftState) -> Unit,
    onSelectAirport: (Airport) -> Unit,
    onRecordSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(SearchCategoryFilter.ALL) }

    val closestOverhead = remember(aircraftList, referenceCenter) {
        aircraftList
            .filter { !it.onGround }
            .minByOrNull {
                UnitFormatters.distanceNauticalMiles(
                    referenceCenter.lat,
                    referenceCenter.lon,
                    it.latitude,
                    it.longitude
                )
            }
    }

    val q = query.trim().lowercase()
    val flightLevelThresholdMeters = remember(q) {
        val flMatch = Regex("^fl\\s*(\\d{2,3})$").find(q)
        flMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { fl ->
            ((fl * 100) - 1500).coerceAtLeast(0) * 0.3048
        }
    }

    val matchingAircraft = remember(aircraftList, aircraftMetadataMap, q, flightLevelThresholdMeters, activeFilter) {
        if (activeFilter == SearchCategoryFilter.AIRPORTS) {
            emptyList()
        } else {
            aircraftList.filter { ac ->
                val matchesCategory = if (activeFilter == SearchCategoryFilter.EMERGENCY) {
                    ac.isEmergencySquawk
                } else {
                    true
                }
                if (!matchesCategory) return@filter false

                val meta = aircraftMetadataMap[ac.icao24.lowercase()]
                val matchesAltQuery = flightLevelThresholdMeters != null &&
                    !ac.onGround &&
                    (ac.effectiveAltitudeMeters ?: 0.0) >= flightLevelThresholdMeters

                q.isEmpty() ||
                    matchesAltQuery ||
                    ac.displayCallsign.lowercase().contains(q) ||
                    ac.icao24.lowercase().contains(q) ||
                    ac.originCountry.lowercase().contains(q) ||
                    (ac.squawk?.contains(q) == true) ||
                    (meta?.registration?.lowercase()?.contains(q) == true) ||
                    (meta?.modelName?.lowercase()?.contains(q) == true) ||
                    (meta?.typeCode?.lowercase()?.contains(q) == true) ||
                    (meta?.operatorName?.lowercase()?.contains(q) == true)
            }.take(30)
        }
    }

    val matchingAirports = remember(airports, q, activeFilter) {
        if (activeFilter == SearchCategoryFilter.FLIGHTS ||
            activeFilter == SearchCategoryFilter.AIRCRAFT ||
            activeFilter == SearchCategoryFilter.EMERGENCY
        ) {
            emptyList()
        } else {
            airports.filter { ap ->
                q.isEmpty() ||
                    ap.iata.lowercase().contains(q) ||
                    ap.icao.lowercase().contains(q) ||
                    ap.name.lowercase().contains(q) ||
                    ap.city.lowercase().contains(q) ||
                    ap.country.lowercase().contains(q)
            }.sortedBy {
                UnitFormatters.distanceNauticalMiles(
                    referenceCenter.lat,
                    referenceCenter.lon,
                    it.latitude,
                    it.longitude
                )
            }.take(20)
        }
    }

    val nearbyAirportCounts = remember(aircraftList, matchingAirports) {
        matchingAirports.associate { ap ->
            ap.iata to UnitFormatters.countWithinNm(ap.latitude, ap.longitude, aircraftList, 35.0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundObsidian)
    ) {
        // HEADER & SEARCH INPUT
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceContainerLow)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Search",
                style = MaterialTheme.typography.headlineLarge,
                color = PrimaryWhite
            )

            SkyTraceSearchField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = "Search callsign, reg, type, FL350, or airport…",
                activeBorder = true,
                onSubmit = { onRecordSearch(query) },
                trailingContent = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                tint = OnSurfaceVariantZinc,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("search_screen_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SearchCategoryFilter.entries.forEach { category ->
                    FilterChipPill(
                        label = category.label,
                        selected = category == activeFilter,
                        onClick = { activeFilter = category },
                        testTag = "search_filter_${category.name.lowercase()}"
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
            // OVERHEAD NOW card
            if (closestOverhead != null && q.isEmpty() && activeFilter != SearchCategoryFilter.AIRPORTS && activeFilter != SearchCategoryFilter.EMERGENCY) {
                item(key = "overhead_now") {
                    val distNm = UnitFormatters.distanceNauticalMiles(
                        referenceCenter.lat,
                        referenceCenter.lon,
                        closestOverhead.latitude,
                        closestOverhead.longitude
                    )
                    val meta = aircraftMetadataMap[closestOverhead.icao24.lowercase()]
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OVERHEAD NOW",
                                style = MaterialTheme.typography.labelMedium,
                                color = OutlineSilver
                            )
                            Text(
                                text = "${UnitFormatters.formatDistance(distNm, preferences.distanceUnit)} away",
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = OnSurfaceVariantZinc
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("overhead_flight_card"),
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceContainer,
                            border = BorderStroke(1.dp, OutlineVariantBorder),
                            onClick = { onSelectAircraft(closestOverhead) }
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
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            LiveSignalDot(isLive = true)
                                            Text(
                                                text = closestOverhead.displayCallsign,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = PrimaryWhite
                                            )
                                        }
                                        Text(
                                            text = listOfNotNull(
                                                meta?.modelName ?: meta?.typeCode,
                                                meta?.registration,
                                                closestOverhead.originCountry
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnSurfaceVariantZinc
                                        )
                                    }
                                    Text(
                                        text = UnitFormatters.formatAltitude(
                                            closestOverhead.effectiveAltitudeMeters,
                                            preferences.altitudeUnit,
                                            closestOverhead.onGround
                                        ),
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = PrimaryWhite
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = UnitFormatters.formatHeadingShort(closestOverhead.trueTrackDeg),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PrimaryWhite
                                        )
                                        Text(
                                            text = "Heading",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OutlineSilver
                                        )
                                    }
                                    val beaconPulseTransition = rememberInfiniteTransition(label = "overhead_arc")
                                    val pulseRadiusFactor by beaconPulseTransition.animateFloat(
                                        initialValue = 1.0f,
                                        targetValue = 2.1f,
                                        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Restart),
                                        label = "arc_pulse_r"
                                    )
                                    val pulseAlpha by beaconPulseTransition.animateFloat(
                                        initialValue = 0.45f,
                                        targetValue = 0f,
                                        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Restart),
                                        label = "arc_pulse_a"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(28.dp)
                                            .drawWithCache {
                                                val w = size.width
                                                val h = size.height
                                                val padX = 8.dp.toPx()
                                                val baseY = h - 6.dp.toPx()
                                                val dashEffect = PathEffect.dashPathEffect(
                                                    floatArrayOf(3.dp.toPx(), 3.dp.toPx())
                                                )
                                                val fullPath = Path().apply {
                                                    moveTo(padX, baseY)
                                                    quadraticBezierTo(w / 2f, -4.dp.toPx(), w - padX, baseY)
                                                }
                                                val activePath = Path().apply {
                                                    moveTo(padX, baseY)
                                                    quadraticBezierTo(w * 0.30f, 4.dp.toPx(), w * 0.54f, 9.dp.toPx())
                                                }
                                                val fullStroke = Stroke(width = 1.5.dp.toPx(), pathEffect = dashEffect)
                                                val activeStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                                val dotR = 3.dp.toPx()
                                                val startCenter = Offset(padX, baseY)
                                                val endCenter = Offset(w - padX, baseY)
                                                val planeCenter = Offset(w * 0.54f, 9.dp.toPx())
                                                val basePulseR = 7.dp.toPx()
                                                onDrawBehind {
                                                    drawPath(
                                                        path = fullPath,
                                                        color = SurfaceContainerHighest,
                                                        style = fullStroke
                                                    )
                                                    drawPath(
                                                        path = activePath,
                                                        color = SignalOrange,
                                                        style = activeStroke
                                                    )
                                                    drawCircle(SignalOrange, dotR, startCenter)
                                                    drawCircle(SurfaceContainerHighest, dotR, endCenter)
                                                    drawCircle(
                                                        color = SignalOrange.copy(alpha = pulseAlpha),
                                                        radius = basePulseR * pulseRadiusFactor,
                                                        center = planeCenter
                                                    )
                                                    drawPlaneMarker(
                                                        center = planeCenter,
                                                        headingDeg = 88f,
                                                        scale = 0.65f,
                                                        color = SignalOrange,
                                                        isSelected = false
                                                    )
                                                }
                                            }
                                    )
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = UnitFormatters.formatSpeed(closestOverhead.velocityMps, preferences.speedUnit),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PrimaryWhite
                                        )
                                        Text(
                                            text = "Ground speed",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OutlineSilver
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // RECENT SEARCHES
            if (recentSearches.isNotEmpty()) {
                item(key = "recent_searches") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RECENT",
                                style = MaterialTheme.typography.labelMedium,
                                color = OutlineSilver
                            )
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryWhite,
                                modifier = Modifier
                                    .clickable(onClick = onClearRecentSearches)
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("clear_recent_searches")
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recentSearches.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceContainer,
                                    border = BorderStroke(1.dp, OutlineVariantBorder),
                                    onClick = { onQueryChange(item.query) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = null,
                                            tint = OutlineSilver,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = item.query,
                                            style = SkyTraceMonoStyles.MonoSmall,
                                            color = PrimaryWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // LIVE FLIGHTS & AIRPORTS header
            item(key = "results_header") {
                Text(
                    text = "LIVE FLIGHTS & AIRPORTS",
                    style = MaterialTheme.typography.labelMedium,
                    color = OutlineSilver
                )
            }

            items(matchingAircraft, key = { "ac_${it.icao24}" }) { ac ->
                SearchFlightRow(
                    aircraft = ac,
                    metadata = aircraftMetadataMap[ac.icao24.lowercase()],
                    preferences = preferences,
                    onClick = {
                        if (query.isNotBlank()) onRecordSearch(query)
                        else onRecordSearch(ac.displayCallsign)
                        onSelectAircraft(ac)
                    },
                    modifier = Modifier.animateItem()
                )
            }

            items(matchingAirports, key = { "ap_${it.iata}" }) { ap ->
                val nearbyCount = nearbyAirportCounts[ap.iata] ?: 0
                SearchAirportRow(
                    airport = ap,
                    nearbyFlights = nearbyCount,
                    onClick = {
                        if (query.isNotBlank()) onRecordSearch(query)
                        else onRecordSearch(ap.iata)
                        onSelectAirport(ap)
                    },
                    modifier = Modifier.animateItem()
                )
            }

            if (matchingAircraft.isEmpty() && matchingAirports.isEmpty()) {
                item(key = "empty_search") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceContainerLow,
                        border = BorderStroke(1.dp, OutlineVariantBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Flight,
                                contentDescription = null,
                                tint = OnSurfaceVariantZinc,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "No matching flights or airports",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryWhite
                            )
                            Text(
                                text = "Try searching by callsign, registration, FL350, squawk, or IATA airport code.",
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

@Composable
private fun SearchFlightRow(
    aircraft: AircraftState,
    metadata: AircraftMetadata?,
    preferences: UserPreferences,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subLine = listOfNotNull(
        metadata?.typeCode ?: metadata?.modelName,
        metadata?.registration,
        aircraft.originCountry,
        UnitFormatters.formatSpeed(aircraft.velocityMps, preferences.speedUnit)
    ).joinToString(" · ")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_flight_row_${aircraft.icao24}"),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, if (aircraft.isEmergencySquawk) SignalOrange else OutlineVariantBorder),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(SurfaceContainerHigh, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flight,
                        contentDescription = null,
                        tint = if (aircraft.isEmergencySquawk) SignalOrange else PrimaryWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = aircraft.displayCallsign,
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryWhite
                        )
                        Text(
                            text = aircraft.icao24.uppercase(),
                            style = SkyTraceMonoStyles.MonoSmall,
                            color = OnSurfaceVariantZinc
                        )
                        if (aircraft.isEmergencySquawk) {
                            Text(
                                text = "SQ ${aircraft.squawk}",
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = SignalOrange
                            )
                        }
                    }
                    Text(
                        text = subLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariantZinc,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = UnitFormatters.formatAltitude(
                    aircraft.effectiveAltitudeMeters,
                    preferences.altitudeUnit,
                    aircraft.onGround
                ),
                style = SkyTraceMonoStyles.MonoSmall,
                color = PrimaryWhite
            )
        }
    }
}

@Composable
private fun SearchAirportRow(
    airport: Airport,
    nearbyFlights: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_airport_row_${airport.iata}"),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariantBorder),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(SurfaceContainerHigh, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalAirport,
                        contentDescription = null,
                        tint = PrimaryWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "${airport.iata} · ${airport.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${airport.city}, ${airport.country}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariantZinc,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "$nearbyFlights flights",
                style = SkyTraceMonoStyles.MonoSmall,
                color = OnSurfaceVariantZinc
            )
        }
    }
}
