package com.gaya.lscnative.data

import app.kit.theme.ThemeMode
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(private val settingsStore: SettingsStore) : SettingsRepository {

    override val themeMode: Flow<ThemeMode> = settingsStore.themeMode()

    override val dynamicColor: Flow<Boolean> = settingsStore.dynamicColor()

    override suspend fun setThemeMode(mode: ThemeMode) = settingsStore.setThemeMode(mode)

    override suspend fun setDynamicColor(enabled: Boolean) = settingsStore.setDynamicColor(enabled)
}
