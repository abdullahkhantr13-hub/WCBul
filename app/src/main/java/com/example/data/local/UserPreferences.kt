package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DistanceUnit
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.wcBulDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wcbul_preferences"
)

data class AppPreferences(
    val defaultRadiusMeters: Int = 1500,
    val distanceUnit: DistanceUnit = DistanceUnit.METRIC,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastLat: Double = 41.0369,
    val lastLon: Double = 28.9850,
    val lastPlaceLabel: String = "İstanbul (Taksim)"
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val DEFAULT_RADIUS = intPreferencesKey("default_radius_meters")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_LAT = doublePreferencesKey("last_lat")
        val LAST_LON = doublePreferencesKey("last_lon")
        val LAST_PLACE_LABEL = stringPreferencesKey("last_place_label")
    }

    val preferencesFlow: Flow<AppPreferences> = context.wcBulDataStore.data.map { prefs ->
        AppPreferences(
            defaultRadiusMeters = prefs[Keys.DEFAULT_RADIUS] ?: 1500,
            distanceUnit = DistanceUnit.entries.firstOrNull {
                it.name == prefs[Keys.DISTANCE_UNIT]
            } ?: DistanceUnit.METRIC,
            themeMode = ThemeMode.entries.firstOrNull {
                it.name == prefs[Keys.THEME_MODE]
            } ?: ThemeMode.SYSTEM,
            lastLat = prefs[Keys.LAST_LAT] ?: 41.0369,
            lastLon = prefs[Keys.LAST_LON] ?: 28.9850,
            lastPlaceLabel = prefs[Keys.LAST_PLACE_LABEL] ?: "İstanbul (Taksim)"
        )
    }

    suspend fun setDefaultRadius(radiusMeters: Int) {
        context.wcBulDataStore.edit { it[Keys.DEFAULT_RADIUS] = radiusMeters }
    }

    suspend fun setDistanceUnit(unit: DistanceUnit) {
        context.wcBulDataStore.edit { it[Keys.DISTANCE_UNIT] = unit.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.wcBulDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLastLocation(lat: Double, lon: Double, label: String) {
        context.wcBulDataStore.edit {
            it[Keys.LAST_LAT] = lat
            it[Keys.LAST_LON] = lon
            it[Keys.LAST_PLACE_LABEL] = label
        }
    }
}
