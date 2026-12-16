package com.gaya.lscnative.ui.mocks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.Schedule
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.WeekDay
import app.kit.theme.Space
import app.kit.theme.ThemeMode
import com.gaya.lscnative.ui.components.formatMinuteOfDay
import com.gaya.lscnative.ui.components.weekdayShortLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MockScenesScreen() {
    var tab by rememberSaveable { mutableStateOf(1) }
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_scenes)) }) },
        bottomBar = { MockBottomNav(selected = tab, onSelect = { tab = it }) },
        floatingActionButton = {
            MediumFloatingActionButton(onClick = {}) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.scene_create),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = Space.ScreenMargin, vertical = Space.S16),
            verticalArrangement = Arrangement.spacedBy(Space.S12),
        ) {
            items(MockScenes, key = { scene -> scene.id }) { scene ->
                MockAutomationCard(scene = scene)
            }
        }
    }
}

@Composable
private fun MockAutomationCard(scene: Scene) {
    ElevatedCard(
        onClick = {},
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
    ) {
        Row(
            modifier = Modifier.padding(Space.S16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scene.name,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Space.S4))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = null,
                        modifier = Modifier.height(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = mockStarterText(scene.schedule),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.height(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = mockActionText(scene),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(Space.S12))
            FilledIconButton(
                onClick = {},
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.cd_run_scene),
                )
            }
        }
    }
}

private fun mockStarterText(schedule: Schedule?): String {
    if (schedule == null) return "Started manually"
    val time = formatMinuteOfDay(schedule.minuteOfDay)
    if (schedule.days.isEmpty()) return "At $time every day"
    val days = WeekDay.entries
        .filter { day -> day in schedule.days }
        .joinToString { day -> weekdayShortLabel(day) }
    return "At $time on $days"
}

private fun mockActionText(scene: Scene): String {
    val first = scene.actions.firstOrNull() ?: return "No actions"
    val device = MockDevices.firstOrNull { it.id == first.deviceId }
    val deviceName = device?.name ?: "Device"
    val valueLabel = when (val value = first.value) {
        is DpValue.Bool -> if (value.value) "on" else "off"
        is DpValue.Integer -> "at ${(value.value / 10)}%"
        else -> "adjusted"
    }
    val remaining = scene.actions.size - 1
    val base = "$deviceName $valueLabel"
    return if (remaining > 0) "$base · $remaining more action" else base
}

@Preview(name = "Scenes light", widthDp = 412, heightDp = 892)
@Composable
private fun MockScenesLight() {
    MockPreviewTheme(mode = ThemeMode.Light) { MockScenesScreen() }
}

@Preview(name = "Scenes dark", widthDp = 412, heightDp = 892)
@Composable
private fun MockScenesDark() {
    MockPreviewTheme(mode = ThemeMode.Dark) { MockScenesScreen() }
}
