package com.gaya.lscnative.ui.mocks

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import app.kit.theme.Space
import app.kit.theme.ThemeMode
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow
import app.kit.ui.ThemePicker
import com.gaya.lscnative.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MockSettingsScreen() {
    var themeMode by rememberSaveable { mutableStateOf(ThemeMode.System) }
    var dynamicColor by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(2) }
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
        bottomBar = { MockBottomNav(selected = tab, onSelect = { tab = it }) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.ScreenMargin, vertical = Space.S16),
            verticalArrangement = Arrangement.spacedBy(Space.S24),
        ) {
            SettingsGroup(title = stringResource(R.string.settings_appearance_title)) {
                ThemePicker(
                    themeMode = themeMode,
                    onThemeModeChange = { themeMode = it },
                    title = stringResource(R.string.settings_theme_label),
                    label = { mode ->
                        stringResource(
                            when (mode) {
                                ThemeMode.System -> R.string.theme_system
                                ThemeMode.Light -> R.string.theme_light
                                ThemeMode.Dark -> R.string.theme_dark
                            },
                        )
                    },
                    index = 0,
                    count = 2,
                )
                SettingsRow(
                    title = stringResource(R.string.settings_dynamic_color_label),
                    summary = stringResource(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            R.string.settings_dynamic_color_desc
                        } else {
                            R.string.settings_dynamic_color_support
                        },
                    ),
                    index = 1,
                    count = 2,
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    checked = dynamicColor,
                    onCheckedChange = { dynamicColor = it },
                )
            }
            SettingsGroup(title = stringResource(R.string.settings_about_title)) {
                SettingsRow(
                    title = stringResource(R.string.settings_app_name_label),
                    index = 0,
                    count = 2,
                    trailing = { Text(stringResource(R.string.app_name)) },
                )
                SettingsRow(
                    title = stringResource(R.string.settings_version_label),
                    index = 1,
                    count = 2,
                    trailing = { Text(stringResource(R.string.settings_version_value)) },
                )
            }
            SettingsGroup(title = stringResource(R.string.settings_privacy_title)) {
                SettingsRow(
                    title = stringResource(R.string.settings_privacy_local_label),
                    summary = stringResource(R.string.settings_privacy_body),
                )
            }
            SettingsGroup(title = stringResource(R.string.settings_permissions_title)) {
                MockPermissionRow(
                    label = R.string.permission_internet_label,
                    name = R.string.permission_internet_name,
                    why = R.string.permission_internet_why,
                    index = 0,
                )
                MockPermissionRow(
                    label = R.string.permission_multicast_label,
                    name = R.string.permission_multicast_name,
                    why = R.string.permission_multicast_why,
                    index = 1,
                )
            }
        }
    }
}

@Composable
private fun MockPermissionRow(label: Int, name: Int, why: Int, index: Int) {
    SettingsRow(
        title = stringResource(label),
        summary = "${stringResource(name)}\n${stringResource(why)}",
        index = index,
        count = 2,
    )
}

@Preview(name = "Settings light", widthDp = 412, heightDp = 892)
@Composable
private fun MockSettingsLight() {
    MockPreviewTheme(mode = ThemeMode.Light) { MockSettingsScreen() }
}

@Preview(name = "Settings dark", widthDp = 412, heightDp = 892)
@Composable
private fun MockSettingsDark() {
    MockPreviewTheme(mode = ThemeMode.Dark) { MockSettingsScreen() }
}
