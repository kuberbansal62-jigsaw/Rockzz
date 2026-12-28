package com.rockzz.music.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rockzz.music.domain.model.OfflineTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflinePreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) {
    private object Keys {
        val OFFLINE_TRACKS = stringPreferencesKey("offline_tracks_json")
        val MAX_STORAGE_MB = intPreferencesKey("offline_max_storage_mb")
        val MAX_CACHE_MB = intPreferencesKey("smart_cache_max_mb")
    }

    val offlineTracks: Flow<List<OfflineTrack>> = dataStore.data.map { prefs ->
        decodeTracks(prefs[Keys.OFFLINE_TRACKS])
    }

    val maxStorageMb: Flow<Int> = dataStore.data.map { prefs ->
        (prefs[Keys.MAX_STORAGE_MB] ?: DEFAULT_MAX_STORAGE_MB).coerceIn(250, 4096)
    }

    val maxCacheMb: Flow<Int> = dataStore.data.map { prefs ->
        (prefs[Keys.MAX_CACHE_MB] ?: DEFAULT_MAX_CACHE_MB).coerceIn(100, 2048)
    }

    suspend fun getOfflineTracks(): List<OfflineTrack> = offlineTracks.first()

    suspend fun getMaxStorageMb(): Int = maxStorageMb.first()

    suspend fun getMaxCacheMb(): Int = maxCacheMb.first()

    suspend fun upsertOfflineTrack(entry: OfflineTrack) {
        dataStore.edit { prefs ->
            val list = decodeTracks(prefs[Keys.OFFLINE_TRACKS]).toMutableList()
            list.removeAll { it.track.id == entry.track.id }
            list.add(0, entry)
            prefs[Keys.OFFLINE_TRACKS] = json.encodeToString(list)
        }
    }

    suspend fun removeOfflineTrack(videoId: String) {
        dataStore.edit { prefs ->
            val list = decodeTracks(prefs[Keys.OFFLINE_TRACKS]).toMutableList()
            list.removeAll { it.track.id == videoId }
            prefs[Keys.OFFLINE_TRACKS] = json.encodeToString(list)
        }
    }

    suspend fun clearOfflineTracks() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.OFFLINE_TRACKS)
        }
    }

    suspend fun setMaxStorageMb(mb: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.MAX_STORAGE_MB] = mb.coerceIn(250, 4096)
        }
    }

    suspend fun setMaxCacheMb(mb: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.MAX_CACHE_MB] = mb.coerceIn(100, 2048)
        }
    }

    private fun decodeTracks(raw: String?): List<OfflineTrack> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<OfflineTrack>>(raw) }.getOrDefault(emptyList())
    }

    companion object {
        const val DEFAULT_MAX_STORAGE_MB = 1024
        const val DEFAULT_MAX_CACHE_MB = 512
    }
}
