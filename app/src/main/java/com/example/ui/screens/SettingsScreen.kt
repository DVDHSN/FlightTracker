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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.AltitudeUnit
import com.example.domain.model.DistanceUnit
import com.example.domain.model.SpeedUnit
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferences
import com.example.ui.theme.SkyTraceMonoStyles

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onSetThemeMode: (ThemeMode) -> Unit,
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
    onSetClustering: (Boolean) -> Unit,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // APPEARANCE
            item(key = "appearance_section") {
                SettingsSectionBlock(title = "APPEARANCE") {
                    Column {
                        SegmentedUnitRow(
                            label = "Theme",
                            options = listOf(
                                "System" to ThemeMode.SYSTEM,
                                "Dark" to ThemeMode.DARK,
                                "Light" to ThemeMode.LIGHT
                            ),
                            selected = preferences.themeMode,
                            onSelect = onSetThemeMode,
                            testTagPrefix = "theme_mode"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            // UNITS
            item(key = "units_section") {
                SettingsSectionBlock(title = "UNITS") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SegmentedUnitRow(
                            label = "Altitude",
                            options = listOf("ft" to AltitudeUnit.FEET, "m" to AltitudeUnit.METERS),
                            selected = preferences.altitudeUnit,
                            onSelect = onSetAltitudeUnit,
                            testTagPrefix = "unit_altitude"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        SegmentedUnitRow(
                            label = "Speed",
                            options = listOf("kts" to SpeedUnit.KNOTS, "km/h" to SpeedUnit.KMH),
                            selected = preferences.speedUnit,
                            onSelect = onSetSpeedUnit,
                            testTagPrefix = "unit_speed"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        SegmentedUnitRow(
                            label = "Distance",
                            options = listOf("nm" to DistanceUnit.NM, "km" to DistanceUnit.KM),
                            selected = preferences.distanceUnit,
                            onSelect = onSetDistanceUnit,
                            testTagPrefix = "unit_distance"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            // MAP DISPLAY TOGGLES
            item(key = "map_display_section") {
                SettingsSectionBlock(title = "MAP DISPLAY") {
                    Column {
                        SettingsSwitchItem(
                            title = "Flight Labels",
                            checked = preferences.showFlightLabels,
                            onCheckedChange = onSetShowFlightLabels,
                            testTag = "toggle_flight_labels"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchItem(
                            title = "Distance Rings",
                            checked = preferences.showDistanceRings,
                            onCheckedChange = onSetShowDistanceRings,
                            testTag = "toggle_distance_rings"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchItem(
                            title = "Flight Trails",
                            checked = preferences.showFlightTrails,
                            onCheckedChange = onSetShowFlightTrails,
                            testTag = "toggle_flight_trails"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchItem(
                            title = "Radar Spectrum",
                            checked = preferences.radarSpectrumEnabled,
                            onCheckedChange = onSetRadarSpectrum,
                            testTag = "toggle_radar_spectrum"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchItem(
                            title = "3D Buildings",
                            checked = preferences.terrain3dEnabled,
                            onCheckedChange = onSetTerrain3d,
                            testTag = "toggle_terrain_3d"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchItem(
                            title = "Track-Up Mode",
                            checked = preferences.trackUpEnabled,
                            onCheckedChange = onSetTrackUp,
                            testTag = "toggle_track_up"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchItem(
                            title = "Aircraft Clustering",
                            checked = preferences.aircraftClusteringEnabled,
                            onCheckedChange = onSetClustering,
                            testTag = "toggle_aircraft_clustering"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            // AIRSPACE ALERTS
            item(key = "airspace_alerts_section") {
                SettingsSectionBlock(title = "ALERTS") {
                    Column(modifier = Modifier.animateContentSize()) {
                        SettingsSwitchItem(
                            title = "Overhead Watch",
                            checked = preferences.overheadWatchEnabled,
                            onCheckedChange = handleOverheadWatchChange,
                            testTag = "toggle_overhead_watch"
                        )
                        AnimatedVisibility(
                            visible = preferences.overheadWatchEnabled,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(140)) + shrinkVertically()
                        ) {
                            Column {
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                Box(modifier = Modifier.padding(vertical = 4.dp)) {
                                    SegmentedUnitRow(
                                        label = "Radius",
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
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchItem(
                            title = "Emergency Squawks",
                            checked = preferences.squawkAlertsEnabled,
                            onCheckedChange = onSetSquawkAlerts,
                            testTag = "toggle_squawk_alerts"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            // REFRESH CADENCE
            item(key = "refresh_section") {
                SettingsSectionBlock(title = "POLLING") {
                    Column {
                        SegmentedUnitRow(
                            label = "Refresh Rate",
                            options = listOf("10s" to 10, "15s" to 15, "30s" to 30),
                            selected = when {
                                preferences.refreshIntervalSeconds <= 12 -> 10
                                preferences.refreshIntervalSeconds <= 20 -> 15
                                else -> 30
                            },
                            onSelect = onSetRefreshInterval,
                            testTagPrefix = "refresh_interval"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            // ABOUT & SOURCES
            item(key = "about_card") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showPrivacyDialog = true }
                        .padding(vertical = 8.dp)
                        .testTag("settings_about_card"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FLIGHTTRACKER // ADS-B",
                        style = SkyTraceMonoStyles.MonoSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "v2.5",
                        style = SkyTraceMonoStyles.MonoSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            titleContentColor = MaterialTheme.colorScheme.primary,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("FlightTracker · Data & Privacy", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Live aircraft state vectors and airport flight boards are retrieved from the OpenSky Network public ADS-B API. Airframe registrations, photos, and live METAR observations are fetched from HexDB, Planespotters.net, and AviationWeather.gov. Saved flights, airports, regions, and preferences remain local in Room and DataStore.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionBlock(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.outline
        )
        content()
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
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(modifier = Modifier.padding(2.dp)) {
                options.forEach { (title, value) ->
                    val isSelected = value == selected
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        animationSpec = tween(180),
                        label = "seg_bg"
                    )
                    val pillFg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "seg_fg"
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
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
private fun SettingsSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = tween(160),
        label = "switch_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline,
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
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(22.dp)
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
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
