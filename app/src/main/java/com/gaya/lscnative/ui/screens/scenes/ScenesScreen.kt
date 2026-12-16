package com.gaya.lscnative.ui.screens.scenes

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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.Space
import app.kit.ui.StatusMessage
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.Schedule
import com.gaya.lscnative.core.model.WeekDay
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.KnownDpRanges
import com.gaya.lscnative.ui.components.formatMinuteOfDay
import com.gaya.lscnative.ui.components.weekdayShortLabel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScenesScreen(
    viewModel: ScenesViewModel,
    onCreateScene: () -> Unit,
    onEditScene: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    CollectSnackbarMessages(snackbarHostState, viewModel.uiMessages)

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.nav_scenes)) })
        },
        floatingActionButton = {
            MediumFloatingActionButton(onClick = onCreateScene) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.scene_create),
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.scenes.isEmpty()) {
            StatusMessage(
                title = stringResource(R.string.scenes_empty_title),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                body = stringResource(R.string.scenes_empty_body),
                actionLabel = stringResource(R.string.scene_create),
                onAction = onCreateScene,
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = Space.ScreenMargin,
                    end = Space.ScreenMargin,
                    top = Space.S8,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(Space.S12),
            ) {
                items(state.scenes, key = { scene -> scene.id }) { scene ->
                    SceneCard(
                        scene = scene,
                        deviceNames = state.deviceNames,
                        onClick = { onEditScene(scene.id) },
                        onPlay = { viewModel.runScene(scene) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SceneCard(
    scene: Scene,
    deviceNames: Map<String, String>,
    onClick: () -> Unit,
    onPlay: () -> Unit,
) {
    ElevatedCard(
        onClick = onClick,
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
                Spacer(Modifier.height(6.dp))
                IconLine(
                    icon = Icons.Filled.DateRange,
                    text = scheduleSummary(scene.schedule),
                )
                IconLine(
                    icon = Icons.Filled.PlayArrow,
                    text = actionSummary(scene, deviceNames),
                )
            }
            Spacer(Modifier.width(Space.S12))
            FilledIconButton(
                onClick = onPlay,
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

@Composable
private fun IconLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.height(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun scheduleSummary(schedule: Schedule?): String {
    if (schedule == null) return stringResource(R.string.schedule_manual)
    val time = formatMinuteOfDay(schedule.minuteOfDay)
    if (schedule.days.isEmpty()) return stringResource(R.string.schedule_daily, time)
    val days = WeekDay.entries
        .filter { day -> day in schedule.days }
        .joinToString { day -> weekdayShortLabel(day) }
    return stringResource(R.string.schedule_days_time, days, time)
}

@Composable
private fun actionSummary(scene: Scene, deviceNames: Map<String, String>): String {
    val first = scene.actions.firstOrNull()
        ?: return stringResource(R.string.scene_action_none)
    val deviceName = deviceNames[first.deviceId] ?: stringResource(R.string.scene_unknown_device)
    val valueLabel = when (val value = first.value) {
        is DpValue.Bool -> stringResource(if (value.value) R.string.state_on else R.string.state_off)
        is DpValue.Integer -> if (first.dpId in KnownDpRanges.brightnessDpIds) {
            val span = KnownDpRanges.BRIGHTNESS_MAX - KnownDpRanges.BRIGHTNESS_MIN
            val fraction = (
                (value.value - KnownDpRanges.BRIGHTNESS_MIN).coerceAtLeast(0).toFloat() / span
                ).coerceIn(0f, 1f)
            stringResource(R.string.scene_action_brightness, (fraction * 100).roundToInt())
        } else {
            stringResource(R.string.scene_action_number, value.value)
        }
        else -> stringResource(R.string.scene_action_adjusted)
    }
    val remaining = scene.actions.size - 1
    val base = "$deviceName $valueLabel"
    return if (remaining > 0) {
        "$base · " + pluralStringResource(R.plurals.scene_action_more, remaining, remaining)
    } else {
        base
    }
}
