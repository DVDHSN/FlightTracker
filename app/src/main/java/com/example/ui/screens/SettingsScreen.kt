package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.AircraftState
import com.example.domain.model.AltitudeUnit
import com.example.domain.model.DistanceUnit
import com.example.domain.model.SpeedUnit
import com.example.domain.model.UserPreferences
import com.example.ui.map.MapLibreMiniMap
import com.example.ui.theme.BackgroundObsidian
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.OnSurfaceVariantZinc
import com.example.ui.theme.OutlineSilver
import com.example.ui.theme.OutlineVariantBorder
import com.example.ui.theme.PrimaryWhite
import com.example.ui.theme.SkyTraceMonoStyles
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHighest
import com.example.ui.theme.SurfaceContainerLow

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onSetAltitudeUnit: (AltitudeUnit) -> Unit,
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onSetDistanceUnit: (DistanceUnit) -> Unit,
    onSetShowFlightLabels: (Boolean) -> Unit,
    onSetShowDistanceRings: (Boolean) -> Unit,
    onSetShowFlightTrails: (Boolean) -> Unit,
    onSetRadarSpectrum: (Boolean) -> Unit,
    onSetTerrain3d: (Boolean) -> Unit,
    onSetTrackUp: (Boolean) -> Unit,
    onSetOverheadWatch: (Boolean) -> Unit,
    onSetOverheadRadius: (Int) -> Unit,
    onSetSquawkAlerts: (Boolean) -> Unit,
    onSetRefreshInterval: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onSetOverheadWatch(true)
    }

    val handleOverheadWatchChange: (Boolean) -> Unit = { enable ->
        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                onSetOverheadWatch(true)
            } else {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            onSetOverheadWatch(enable)
        }
    }

    val previewAircraft = remember {
        AircraftState(
            icao24 = "40095d",
            callsign = "BAW117",
            originCountry = "United Kingdom",
            timePositionSec = null,
            lastContactSec = 0L,
            longitude = -0.4543,
            latitude = 51.4700,
            baroAltitudeMeters = 10000.0,
            geoAltitudeMeters = 10100.0,
            onGround = false,
            velocityMps = 235.0,
            trueTrackDeg = 75.0,
            verticalRateMps = 0.0,
            squawk = "1234",
            isFromCache = false
        )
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                color = PrimaryWhite
            )
        }
        HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LIVE OPENFREEMAP + MAPLIBRE MAP PREVIEW CARD
            item(key = "preview_card") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, OutlineVariantBorder)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                .background(BackgroundObsidian)
                        ) {
                            MapLibreMiniMap(
                                centerLat = 51.4700,
                                centerLon = -0.4543,
                                zoom = 8.4f,
                                focusAircraft = previewAircraft,
                                showRings = preferences.showDistanceRings,
                                ringRadiusNm = 20.0,
                                showTrail = preferences.showFlightTrails,
                                showLabel = preferences.showFlightLabels,
                                radarSpectrumEnabled = preferences.radarSpectrumEnabled,
                                terrain3dEnabled = preferences.terrain3dEnabled,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Live map preview",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariantZinc
                            )
                            val themeMode = buildString {
                                append(if (preferences.radarSpectrumEnabled) "Radar Spectrum" else "Monochrome")
                                if (preferences.terrain3dEnabled) append(" · 3D")
                            }
                            Text(
                                text = themeMode,
                                style = SkyTraceMonoStyles.MonoSmall,
                                color = PrimaryWhite
                            )
                        }
                    }
                }
            }

            // UNITS (Tactile Segmented Controls)
            item(key = "units_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "UNITS",
                        style = MaterialTheme.typography.labelMedium,
                        color = OutlineSilver
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceContainer,
                        border = BorderStroke(1.dp, OutlineVariantBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SegmentedUnitRow(
                                label = "Altitude",
                                options = listOf("ft" to AltitudeUnit.FEET, "m" to AltitudeUnit.METERS),
                                selected = preferences.altitudeUnit,
                                onSelect = onSetAltitudeUnit,
                                testTagPrefix = "unit_altitude"
                            )
                            SegmentedUnitRow(
                                label = "Speed",
                                options = listOf("kts" to SpeedUnit.KNOTS, "km/h" to SpeedUnit.KMH),
                                selected = preferences.speedUnit,
                                onSelect = onSetSpeedUnit,
                                testTagPrefix = "unit_speed"
                            )
                            SegmentedUnitRow(
                                label = "Distance",
                                options = listOf("nm" to DistanceUnit.NM, "km" to DistanceUnit.KM),
                                selected = preferences.distanceUnit,
                                onSelect = onSetDistanceUnit,
                                testTagPrefix = "unit_distance"
                            )
                        }
                    }
                }
            }

            // MAP DISPLAY TOGGLES (Grouped in unified card to reduce visual clutter)
            item(key = "map_display_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MAP DISPLAY",
                        style = MaterialTheme.typography.labelMedium,
                        color = OutlineSilver
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceContainer,
                        border = BorderStroke(1.dp, OutlineVariantBorder)
                    ) {
                        Column {
                            SettingsSwitchItem(
                                title = "Flight Labels",
                                subtitle = "Show callsigns on the map",
                                checked = preferences.showFlightLabels,
                                onCheckedChange = onSetShowFlightLabels,
                                testTag = "toggle_flight_labels"
                            )
                            HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                            SettingsSwitchItem(
                                title = "Distance Rings",
                                subtitle = "Show range rings around your location",
                                checked = preferences.showDistanceRings,
                                onCheckedChange = onSetShowDistanceRings,
                                testTag = "toggle_distance_rings"
                            )
                            HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                            SettingsSwitchItem(
                                title = "Flight Trails",
                                subtitle = "Show recorded path behind selected aircraft",
                                checked = preferences.showFlightTrails,
                                onCheckedChange = onSetShowFlightTrails,
                                testTag = "toggle_flight_trails"
                            )
                            HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                            SettingsSwitchItem(
                                title = "Radar Spectrum",
                                subtitle = "Color-code aircraft & trails by altitude",
                                checked = preferences.radarSpectrumEnabled,
                                onCheckedChange = onSetRadarSpectrum,
                                testTag = "toggle_radar_spectrum"
                            )
                            HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                            SettingsSwitchItem(
                                title = "3D Buildings & Tilt",
                                subtitle = "Extrude urban structures & 3D perspective",
                                checked = preferences.terrain3dEnabled,
                                onCheckedChange = onSetTerrain3d,
                                testTag = "toggle_terrain_3d"
                            )
                            HorizontalDivider(thickness = 1.dp, color = OutlineVariantBorder)
                            SettingsSwitchItem(
                                title = "Track-Up Mode",
                                subtitle = "Rotate map to match followed aircraft heading",
                                checked = preferences.trackUpEnabled,
                                onCheckedChange = onSetTrackUp,
                                testTag = "toggle_track_up"
                            )
                        }
                    }
                }
            }

            // AIRSPACE ALERTS
            item(key = "airspace_alerts_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "AIRSPACE ALERTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = OutlineSilver
                    )
                    Column(
                        modifier = Modifier.animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsSwitchRow(
                            title = "Overhead Watch",
                            subtitle = "Alert when aircraft fly within watch radius",
                            checked = preferences.overheadWatchEnabled,
                            onCheckedChange = handleOverheadWatchChange,
                            testTag = "toggle_overhead_watch"
                        )
                        AnimatedVisibility(
                            visible = preferences.overheadWatchEnabled,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(140)) + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceContainer,
                                border = BorderStroke(1.dp, OutlineVariantBorder)
                            ) {
                                Box(modifier = Modifier.padding(12.dp)) {
                                    SegmentedUnitRow(
                                        label = "Watch Radius",
                                        options = listOf("10nm" to 10, "25nm" to 25, "50nm" to 50),
                                        selected = when {
                                            preferences.overheadWatchRadiusNm <= 15 -> 10
                                            preferences.overheadWatchRadiusNm <= 35 -> 25
                                            else -> 50
                                        },
                                        onSelect = onSetOverheadRadius,
                                        testTagPrefix = "overhead_radius"
                                    )
                                }
                            }
                        }
                        SettingsSwitchRow(
                            title = "Emergency Squawk Alerts",
                            subtitle = "Highlight & notify on 7500 / 7600 / 7700 transponders",
                            checked = preferences.squawkAlertsEnabled,
                            onCheckedChange = onSetSquawkAlerts,
                            testTag = "toggle_squawk_alerts"
                        )
                    }
                }
            }

            // REFRESH CADENCE
            item(key = "refresh_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "OPENSKY POLLING CADENCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = OutlineSilver
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceContainer,
                        border = BorderStroke(1.dp, OutlineVariantBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SegmentedUnitRow(
                                label = "Refresh Interval",
                                options = listOf("10s" to 10, "15s" to 15, "30s" to 30),
                                selected = when {
                                    preferences.refreshIntervalSeconds <= 12 -> 10
                                    preferences.refreshIntervalSeconds <= 20 -> 15
                                    else -> 30
                                },
                                onSelect = onSetRefreshInterval,
                                testTagPrefix = "refresh_interval"
                            )
                        }
                    }
                }
            }

            // ABOUT & TERMS
            item(key = "about_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_about_card"),
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceContainerLow,
                    border = BorderStroke(1.dp, OutlineVariantBorder),
                    onClick = { showPrivacyDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SkyTrace",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryWhite
                            )
                            Text(
                                text = "OpenSky · HexDB · Planespotters · AviationWeather",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariantZinc
                            )
                        }
                        Text(
                            text = "v2.5.0",
                            style = SkyTraceMonoStyles.MonoSmall,
                            color = OutlineSilver
                        )
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = SurfaceContainer,
            titleContentColor = PrimaryWhite,
            textContentColor = OnSurfaceVariantZinc,
            title = { Text("SkyTrace · Data & Privacy", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Live aircraft state vectors and airport flight boards are retrieved from the OpenSky Network public ADS-B API. Airframe registrations, photos, and live METAR observations are fetched from HexDB, Planespotters.net, and AviationWeather.gov. Saved flights, airports, regions, and preferences remain local in Room and DataStore.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close", color = PrimaryWhite)
                }
            }
        )
    }
}

