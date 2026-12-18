package com.gaya.lscnative.ui.screens.settings

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.Space
import app.kit.theme.ThemeMode
import app.kit.ui.IconTile
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow
import app.kit.ui.ThemePicker
import com.gaya.lscnative.R
import com.gaya.lscnative.ui.components.ShapeTile

private class Permission(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    @StringRes val why: Int,
    @StringRes val name: Int,
)

private val permissions = listOf(
    Permission(R.drawable.ic_lan, R.string.permission_internet_label, R.string.permission_internet_why, R.string.permission_internet_name),
    Permission(R.drawable.ic_podcasts, R.string.permission_multicast_label, R.string.permission_multicast_why, R.string.permission_multicast_name),
    Permission(R.drawable.ic_restart_alt, R.string.permission_boot_label, R.string.permission_boot_why, R.string.permission_boot_name),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.ScreenMargin, vertical = Space.S8),
            verticalArrangement = Arrangement.spacedBy(Space.S24),
        ) {
            AppearanceSection(
                themeMode = themeMode,
                dynamicColor = dynamicColor,
                onThemeMode = viewModel::setThemeMode,
                onDynamicColor = viewModel::setDynamicColor,
            )
            PrivacySection()
            PermissionsSection()
            AboutSection()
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
            icon = { mode ->
                painterResource(
                    when (mode) {
                        ThemeMode.System -> R.drawable.ic_brightness_auto
                        ThemeMode.Light -> R.drawable.ic_light_mode
                        ThemeMode.Dark -> R.drawable.ic_dark_mode
                    },
                )
            },
            index = 0,
            count = 2,
        )
        SettingsRow(
            title = stringResource(R.string.settings_dynamic_color_label),
            summary = stringResource(
                if (dynamicSupported) R.string.settings_dynamic_color_desc else R.string.settings_dynamic_color_support,
            ),
            icon = painterResource(R.drawable.ic_palette),
            index = 1,
            count = 2,
            enabled = dynamicSupported,
            checked = dynamicColor,
            onCheckedChange = onDynamicColor,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PrivacySection() {
    SettingsGroup(title = stringResource(R.string.settings_privacy_title)) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(Space.S16 + Space.S4), horizontalArrangement = Arrangement.spacedBy(Space.S16)) {
                ShapeTile(MaterialShapes.Cookie9Sided, R.drawable.ic_shield_lock, MaterialTheme.colorScheme.primary, size = 48.dp)
                Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
                    Text(stringResource(R.string.settings_privacy_local_label), style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(stringResource(R.string.settings_privacy_body), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun PermissionsSection() {
    SettingsGroup(title = stringResource(R.string.settings_permissions_title)) {
        permissions.forEachIndexed { index, permission ->
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index, permissions.size),
                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                leadingContent = { IconTile(painterResource(permission.icon), Modifier.size(40.dp)) },
                supportingContent = {
                    Column {
                        Text(stringResource(permission.why))
                        Text(
                            stringResource(permission.name),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                },
            ) {
                Text(stringResource(permission.label), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun AboutSection() {
    SettingsGroup(title = stringResource(R.string.settings_about_title)) {
        SettingsRow(
            title = stringResource(R.string.app_name),
            summary = stringResource(R.string.settings_version_format, stringResource(R.string.settings_version_value)),
            icon = painterResource(R.drawable.ic_info),
        )
    }
}
