package com.rockzz.music.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rockzz.music.domain.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) {
    private object Keys {
        val LIKED_TRACKS = stringPreferencesKey("liked_tracks")
        val RECENT_TRACKS = stringPreferencesKey("recent_tracks")
    }

    val likedTracks: Flow<List<Track>> = dataStore.data.map { prefs ->
        decodeTracks(prefs[Keys.LIKED_TRACKS])
    }

    val recentTracks: Flow<List<Track>> = dataStore.data.map { prefs ->
        decodeTracks(prefs[Keys.RECENT_TRACKS])
    }

    suspend fun toggleLike(track: Track) {
        dataStore.edit { prefs ->
            val current = decodeTracks(prefs[Keys.LIKED_TRACKS]).toMutableList()
            val existingIdx = current.indexOfFirst { it.id == track.id }
            if (existingIdx >= 0) {
                current.removeAt(existingIdx)
            } else {
                current.add(0, track)
            }
            prefs[Keys.LIKED_TRACKS] = json.encodeToString(current)
        }
    }

    suspend fun addRecent(track: Track) {
        dataStore.edit { prefs ->
            val current = decodeTracks(prefs[Keys.RECENT_TRACKS]).toMutableList()
            current.removeAll { it.id == track.id }
            current.add(0, track)
            val trimmed = current.take(30)
            prefs[Keys.RECENT_TRACKS] = json.encodeToString(trimmed)
        }
    }

    private fun decodeTracks(raw: String?): List<Track> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<Track>>(raw) }.getOrDefault(emptyList())
    }
}
