package com.gaya.lscnative.data

import app.kit.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThemeModeStoreTest {
    @Test
    fun readsValuesStoredBeforeKit() {
        assertEquals(ThemeMode.System, SettingsStore.themeModeFrom("SYSTEM"))
        assertEquals(ThemeMode.Light, SettingsStore.themeModeFrom("LIGHT"))
        assertEquals(ThemeMode.Dark, SettingsStore.themeModeFrom("DARK"))
    }

    @Test
    fun readsKitValues() {
        assertEquals(ThemeMode.Dark, SettingsStore.themeModeFrom("Dark"))
    }

    @Test
    fun rejectsUnknownValues() {
        assertNull(SettingsStore.themeModeFrom("AMOLED"))
    }
}
