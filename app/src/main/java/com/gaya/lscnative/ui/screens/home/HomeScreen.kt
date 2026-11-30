package com.gaya.lscnative.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.ui.components.CategoryAvatar
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.EmptyState
import com.gaya.lscnative.ui.components.KnownDpRanges
import java.time.LocalTime
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddDevice: () -> Unit,
    onDeviceClick: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    CollectSnackbarMessages(snackbarHostState, viewModel.uiMessages)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(
                        onClick = viewModel::rescan,
                        enabled = !state.scanning,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            MediumFloatingActionButton(onClick = onAddDevice) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.action_add_device),
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = greetingText(),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                )
                if (state.devices.isNotEmpty()) {
                    val onlineCount = state.devices.count { device ->
                        state.statuses[device.id]?.online == true
                    }
                    Text(
                        text = stringResource(
                            R.string.home_online_count,
                            onlineCount,
                            state.devices.size,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (state.scanning) {
                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (state.devices.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.home_empty_title),
                    body = stringResource(R.string.home_empty_body),
                    modifier = Modifier.weight(1f),
                ) {
                    Button(onClick = onAddDevice) {
                        Text(stringResource(R.string.action_add_first_device))
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.devices, key = { device -> device.id }) { device ->
                        DeviceTile(
                            device = device,
                            status = state.statuses[device.id],
                            onClick = { onDeviceClick(device.id) },
                            onTogglePower = viewModel::togglePower,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun greetingText(): String {
    val hour = remember { LocalTime.now().hour }
    return stringResource(
        when {
            hour < 12 -> R.string.greeting_morning
            hour < 17 -> R.string.greeting_afternoon
            hour < 22 -> R.string.greeting_evening
            else -> R.string.greeting_night
        },
    )
}

@Composable
private fun DeviceTile(
    device: StoredDevice,
    status: DeviceStatus?,
    onClick: () -> Unit,
    onTogglePower: (String, Int, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val online = status?.online == true
    val switchDpId = device.cachedDps.entries
        .filter { (_, value) -> value is DpValue.Bool }
        .minByOrNull { (dpId, _) -> dpId }
        ?.key
    val switchOn = switchDpId?.let { dpId ->
        (status?.dps?.get(dpId) ?: device.cachedDps[dpId])?.asBoolean
    } == true
    ElevatedCard(
        onClick = onClick,
        modifier = modifier.alpha(if (online) 1f else 0.6f),
        shape = MaterialTheme.shapes.largeIncreased,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(category = device.category)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tileStateLine(device, status),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (online && switchDpId != null) {
                    val powerLabel = stringResource(R.string.cd_power_toggle)
                    IconToggleButton(
                        checked = switchOn,
                        onCheckedChange = { on -> onTogglePower(device.id, switchDpId, on) },
                        modifier = Modifier
                            .size(34.dp)
                            .semantics { contentDescription = powerLabel },
                        shapes = IconButtonDefaults.toggleableShapes(),
                    ) {
                        PowerGlyph(modifier = Modifier.size(16.dp))
                    }
                }
            }
            if (device.category == DeviceCategory.LIGHT || device.category == DeviceCategory.STRIP) {
                BrightnessRail(
                    fraction = brightnessFraction(device, status),
                    active = switchOn && online,
                )
            }
        }
    }
}

@Composable
private fun PowerGlyph(modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    Canvas(modifier = modifier) {
        val stroke = 2.dp.toPx()
        drawArc(
            color = color,
            startAngle = 150f,
            sweepAngle = 260f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawLine(
            color = color,
            start = Offset(center.x, center.y - size.height * 0.42f),
            end = Offset(center.x, center.y + size.height * 0.08f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun BrightnessRail(fraction: Float, active: Boolean) {
    val fillColor = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(3.dp))
                    .background(fillColor),
            )
        }
    }
}

@Composable
private fun tileStateLine(device: StoredDevice, status: DeviceStatus?): String {
    if (status?.online == false) return stringResource(R.string.device_offline)
    return deviceStateLine(device, status)
}

@Composable
private fun deviceStateLine(device: StoredDevice, status: DeviceStatus?): String {
    val dps = when {
        status != null && status.dps.isNotEmpty() -> status.dps
        else -> device.cachedDps
    }
    if (device.category == DeviceCategory.PLUG) {
        val switch = dps.values.mapNotNull { value -> value.asBoolean }.firstOrNull()
        if (switch != null) {
            return stringResource(if (switch) R.string.state_on else R.string.state_off)
        }
    }
    val brightnessDpId = device.cachedDps.keys.intersect(KnownDpRanges.brightnessDpIds).minOrNull()
    if (brightnessDpId != null) {
        val brightness = dps[brightnessDpId] as? DpValue.Integer
        if (brightness != null) {
            val span = KnownDpRanges.BRIGHTNESS_MAX - KnownDpRanges.BRIGHTNESS_MIN
            val fraction = (
                (brightness.value - KnownDpRanges.BRIGHTNESS_MIN).coerceAtLeast(0).toFloat() / span
                ).coerceIn(0f, 1f)
            return stringResource(R.string.state_brightness_percent, (fraction * 100).roundToInt())
        }
    }
    return pluralStringResource(R.plurals.state_dp_count, dps.size, dps.size)
}

private fun brightnessFraction(device: StoredDevice, status: DeviceStatus?): Float {
    val brightnessDpId = device.cachedDps.keys.intersect(KnownDpRanges.brightnessDpIds).minOrNull()
        ?: return 0f
    val dps = if (status != null && status.dps.isNotEmpty()) status.dps else device.cachedDps
    val brightness = dps[brightnessDpId] as? DpValue.Integer ?: return 0f
    val span = KnownDpRanges.BRIGHTNESS_MAX - KnownDpRanges.BRIGHTNESS_MIN
    return ((brightness.value - KnownDpRanges.BRIGHTNESS_MIN).coerceAtLeast(0).toFloat() / span)
        .coerceIn(0f, 1f)
}
