package com.gaya.lscnative.ui.screens.settings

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.Space
import app.kit.theme.ThemeMode
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow
import app.kit.ui.ThemePicker
import com.gaya.lscnative.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.settings_title)) })
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.ScreenMargin, vertical = Space.S16),
            verticalArrangement = Arrangement.spacedBy(Space.S24),
        ) {
            AppearanceSection(
                themeMode = themeMode,
                dynamicColor = dynamicColor,
                onThemeMode = viewModel::setThemeMode,
                onDynamicColor = viewModel::setDynamicColor,
            )
            AboutSection()
            PrivacySection()
            PermissionsSection()
        }
    }
}

@Composable
private fun AppearanceSection(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
) {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    SettingsGroup(title = stringResource(R.string.settings_appearance_title)) {
        ThemePicker(
            themeMode = themeMode,
            onThemeModeChange = onThemeMode,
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
                if (dynamicSupported) {
                    R.string.settings_dynamic_color_desc
                } else {
                    R.string.settings_dynamic_color_support
                },
            ),
            index = 1,
            count = 2,
            enabled = dynamicSupported,
            checked = dynamicColor,
            onCheckedChange = onDynamicColor,
        )
    }
}

@Composable
private fun AboutSection() {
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
}

@Composable
private fun PrivacySection() {
    SettingsGroup(title = stringResource(R.string.settings_privacy_title)) {
        SettingsRow(
            title = stringResource(R.string.settings_privacy_local_label),
            summary = stringResource(R.string.settings_privacy_body),
        )
    }
}

@Composable
private fun PermissionsSection() {
    SettingsGroup(title = stringResource(R.string.settings_permissions_title)) {
        PermissionRow(
            label = R.string.permission_internet_label,
            name = R.string.permission_internet_name,
            why = R.string.permission_internet_why,
            index = 0,
        )
        PermissionRow(
            label = R.string.permission_multicast_label,
            name = R.string.permission_multicast_name,
            why = R.string.permission_multicast_why,
            index = 1,
        )
    }
}

@Composable
private fun PermissionRow(label: Int, name: Int, why: Int, index: Int) {
    SettingsRow(
        title = stringResource(label),
        summary = "${stringResource(name)}\n${stringResource(why)}",
        index = index,
        count = 2,
    )
}
