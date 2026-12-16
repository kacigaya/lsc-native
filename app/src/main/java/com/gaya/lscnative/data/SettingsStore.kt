package com.gaya.lscnative.data

import app.kit.theme.ThemeMode
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val SETTINGS_STORE_NAME = "settings"

internal val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = SETTINGS_STORE_NAME)

class SettingsStore(private val dataStore: DataStore<Preferences>) {

    fun themeMode(): Flow<ThemeMode> = dataStore.data.map { prefs ->
        prefs[THEME_MODE_KEY]?.let(::themeModeFrom) ?: ThemeMode.System
    }

    fun dynamicColor(): Flow<Boolean> = dataStore.data.map { prefs -> prefs[DYNAMIC_COLOR_KEY] ?: false }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs -> prefs[THEME_MODE_KEY] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[DYNAMIC_COLOR_KEY] = enabled }
    }

    companion object {
        val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR_KEY = booleanPreferencesKey("dynamic_color")

        fun themeModeFrom(raw: String): ThemeMode? = ThemeMode.entries.firstOrNull { mode -> mode.name.equals(raw, ignoreCase = true) }
    }
}
