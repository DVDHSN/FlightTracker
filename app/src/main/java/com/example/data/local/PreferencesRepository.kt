package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AltitudeUnit
import com.example.domain.model.DistanceUnit
import com.example.domain.model.SpeedUnit
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "skytrace_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val ALTITUDE_UNIT = stringPreferencesKey("altitude_unit")
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val SHOW_FLIGHT_LABELS = booleanPreferencesKey("show_flight_labels")
        val SHOW_DISTANCE_RINGS = booleanPreferencesKey("show_distance_rings")
        val SHOW_FLIGHT_TRAILS = booleanPreferencesKey("show_flight_trails")
        val REFRESH_INTERVAL = intPreferencesKey("refresh_interval_sec")
        val RADAR_SPECTRUM = booleanPreferencesKey("radar_spectrum_enabled")
        val TERRAIN_3D = booleanPreferencesKey("terrain_3d_enabled")
        val TRACK_UP = booleanPreferencesKey("track_up_enabled")
        val OVERHEAD_WATCH = booleanPreferencesKey("overhead_watch_enabled")
        val OVERHEAD_RADIUS_NM = intPreferencesKey("overhead_watch_radius_nm")
        val SQUAWK_ALERTS = booleanPreferencesKey("squawk_alerts_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            altitudeUnit = runCatching {
                AltitudeUnit.valueOf(prefs[Keys.ALTITUDE_UNIT] ?: AltitudeUnit.FEET.name)
            }.getOrDefault(AltitudeUnit.FEET),
            speedUnit = runCatching {
                SpeedUnit.valueOf(prefs[Keys.SPEED_UNIT] ?: SpeedUnit.KNOTS.name)
            }.getOrDefault(SpeedUnit.KNOTS),
            distanceUnit = runCatching {
                DistanceUnit.valueOf(prefs[Keys.DISTANCE_UNIT] ?: DistanceUnit.NM.name)
            }.getOrDefault(DistanceUnit.NM),
            showFlightLabels = prefs[Keys.SHOW_FLIGHT_LABELS] ?: true,
            showDistanceRings = prefs[Keys.SHOW_DISTANCE_RINGS] ?: true,
            showFlightTrails = prefs[Keys.SHOW_FLIGHT_TRAILS] ?: true,
            refreshIntervalSeconds = prefs[Keys.REFRESH_INTERVAL] ?: 12,
            radarSpectrumEnabled = prefs[Keys.RADAR_SPECTRUM] ?: false,
            terrain3dEnabled = prefs[Keys.TERRAIN_3D] ?: false,
            trackUpEnabled = prefs[Keys.TRACK_UP] ?: false,
            overheadWatchEnabled = prefs[Keys.OVERHEAD_WATCH] ?: false,
            overheadWatchRadiusNm = prefs[Keys.OVERHEAD_RADIUS_NM] ?: 25,
            squawkAlertsEnabled = prefs[Keys.SQUAWK_ALERTS] ?: true
        )
    }

    suspend fun setAltitudeUnit(unit: AltitudeUnit) {
        context.dataStore.edit { it[Keys.ALTITUDE_UNIT] = unit.name }
    }

    suspend fun setSpeedUnit(unit: SpeedUnit) {
        context.dataStore.edit { it[Keys.SPEED_UNIT] = unit.name }
    }

    suspend fun setDistanceUnit(unit: DistanceUnit) {
        context.dataStore.edit { it[Keys.DISTANCE_UNIT] = unit.name }
    }

    suspend fun setShowFlightLabels(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_FLIGHT_LABELS] = show }
    }

    suspend fun setShowDistanceRings(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DISTANCE_RINGS] = show }
    }

    suspend fun setShowFlightTrails(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_FLIGHT_TRAILS] = show }
    }

    suspend fun setRefreshIntervalSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.REFRESH_INTERVAL] = seconds.coerceIn(5, 60) }
    }

    suspend fun setRadarSpectrumEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RADAR_SPECTRUM] = enabled }
    }

    suspend fun setTerrain3dEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TERRAIN_3D] = enabled }
    }

    suspend fun setTrackUpEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TRACK_UP] = enabled }
    }

    suspend fun setOverheadWatchEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OVERHEAD_WATCH] = enabled }
    }

    suspend fun setOverheadWatchRadiusNm(radiusNm: Int) {
        context.dataStore.edit { it[Keys.OVERHEAD_RADIUS_NM] = radiusNm.coerceIn(5, 100) }
    }

    suspend fun setSquawkAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SQUAWK_ALERTS] = enabled }
    }
}