@Composable
private fun <T> SegmentedUnitRow(
    label: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = PrimaryWhite
        )
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = BackgroundObsidian,
            border = BorderStroke(1.dp, OutlineVariantBorder)
        ) {
            Row(modifier = Modifier.padding(2.dp)) {
                options.forEach { (title, value) ->
                    val isSelected = value == selected
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) PrimaryWhite else BackgroundObsidian,
                        animationSpec = tween(180),
                        label = "seg_bg"
                    )
                    val pillFg by animateColorAsState(
                        targetValue = if (isSelected) OnPrimaryObsidian else OnSurfaceVariantZinc,
                        animationSpec = tween(180),
                        label = "seg_fg"
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(pillBg)
                            .clickable { onSelect(value) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("${testTagPrefix}_$title"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            style = SkyTraceMonoStyles.MonoSmall,
                            color = pillFg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariantBorder),
        onClick = { onCheckedChange(!checked) }
    ) {
        SettingsSwitchContent(
            title = title,
            subtitle = subtitle,
            checked = checked
        )
    }
}

@Composable
private fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag)
    ) {
        SettingsSwitchContent(
            title = title,
            subtitle = subtitle,
            checked = checked
        )
    }
}

@Composable
private fun SettingsSwitchContent(
    title: String,
    subtitle: String,
    checked: Boolean
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) PrimaryWhite else SurfaceContainerHighest,
        animationSpec = tween(160),
        label = "switch_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) OnPrimaryObsidian else OutlineSilver,
        animationSpec = tween(160),
        label = "switch_thumb"
    )
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_progress"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = PrimaryWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariantZinc
            )
        }
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(24.dp)
                .clip(CircleShape)
                .background(trackColor)
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = thumbProgress * 20.dp.toPx()
                    }
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
