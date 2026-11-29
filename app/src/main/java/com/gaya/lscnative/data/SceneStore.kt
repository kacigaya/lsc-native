package com.gaya.lscnative.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.gaya.lscnative.core.model.Scene
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SceneStore(private val dataStore: DataStore<Preferences>) {

    fun scenes(): Flow<List<Scene>> = dataStore.data.map { prefs ->
        prefs[SCENES_JSON_KEY]?.let { decodeScenesOrNull(it) ?: return@map emptyList() } ?: emptyList()
    }

    suspend fun saveScenes(scenes: List<Scene>) {
        dataStore.edit { prefs -> prefs[SCENES_JSON_KEY] = encodeScenes(scenes) }
    }

    suspend fun mutateScenes(transform: (List<Scene>) -> List<Scene>): List<Scene> {
        var updated: List<Scene> = emptyList()
        dataStore.edit { prefs ->
            val current = prefs[SCENES_JSON_KEY]?.let(::decodeScenes) ?: emptyList()
            updated = transform(current)
            prefs[SCENES_JSON_KEY] = encodeScenes(updated)
        }
        return updated
    }

    companion object {
        val SCENES_JSON_KEY = stringPreferencesKey("scenes_json")
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        fun encodeScenes(scenes: List<Scene>): String = json.encodeToString(scenes)

        fun decodeScenes(raw: String): List<Scene> = json.decodeFromString(raw)

        fun decodeScenesOrNull(raw: String): List<Scene>? =
            runCatching { decodeScenes(raw) }.getOrNull()
    }
}
