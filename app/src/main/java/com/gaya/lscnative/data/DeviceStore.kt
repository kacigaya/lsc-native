package com.gaya.lscnative.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gaya.lscnative.core.model.StoredDevice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val DEVICES_STORE_NAME = "devices"

internal val Context.deviceDataStore: DataStore<Preferences> by preferencesDataStore(name = DEVICES_STORE_NAME)

class DeviceStore(private val dataStore: DataStore<Preferences>) {

    fun devices(): Flow<List<StoredDevice>> = dataStore.data.map { prefs ->
        prefs[DEVICES_JSON_KEY]?.let { decodeDevicesOrNull(it) ?: return@map emptyList() } ?: emptyList()
    }

    suspend fun saveDevices(devices: List<StoredDevice>) {
        dataStore.edit { prefs -> prefs[DEVICES_JSON_KEY] = encodeDevices(devices) }
    }

    suspend fun mutateDevices(transform: (List<StoredDevice>) -> List<StoredDevice>): List<StoredDevice> {
        var updated: List<StoredDevice> = emptyList()
        dataStore.edit { prefs ->
            val current = prefs[DEVICES_JSON_KEY]?.let(::decodeDevices) ?: emptyList()
            updated = transform(current)
            prefs[DEVICES_JSON_KEY] = encodeDevices(updated)
        }
        return updated
    }

    companion object {
        val DEVICES_JSON_KEY = stringPreferencesKey("devices_json")
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        fun encodeDevices(devices: List<StoredDevice>): String = json.encodeToString(devices)

        fun decodeDevices(raw: String): List<StoredDevice> = json.decodeFromString(raw)

        fun decodeDevicesOrNull(raw: String): List<StoredDevice>? =
            runCatching { decodeDevices(raw) }.getOrNull()
    }
}
