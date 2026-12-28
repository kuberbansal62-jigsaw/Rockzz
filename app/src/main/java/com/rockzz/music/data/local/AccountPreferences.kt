package com.rockzz.music.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rockzz.music.domain.model.YouTubeAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) {
    private object Keys {
        val ACCOUNT_JSON = stringPreferencesKey("yt_account_json")
    }

    val account: Flow<YouTubeAccount> = dataStore.data.map { prefs ->
        decode(prefs[Keys.ACCOUNT_JSON])
    }

    suspend fun getAccount(): YouTubeAccount = account.first()

    suspend fun saveAccount(account: YouTubeAccount) {
        dataStore.edit { prefs ->
            prefs[Keys.ACCOUNT_JSON] = json.encodeToString(account)
        }
    }

    suspend fun clearAccount() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.ACCOUNT_JSON)
        }
    }

    private fun decode(raw: String?): YouTubeAccount {
        if (raw.isNullOrBlank()) return YouTubeAccount()
        return runCatching { json.decodeFromString<YouTubeAccount>(raw) }
            .getOrDefault(YouTubeAccount())
    }
}
