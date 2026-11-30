package com.gaya.lscnative.ui.mocks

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gaya.lscnative.R
import com.gaya.lscnative.data.ThemeMode
import com.gaya.lscnative.data.ThemeMode as AppThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MockSettingsScreen() {
    var themeMode by rememberSaveable { mutableStateOf(AppThemeMode.SYSTEM) }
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.settings_appearance_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                val options = listOf(
                    AppThemeMode.SYSTEM to R.string.theme_system,
                    AppThemeMode.LIGHT to R.string.theme_light,
                    AppThemeMode.DARK to R.string.theme_dark,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    options.forEachIndexed { index, (mode, labelRes) ->
                        ToggleButton(
                            checked = themeMode == mode,
                            onCheckedChange = { themeMode = mode },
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
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    SegmentedListItem(
                        checked = dynamicColor,
                        onCheckedChange = { dynamicColor = it },
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                        supportingContent = {
                            Text(stringResource(R.string.settings_dynamic_color_desc))
                        },
                        trailingContent = {
                            Switch(checked = dynamicColor, onCheckedChange = null)
                        },
                    ) {
                        Text(stringResource(R.string.settings_dynamic_color_label))
                    }
                }
            }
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
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                Text(
                    text = stringResource(R.string.settings_permissions_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                SegmentedListItem(
                    onClick = {},
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
                    supportingContent = {
                        Text(stringResource(R.string.permission_internet_why))
                    },
                ) {
                    Text(stringResource(R.string.permission_internet_label))
                }
                SegmentedListItem(
                    onClick = {},
                    shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
                    supportingContent = {
                        Text(stringResource(R.string.permission_multicast_why))
                    },
                ) {
                    Text(stringResource(R.string.permission_multicast_label))
                }
            }
        }
    }
}

@Preview(name = "Settings light", widthDp = 412, heightDp = 892)
@Composable
private fun MockSettingsLight() {
    MockPreviewTheme(mode = ThemeMode.LIGHT) { MockSettingsScreen() }
}

@Preview(name = "Settings dark", widthDp = 412, heightDp = 892)
@Composable
private fun MockSettingsDark() {
    MockPreviewTheme(mode = ThemeMode.DARK) { MockSettingsScreen() }
}
