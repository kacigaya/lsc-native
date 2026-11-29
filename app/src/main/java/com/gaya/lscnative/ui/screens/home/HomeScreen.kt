package com.gaya.lscnative.ui.screens.home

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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.ui.components.CategoryAvatar
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.EmptyState
import com.gaya.lscnative.ui.components.KnownDpRanges
import com.gaya.lscnative.ui.components.StatusDot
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
            if (state.devices.isEmpty()) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.action_add_device)) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    onClick = onAddDevice,
                )
            } else {
                FloatingActionButton(onClick = onAddDevice) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.action_add_device),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.scanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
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
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.devices, key = { device -> device.id }) { device ->
                        DeviceCard(
                            device = device,
                            status = state.statuses[device.id],
                            onClick = { onDeviceClick(device.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceCard(device: StoredDevice, status: DeviceStatus?, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryAvatar(category = device.category)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusDot(online = status?.online == true)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = deviceStateLine(device, status),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = listOfNotNull(
                        device.ip.takeIf { it.isNotBlank() },
                        device.protocolVersion.wireTag,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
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
