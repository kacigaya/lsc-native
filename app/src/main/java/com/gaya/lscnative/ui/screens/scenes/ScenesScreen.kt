package com.gaya.lscnative.ui.screens.scenes

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.Space
import app.kit.ui.StatusMessage
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.Schedule
import com.gaya.lscnative.core.model.WeekDay
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.formatMinuteOfDay
import com.gaya.lscnative.ui.components.weekdayShortLabel

private val MinColumnWidth = 300.dp
private val Weekdays = setOf(WeekDay.MON, WeekDay.TUE, WeekDay.WED, WeekDay.THU, WeekDay.FRI)
private val Weekend = setOf(WeekDay.SAT, WeekDay.SUN)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScenesScreen(
    viewModel: ScenesViewModel,
    onCreateScene: () -> Unit,
    onEditScene: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    CollectSnackbarMessages(snackbarHostState, viewModel.uiMessages)
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.nav_scenes)) },
                subtitle = if (state.scenes.isEmpty()) {
                    null
                } else {
                    {
                        val scheduled = state.scenes.count { scene -> scene.schedule != null }
                        Text(
                            stringResource(
                                R.string.scenes_subtitle,
                                pluralStringResource(R.plurals.scene_count, state.scenes.size, state.scenes.size),
                                pluralStringResource(R.plurals.scenes_scheduled, scheduled, scheduled),
                            ),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateScene) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.scene_create))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.scenes.isEmpty()) {
            StatusMessage(
                title = stringResource(R.string.scenes_empty_title),
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                icon = painterResource(R.drawable.ic_play_circle),
                body = stringResource(R.string.scenes_empty_body),
            )
        } else {
            BoxWithConstraints(Modifier.fillMaxSize().padding(innerPadding)) {
                val columns = (maxWidth / MinColumnWidth).toInt().coerceAtLeast(1)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = Space.ScreenMargin, end = Space.ScreenMargin, top = Space.S8, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(Space.S8),
                    horizontalArrangement = Arrangement.spacedBy(Space.S12),
                ) {
                    items(state.scenes, key = { scene -> scene.id }) { scene ->
                        SceneCard(
                            scene = scene,
                            run = state.runs[scene.id],
                            onClick = { onEditScene(scene.id) },
                            onRun = { viewModel.runScene(scene) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SceneCard(scene: Scene, run: SceneRun?, onClick: () -> Unit, onRun: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Space.S16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.S4)) {
                Text(scene.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    pluralStringResource(R.plurals.scene_action_count, scene.actions.size, scene.actions.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ScheduleChip(scene.schedule)
            }
            RunButton(name = scene.name, run = run, onRun = onRun)
        }
    }
}

@Composable
private fun ScheduleChip(schedule: Schedule?) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = MaterialTheme.shapes.small) {
        Row(
            modifier = Modifier.padding(horizontal = Space.S8, vertical = Space.S4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.S4),
        ) {
            if (schedule != null) {
                Icon(painterResource(R.drawable.ic_alarm), contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Text(scheduleSummary(schedule), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RunButton(name: String, run: SceneRun?, onRun: () -> Unit) {
    val state = when (run) {
        SceneRun.Running -> stringResource(R.string.scene_running)
        SceneRun.Done -> stringResource(R.string.scene_done)
        null -> ""
    }
    FilledIconButton(
        onClick = onRun,
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier
            .size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))
            .semantics {
                stateDescription = state
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        AnimatedContent(targetState = run, label = "runState") { target ->
            when (target) {
                SceneRun.Running -> LoadingIndicator(
                    modifier = Modifier.size(28.dp),
                    color = LocalContentColor.current,
                )
                SceneRun.Done -> Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                null -> Icon(painterResource(R.drawable.ic_play_arrow), contentDescription = stringResource(R.string.cd_run_scene, name))
            }
        }
    }
}

@Composable
private fun scheduleSummary(schedule: Schedule?): String {
    if (schedule == null) return stringResource(R.string.schedule_manual)
    val time = formatMinuteOfDay(schedule.minuteOfDay)
    return when (schedule.days) {
        emptySet<WeekDay>(), WeekDay.entries.toSet() -> stringResource(R.string.schedule_daily, time)
        Weekdays -> stringResource(R.string.schedule_weekdays, time)
        Weekend -> stringResource(R.string.schedule_weekend, time)
        else -> stringResource(
            R.string.schedule_days_time,
            WeekDay.entries.filter { day -> day in schedule.days }.joinToString { day -> weekdayShortLabel(day) },
            time,
        )
    }
}
