package com.gaya.lscnative.data

import kotlinx.coroutines.flow.Flow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

interface SettingsRepository {
    val themeMode: Flow<ThemeMode>

    val dynamicColor: Flow<Boolean>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)
}
