package com.gaya.lscnative

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import app.kit.theme.ThemeMode
import app.kit.theme.setAppNightMode
import com.gaya.lscnative.di.AppGraph
import com.gaya.lscnative.ui.navigation.LscNavHost
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private val LIGHT_SCRIM = Color.argb(0xe6, 0xff, 0xff, 0xff)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = AppGraph.get(applicationContext).settingsRepository
        applyTheme(runBlocking { settings.themeMode.first() })
        lifecycleScope.launch {
            settings.themeMode.collect { mode -> applyTheme(mode) }
        }
        setContent {
            LscNavHost()
        }
    }

    private fun applyTheme(mode: ThemeMode) {
        applySystemBars(mode)
        setAppNightMode(this, mode)
    }

    private fun applySystemBars(mode: ThemeMode) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark(mode) },
            navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { isDark(mode) },
        )
    }

    private fun isDark(mode: ThemeMode): Boolean = when (mode) {
        ThemeMode.System -> resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
}
