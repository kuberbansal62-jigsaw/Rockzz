package com.rockzz.music.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) {
    private object Keys {
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_json")
    }

    val recentSearches: Flow<List<String>> = dataStore.data.map { prefs ->
        decode(prefs[Keys.RECENT_SEARCHES])
    }

    suspend fun addSearch(query: String) {
        dataStore.edit { prefs ->
            val updated = addRecentSearchEntry(decode(prefs[Keys.RECENT_SEARCHES]), query)
            prefs[Keys.RECENT_SEARCHES] = json.encodeToString(updated)
        }
    }

    suspend fun removeSearch(query: String) {
        dataStore.edit { prefs ->
            val updated = decode(prefs[Keys.RECENT_SEARCHES])
                .filterNot { it.equals(query.trim(), ignoreCase = true) }
            prefs[Keys.RECENT_SEARCHES] = json.encodeToString(updated)
        }
    }

    suspend fun clearAll() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    private fun decode(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }
}

internal fun addRecentSearchEntry(
    current: List<String>,
    query: String,
    maxItems: Int = 15
): List<String> {
    val trimmed = query.trim()
    if (trimmed.isBlank()) return current
    return (listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) })
        .take(maxItems)
}
