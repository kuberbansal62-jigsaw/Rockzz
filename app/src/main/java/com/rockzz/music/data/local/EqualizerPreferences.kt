package com.rockzz.music.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class SavedEqualizerSettings(
    val isEnabled: Boolean = false,
    val selectedPresetIndex: Int = 0,
    val bandLevelsMb: List<Int> = emptyList(),
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0
)

@Singleton
class EqualizerPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) {
    private object Keys {
        val ENABLED = booleanPreferencesKey("eq_enabled")
        val PRESET_INDEX = intPreferencesKey("eq_preset_index")
        val BAND_LEVELS = stringPreferencesKey("eq_band_levels")
        val BASS_BOOST = intPreferencesKey("eq_bass_boost")
        val VIRTUALIZER = intPreferencesKey("eq_virtualizer")
    }

    suspend fun load(): SavedEqualizerSettings {
        val prefs = dataStore.data.first()
        val rawBands = prefs[Keys.BAND_LEVELS]
        val bands = if (!rawBands.isNullOrBlank()) {
            runCatching { json.decodeFromString<List<Int>>(rawBands) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        return SavedEqualizerSettings(
            isEnabled = prefs[Keys.ENABLED] ?: false,
            selectedPresetIndex = prefs[Keys.PRESET_INDEX] ?: 0,
            bandLevelsMb = bands,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 0
        )
    }

    suspend fun save(settings: SavedEqualizerSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.ENABLED] = settings.isEnabled
            prefs[Keys.PRESET_INDEX] = settings.selectedPresetIndex
            prefs[Keys.BAND_LEVELS] = json.encodeToString(settings.bandLevelsMb)
            prefs[Keys.BASS_BOOST] = settings.bassBoostStrength
            prefs[Keys.VIRTUALIZER] = settings.virtualizerStrength
        }
    }
}
