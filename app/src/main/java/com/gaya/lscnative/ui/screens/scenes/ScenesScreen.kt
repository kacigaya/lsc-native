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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.Schedule
import com.gaya.lscnative.core.model.WeekDay
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.EmptyState
import com.gaya.lscnative.ui.components.formatMinuteOfDay
import com.gaya.lscnative.ui.components.weekdayShortLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScenesScreen(
    viewModel: ScenesViewModel,
    onCreateScene: () -> Unit,
    onEditScene: (String) -> Unit,
) {
    val scenes by viewModel.scenes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    CollectSnackbarMessages(snackbarHostState, viewModel.uiMessages)

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.nav_scenes)) })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateScene) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.scene_create),
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (scenes.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.scenes_empty_title),
                body = stringResource(R.string.scenes_empty_body),
                modifier = Modifier.padding(innerPadding),
            ) {
                FilledTonalButton(onClick = onCreateScene) {
                    Text(stringResource(R.string.scene_create))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(scenes, key = { scene -> scene.id }) { scene ->
                    SceneCard(
                        scene = scene,
                        onClick = { onEditScene(scene.id) },
                        onPlay = { viewModel.runScene(scene) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SceneCard(scene: Scene, onClick: () -> Unit, onPlay: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scene.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.scene_action_count,
                        scene.actions.size,
                        scene.actions.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = scheduleSummary(scene.schedule),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.cd_run_scene),
                )
            }
        }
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
