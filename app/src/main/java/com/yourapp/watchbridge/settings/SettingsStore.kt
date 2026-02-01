package com.yourapp.watchbridge.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore(name = "watchbridge_settings")

object Keys {
    val SERVER_BASE_URL = stringPreferencesKey("server_base_url")
    val SERVER_API_KEY = stringPreferencesKey("server_api_key")
    val HA_BASE_URL = stringPreferencesKey("ha_base_url")
    val HA_TOKEN = stringPreferencesKey("ha_token")
}

class SettingsStore(private val context: Context) {
    suspend fun set(serverBaseUrl: String, serverApiKey: String, haBaseUrl: String, haToken: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SERVER_BASE_URL] = serverBaseUrl.trim()
            prefs[Keys.SERVER_API_KEY] = serverApiKey.trim()
            prefs[Keys.HA_BASE_URL] = haBaseUrl.trim()
            prefs[Keys.HA_TOKEN] = haToken.trim()
        }
    }

    suspend fun get(): Settings {
        val prefs = context.dataStore.data.first()
        return Settings(
            serverBaseUrl = prefs[Keys.SERVER_BASE_URL] ?: "",
            serverApiKey = prefs[Keys.SERVER_API_KEY] ?: "",
            haBaseUrl = prefs[Keys.HA_BASE_URL] ?: "",
            haToken = prefs[Keys.HA_TOKEN] ?: ""
        )
    }
}

data class Settings(
    val serverBaseUrl: String,
    val serverApiKey: String,
    val haBaseUrl: String,
    val haToken: String
)
