package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.VehicleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vietdrive_prefs")

data class UserSettings(
    val vehicle: VehicleType = VehicleType.MOTORBIKE,
    val isUrban: Boolean = true,
    val isDualRoad: Boolean = false,
    val toleranceKmh: Int = 3,
    val voiceEnabled: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val VEHICLE = stringPreferencesKey("vehicle_type")
        val IS_URBAN = booleanPreferencesKey("is_urban")
        val IS_DUAL_ROAD = booleanPreferencesKey("is_dual_road")
        val TOLERANCE = intPreferencesKey("tolerance_kmh")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            vehicle = VehicleType.fromId(prefs[Keys.VEHICLE]),
            isUrban = prefs[Keys.IS_URBAN] ?: true,
            isDualRoad = prefs[Keys.IS_DUAL_ROAD] ?: false,
            toleranceKmh = (prefs[Keys.TOLERANCE] ?: 3).coerceIn(0, 10),
            voiceEnabled = prefs[Keys.VOICE_ENABLED] ?: true
        )
    }

    suspend fun setVehicle(vehicle: VehicleType) {
        context.dataStore.edit { it[Keys.VEHICLE] = vehicle.id }
    }

    suspend fun setUrban(isUrban: Boolean) {
        context.dataStore.edit { it[Keys.IS_URBAN] = isUrban }
    }

    suspend fun setDualRoad(isDual: Boolean) {
        context.dataStore.edit { it[Keys.IS_DUAL_ROAD] = isDual }
    }

    suspend fun setTolerance(tolerance: Int) {
        context.dataStore.edit { it[Keys.TOLERANCE] = tolerance.coerceIn(0, 10) }
    }

    suspend fun setVoiceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOICE_ENABLED] = enabled }
    }
}
