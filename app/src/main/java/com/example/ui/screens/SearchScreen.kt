package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AircraftMetadata
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.RecentSearchItem
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import com.example.ui.components.LiveSignalDot
import com.example.ui.components.MinimalTabStrip
import com.example.ui.components.SkyTraceSearchField
import com.example.ui.map.LatLon
import com.example.ui.theme.BackgroundObsidian
import com.example.ui.theme.OnSurfaceVariantZinc
import com.example.ui.theme.OutlineSilver
import com.example.ui.theme.OutlineVariantBorder
import com.example.ui.theme.PrimaryWhite
import com.example.ui.theme.SignalOrange
import com.example.ui.theme.SkyTraceMonoStyles
import com.example.ui.theme.SurfaceContainer

private enum class SearchCategoryFilter(val label: String) {
    ALL("All"),
    FLIGHTS("Flights"),
    AIRPORTS("Airports"),
    EMERGENCY("Alerts")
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
        // COMPACT HEADER & SEARCH INPUT
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 16.dp, end = 16.dp, top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SkyTraceSearchField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = "Search callsign, reg, or airport",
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

            MinimalTabStrip(
                tabs = SearchCategoryFilter.entries.map { Triple(it, it.label, "search_filter_${it.name.lowercase()}") },
                selected = activeFilter,
                onSelect = { activeFilter = it }
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // SIGNATURE OVERHEAD NOW RADAR CARD
            if (closestOverhead != null && q.isEmpty() && activeFilter != SearchCategoryFilter.AIRPORTS && activeFilter != SearchCategoryFilter.EMERGENCY) {
                item(key = "overhead_now") {
                    val distNm = UnitFormatters.distanceNauticalMiles(
                        referenceCenter.lat,
                        referenceCenter.lon,
                        closestOverhead.latitude,
                        closestOverhead.longitude
                    )
                    val meta = aircraftMetadataMap[closestOverhead.icao24.lowercase()]
                    val sub = listOfNotNull(
                        meta?.typeCode ?: meta?.modelName,
                        meta?.operatorName ?: closestOverhead.originCountry
                    ).joinToString(" · ")

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overhead_flight_card"),
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceContainer,
                        border = BorderStroke(0.8.dp, SignalOrange.copy(alpha = 0.45f)),
                        onClick = { onSelectAircraft(closestOverhead) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    LiveSignalDot(isLive = true)
                                    Text(
                                        text = "OVERHEAD NOW",
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = SignalOrange
                                    )
                                }
                                Text(
                                    text = UnitFormatters.formatDistance(distNm, preferences.distanceUnit),
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = OnSurfaceVariantZinc
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = closestOverhead.displayCallsign,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PrimaryWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = UnitFormatters.formatAltitude(
                                        closestOverhead.effectiveAltitudeMeters,
                                        preferences.altitudeUnit,
                                        closestOverhead.onGround
                                    ),
                                    style = SkyTraceMonoStyles.MonoMedium,
                                    color = PrimaryWhite
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurfaceVariantZinc,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp)
                                )
                                Text(
                                    text = "${UnitFormatters.formatSpeed(closestOverhead.velocityMps, preferences.speedUnit)} · ${UnitFormatters.formatHeadingShort(closestOverhead.trueTrackDeg)}",
                                    style = SkyTraceMonoStyles.MonoSmall,
                                    color = OnSurfaceVariantZinc
                                )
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
                                color = OnSurfaceVariantZinc,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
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
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                    shape = RoundedCornerShape(999.dp),
                                    color = BackgroundObsidian,
                                    border = BorderStroke(0.5.dp, OutlineVariantBorder),
                                    onClick = { onQueryChange(item.query) }
                                ) {
                                    Text(
                                        text = item.query,
                                        style = SkyTraceMonoStyles.MonoSmall,
                                        color = PrimaryWhite,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "results_header") {
                Text(
                    text = "RESULTS",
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flight,
                            contentDescription = null,
                            tint = OnSurfaceVariantZinc,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "No results",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariantZinc
                        )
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
        metadata?.typeCode ?: aircraft.originCountry,
        UnitFormatters.formatSpeed(aircraft.velocityMps, preferences.speedUnit)
    ).joinToString(" · ")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("search_flight_row_${aircraft.icao24}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = aircraft.displayCallsign,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
        HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)
    }
}

@Composable
private fun SearchAirportRow(
    airport: Airport,
    nearbyFlights: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("search_airport_row_${airport.iata}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${airport.iata} · ${airport.city}",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = airport.country,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariantZinc,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$nearbyFlights live",
                style = SkyTraceMonoStyles.MonoSmall,
                color = OnSurfaceVariantZinc
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = OutlineVariantBorder)
    }
}
