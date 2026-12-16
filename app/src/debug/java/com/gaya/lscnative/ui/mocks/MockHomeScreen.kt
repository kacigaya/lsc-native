package com.gaya.lscnative.ui.mocks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import app.kit.theme.Space
import app.kit.theme.ThemeMode
import app.kit.ui.SectionTitle
import com.gaya.lscnative.ui.components.CategoryAvatar
import com.gaya.lscnative.ui.components.KnownDpRanges

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MockHomeScreen() {
    var sceneRunning by rememberSaveable { mutableStateOf(true) }
    var tab by rememberSaveable { mutableStateOf(0) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = {}, shapes = IconButtonDefaults.shapes()) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                        )
                    }
                },
            )
        },
        bottomBar = { MockBottomNav(selected = tab, onSelect = { tab = it }) },
        floatingActionButton = {
            MediumFloatingActionButton(onClick = {}) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.action_add_device),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.ScreenMargin, vertical = Space.S16),
            verticalArrangement = Arrangement.spacedBy(Space.S12),
        ) {
            LinearWavyProgressIndicator(
                progress = { 0.45f },
                modifier = Modifier.fillMaxWidth(),
            )
            Column {
                Text(
                    text = "Good evening",
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                )
                Text(
                    text = "5 of 6 devices online",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.S8)) {
                MockChip(text = "22.5° inside")
                MockChip(text = "61% humidity")
            }
            if (sceneRunning) {
                MockSceneBanner(onStop = { sceneRunning = false })
            }
            MockCameraTile()
            MockRoomsSection()
        }
    }
}

@Composable
private fun MockSceneBanner(onStop: () -> Unit) {
    ElevatedCard(
        onClick = {},
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF3F51B5), Color(0xFF9C27B0), Color(0xFFE91E63)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                )
            }
            Spacer(Modifier.width(Space.S12))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Movie night",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Scene running",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onStop) {
                Text("Stop")
            }
        }
    }
}

@Composable
private fun MockCameraTile() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF25423F), Color(0xFF132322), Color(0xFF0C1616)),
                ),
            ),
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(Space.S12),
            shape = RoundedCornerShape(12.dp),
            color = Color.Black.copy(alpha = 0.55f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = Space.S4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFFF28B82)),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "LIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
        ) {
            Text(
                text = "Today 09:41",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
            )
            Text(
                text = "Front door",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun MockRoomsSection() {
    MockRooms.forEach { room ->
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(text = room.name)
            room.devices.chunked(2).forEach { rowDevices ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowDevices.forEach { device ->
                        MockDeviceTile(
                            device = device,
                            status = MockStatuses[device.id],
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowDevices.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MockDeviceTile(
    device: StoredDevice,
    status: DeviceStatus?,
    modifier: Modifier = Modifier,
) {
    val online = status?.online == true
    val switchOn = (MockStatuses[device.id]?.dps?.get(20) ?: device.cachedDps[20])?.asBoolean
    var on by rememberSaveable(device.id) { mutableStateOf(switchOn == true) }
    ElevatedCard(
        onClick = {},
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
                    )
                    Text(
                        text = mockTileStateLine(device, status),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (online) {
                    MockTileToggle(checked = on, onCheckedChange = { on = it })
                }
            }
            if (device.category == DeviceCategory.LIGHT || device.category == DeviceCategory.STRIP) {
                MockMiniRail(
                    fraction = brightnessFraction(device, status),
                    active = on && online,
                )
            }
        }
    }
}

@Composable
private fun mockTileStateLine(device: StoredDevice, status: DeviceStatus?): String {
    if (status?.online == false) return "Offline"
    return mockStateLine(device, status)
}

private fun brightnessFraction(device: StoredDevice, status: DeviceStatus?): Float {
    val dps = if (status != null && status.dps.isNotEmpty()) status.dps else device.cachedDps
    val brightness = dps[22] as? DpValue.Integer ?: return 0f
    val span = KnownDpRanges.BRIGHTNESS_MAX - KnownDpRanges.BRIGHTNESS_MIN
    return ((brightness.value - KnownDpRanges.BRIGHTNESS_MIN).coerceAtLeast(0).toFloat() / span)
        .coerceIn(0f, 1f)
}

@Composable
private fun MockMiniRail(fraction: Float, active: Boolean) {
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

@Preview(name = "Home light", widthDp = 412, heightDp = 892)
@Composable
private fun MockHomeLight() {
    MockPreviewTheme(mode = ThemeMode.Light) { MockHomeScreen() }
}

@Preview(name = "Home dark", widthDp = 412, heightDp = 892)
@Composable
private fun MockHomeDark() {
    MockPreviewTheme(mode = ThemeMode.Dark) { MockHomeScreen() }
}
