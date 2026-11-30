package com.gaya.lscnative.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gaya.lscnative.R
import com.gaya.lscnative.data.ThemeMode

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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSection(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
) {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.settings_appearance_title),
            style = MaterialTheme.typography.titleMedium,
        )
        val options = listOf(
            ThemeMode.SYSTEM to R.string.theme_system,
            ThemeMode.LIGHT to R.string.theme_light,
            ThemeMode.DARK to R.string.theme_dark,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            options.forEachIndexed { index, (mode, labelRes) ->
                ToggleButton(
                    checked = themeMode == mode,
                    onCheckedChange = { onThemeMode(mode) },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { role = Role.RadioButton },
                ) {
                    Text(stringResource(labelRes))
                }
            }
        }
        SegmentedListItem(
            checked = dynamicColor,
            onCheckedChange = onDynamicColor,
            enabled = dynamicSupported,
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            supportingContent = {
                Text(
                    text = stringResource(
                        if (dynamicSupported) {
                            R.string.settings_dynamic_color_desc
                        } else {
                            R.string.settings_dynamic_color_support
                        },
                    ),
                )
            },
            trailingContent = {
                Switch(checked = dynamicColor, onCheckedChange = null, enabled = dynamicSupported)
            },
        ) {
            Text(stringResource(R.string.settings_dynamic_color_label))
        }
    }
}

@Composable
private fun AboutSection() {
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        Text(
            text = stringResource(R.string.settings_about_title),
            style = MaterialTheme.typography.titleMedium,
        )
        SegmentedListItem(
            onClick = {},
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
            trailingContent = { Text(stringResource(R.string.app_name)) },
        ) {
            Text(stringResource(R.string.settings_app_name_label))
        }
        SegmentedListItem(
            onClick = {},
            shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
            trailingContent = { Text(stringResource(R.string.settings_version_value)) },
        ) {
            Text(stringResource(R.string.settings_version_label))
        }
    }
}

@Composable
private fun PrivacySection() {
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        Text(
            text = stringResource(R.string.settings_privacy_title),
            style = MaterialTheme.typography.titleMedium,
        )
        SegmentedListItem(
            onClick = {},
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        ) {
            Text(
                text = stringResource(R.string.settings_privacy_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PermissionsSection() {
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        Text(
            text = stringResource(R.string.settings_permissions_title),
            style = MaterialTheme.typography.titleMedium,
        )
        SegmentedListItem(
            onClick = {},
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
            supportingContent = {
                Column {
                    Text(
                        text = stringResource(R.string.permission_internet_name),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = stringResource(R.string.permission_internet_why),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
        ) {
            Text(stringResource(R.string.permission_internet_label))
        }
        SegmentedListItem(
            onClick = {},
            shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
            supportingContent = {
                Column {
                    Text(
                        text = stringResource(R.string.permission_multicast_name),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = stringResource(R.string.permission_multicast_why),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
        ) {
            Text(stringResource(R.string.permission_multicast_label))
        }
    }
}
