package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeMode
import com.example.model.VehicleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vietdrive_prefs")

data class UserSettings(
    val vehicle: VehicleType = VehicleType.MOTORBIKE,
    val isUrban: Boolean = true,
    val isDualRoad: Boolean = false,
    val toleranceKmh: Int = 3,
    val voiceEnabled: Boolean = true,
    val beepEnabled: Boolean = true,
    val warnNearLimitEnabled: Boolean = true,
    val voiceRate: Float = 1.05f,
    val voiceVolume: Float = 1.0f,
    val selectedVoiceName: String = "",
    val themeMode: AppThemeMode = AppThemeMode.DEFAULT
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val VEHICLE = stringPreferencesKey("vehicle_type")
        val IS_URBAN = booleanPreferencesKey("is_urban")
        val IS_DUAL_ROAD = booleanPreferencesKey("is_dual_road")
        val TOLERANCE = intPreferencesKey("tolerance_kmh")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val BEEP_ENABLED = booleanPreferencesKey("beep_enabled")
        val WARN_NEAR_LIMIT = booleanPreferencesKey("warn_near_limit")
        val VOICE_RATE = floatPreferencesKey("voice_rate")
        val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        val SELECTED_VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            vehicle = VehicleType.fromId(prefs[Keys.VEHICLE]),
            isUrban = prefs[Keys.IS_URBAN] ?: true,
            isDualRoad = prefs[Keys.IS_DUAL_ROAD] ?: false,
            toleranceKmh = (prefs[Keys.TOLERANCE] ?: 3).coerceIn(0, 10),
            voiceEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
            beepEnabled = prefs[Keys.BEEP_ENABLED] ?: true,
            warnNearLimitEnabled = prefs[Keys.WARN_NEAR_LIMIT] ?: true,
            voiceRate = (prefs[Keys.VOICE_RATE] ?: 1.05f).coerceIn(0.75f, 1.5f),
            voiceVolume = (prefs[Keys.VOICE_VOLUME] ?: 1.0f).coerceIn(0.3f, 1.0f),
            selectedVoiceName = prefs[Keys.SELECTED_VOICE_NAME] ?: "",
            themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE])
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

    suspend fun setBeepEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BEEP_ENABLED] = enabled }
    }

    suspend fun setWarnNearLimitEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WARN_NEAR_LIMIT] = enabled }
    }

    suspend fun setVoiceRate(rate: Float) {
        context.dataStore.edit { it[Keys.VOICE_RATE] = rate.coerceIn(0.75f, 1.5f) }
    }

    suspend fun setVoiceVolume(volume: Float) {
        context.dataStore.edit { it[Keys.VOICE_VOLUME] = volume.coerceIn(0.3f, 1.0f) }
    }

    suspend fun setSelectedVoiceName(name: String) {
        context.dataStore.edit { it[Keys.SELECTED_VOICE_NAME] = name }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }
}
