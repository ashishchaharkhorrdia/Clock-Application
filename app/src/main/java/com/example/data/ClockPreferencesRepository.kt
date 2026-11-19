package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BorderLightMode
import com.example.model.ClockFaceType
import com.example.model.ClockPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rgb_desk_clock_prefs")

class ClockPreferencesRepository(private val context: Context) {

    private object Keys {
        val BORDER_LIGHT_MODE = stringPreferencesKey("border_light_mode")
        val CLOCK_FACE_TYPE = stringPreferencesKey("clock_face_type")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val BRIGHTNESS = floatPreferencesKey("master_brightness")
    }

    val preferencesFlow: Flow<ClockPreferences> = context.dataStore.data.map { prefs ->
        val borderMode = prefs[Keys.BORDER_LIGHT_MODE]?.let {
            runCatching { BorderLightMode.valueOf(it) }.getOrNull()
        } ?: BorderLightMode.RGB

        val faceType = prefs[Keys.CLOCK_FACE_TYPE]?.let {
            runCatching { ClockFaceType.valueOf(it) }.getOrNull()
        } ?: ClockFaceType.NUMERICAL

        ClockPreferences(
            borderLightMode = borderMode,
            clockFaceType = faceType,
            use24HourFormat = prefs[Keys.USE_24_HOUR] ?: false,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: false,
            brightness = (prefs[Keys.BRIGHTNESS] ?: 1.0f).coerceIn(0.10f, 1.0f)
        )
    }

    suspend fun setBorderLightMode(borderMode: BorderLightMode) {
        context.dataStore.edit {
            it[Keys.BORDER_LIGHT_MODE] = borderMode.name
        }
    }

    suspend fun setClockFaceType(faceType: ClockFaceType) {
        context.dataStore.edit {
            it[Keys.CLOCK_FACE_TYPE] = faceType.name
        }
    }

    suspend fun setUse24HourFormat(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.USE_24_HOUR] = enabled
        }
    }

    suspend fun setShowSeconds(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.SHOW_SECONDS] = enabled
        }
    }

    suspend fun setBrightness(value: Float) {
        context.dataStore.edit {
            it[Keys.BRIGHTNESS] = value.coerceIn(0.10f, 1.0f)
        }
    }
}
