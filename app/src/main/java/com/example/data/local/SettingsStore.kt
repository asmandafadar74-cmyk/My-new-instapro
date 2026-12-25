package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "instasave_settings"
)

data class AppSettings(
    val highestQuality: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val showCaptionsInFeed: Boolean = true
)

class SettingsStore(private val context: Context) {

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            highestQuality = prefs[KEY_HIGHEST_QUALITY] ?: true,
            wifiOnlyDownloads = prefs[KEY_WIFI_ONLY] ?: false,
            notificationsEnabled = prefs[KEY_NOTIFICATIONS] ?: true,
            showCaptionsInFeed = prefs[KEY_SHOW_CAPTIONS] ?: true
        )
    }

    suspend fun setHighestQuality(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_HIGHEST_QUALITY] = enabled }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_WIFI_ONLY] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_NOTIFICATIONS] = enabled }
    }

    suspend fun setShowCaptionsInFeed(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_SHOW_CAPTIONS] = enabled }
    }

    companion object {
        private val KEY_HIGHEST_QUALITY = booleanPreferencesKey("highest_quality")
        private val KEY_WIFI_ONLY = booleanPreferencesKey("wifi_only_downloads")
        private val KEY_NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        private val KEY_SHOW_CAPTIONS = booleanPreferencesKey("show_captions_in_feed")
    }
}
