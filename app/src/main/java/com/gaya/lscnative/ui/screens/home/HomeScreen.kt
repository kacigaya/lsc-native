package com.gaya.lscnative.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.Space
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.DeviceAvatar
import com.gaya.lscnative.ui.components.MediumButton
import com.gaya.lscnative.ui.components.ShapeTile
import com.gaya.lscnative.ui.components.brightnessOf
import com.gaya.lscnative.ui.components.currentDps
import com.gaya.lscnative.ui.components.displayCategory
import com.gaya.lscnative.ui.components.isPoweredOn
import com.gaya.lscnative.ui.components.powerDpId

private val MinColumnWidth = 300.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    selectedDeviceId: String?,
    onAddDevice: () -> Unit,
    onDeviceClick: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    CollectSnackbarMessages(snackbarHostState, viewModel.uiMessages)
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.nav_devices)) },
                subtitle = if (state.devices.isEmpty()) {
                    null
                } else {
                    {
                        val online = state.devices.count { device -> state.statuses[device.id]?.online == true }
                        Text(stringResource(R.string.home_online_count, online, state.devices.size))
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::rescan, enabled = !state.scanning, shapes = IconButtonDefaults.shapes()) {
                        Icon(painterResource(R.drawable.ic_refresh), contentDescription = stringResource(R.string.action_scan_network))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            if (state.devices.isNotEmpty()) {
                FloatingActionButton(onClick = onAddDevice) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.action_add_device))
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (state.scanning) {
                val scanning = stringResource(R.string.scan_running)
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.ScreenMargin)
                        .semantics { contentDescription = scanning },
                )
            }
            if (state.devices.isEmpty()) {
                FirstRun(onAddDevice = onAddDevice)
            } else {
                DeviceList(
                    state = state,
                    selectedDeviceId = selectedDeviceId,
                    onDeviceClick = onDeviceClick,
                    onTogglePower = viewModel::togglePower,
                )
            }
        }
    }
}

@Composable
private fun DeviceList(
    state: HomeUiState,
    selectedDeviceId: String?,
    onDeviceClick: (String) -> Unit,
    onTogglePower: (String, Int, Boolean) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = (maxWidth / MinColumnWidth).toInt().coerceAtLeast(1)
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Space.ScreenMargin, end = Space.ScreenMargin, top = Space.S8, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(if (columns == 1) ListItemDefaults.SegmentedGap else Space.S12),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
        ) {
            itemsIndexed(state.devices, key = { _, device -> device.id }) { index, device ->
                DeviceRow(
                    device = device,
                    status = state.statuses[device.id],
                    pendingPower = state.pendingPower[device.id],
                    selected = device.id == selectedDeviceId,
                    index = if (columns == 1) index else 0,
                    count = if (columns == 1) state.devices.size else 1,
                    onClick = { onDeviceClick(device.id) },
                    onTogglePower = onTogglePower,
                )
            }
        }
    }
}

@Composable
private fun DeviceRow(
    device: StoredDevice,
    status: DeviceStatus?,
    pendingPower: Boolean?,
    selected: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    onTogglePower: (String, Int, Boolean) -> Unit,
) {
    val online = status?.online == true
    val known = status != null && status.updatedAtMillis > 0L
    val dps = currentDps(device, status)
    val powerDpId = device.powerDpId()
    val on = pendingPower ?: isPoweredOn(device, dps)
    val scheme = MaterialTheme.colorScheme
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = scheme.surfaceContainer,
            selectedContainerColor = scheme.secondaryContainer,
        ),
        leadingContent = { DeviceAvatar(category = device.displayCategory(), on = on, online = online) },
        trailingContent = if (online && powerDpId != null) {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VerticalDivider(Modifier.height(32.dp))
                    Spacer(Modifier.width(Space.S12))
                    val label = stringResource(R.string.cd_device_power, device.name)
                    Switch(
                        checked = on,
                        onCheckedChange = { checked -> onTogglePower(device.id, powerDpId, checked) },
                        modifier = Modifier.semantics { contentDescription = label },
                    )
                }
            }
        } else {
            null
        },
        supportingContent = {
            Column {
                when {
                    online -> Text(stateLine(on, brightnessOf(device, dps).takeIf { powerDpId != null }))
                    known -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(R.drawable.ic_wifi_off),
                            contentDescription = null,
                            tint = scheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(Space.S4))
                        Text(stringResource(R.string.device_offline), color = scheme.error)
                    }
                    else -> Text(stringResource(R.string.device_connecting))
                }
                Text(
                    text = stringResource(R.string.device_ip_version, device.ip, device.protocolVersion.wireTag),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
    ) {
        Text(device.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun stateLine(on: Boolean, brightness: Int?): String = when {
    !on -> stringResource(R.string.power_off)
    brightness != null -> stringResource(R.string.power_on_percent, brightness)
    else -> stringResource(R.string.power_on)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FirstRun(onAddDevice: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Space.S24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.S16, Alignment.CenterVertically),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShapeTile(MaterialShapes.Sunny, R.drawable.ic_lightbulb, scheme.primaryContainer, size = 88.dp)
            ShapeTile(
                MaterialShapes.Cookie4Sided,
                R.drawable.ic_power,
                scheme.tertiaryContainer,
                modifier = Modifier.offset(x = (-12).dp, y = 20.dp),
                size = 64.dp,
            )
            ShapeTile(
                MaterialShapes.Clover4Leaf,
                R.drawable.ic_sensors,
                scheme.secondaryContainer,
                modifier = Modifier.offset(x = (-20).dp, y = (-16).dp),
                size = 56.dp,
            )
        }
        Spacer(Modifier.height(Space.S8))
        Text(
            text = stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.home_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        MediumButton(onClick = onAddDevice, icon = R.drawable.ic_add) {
            Text(stringResource(R.string.action_add_first_device))
        }
    }
}
