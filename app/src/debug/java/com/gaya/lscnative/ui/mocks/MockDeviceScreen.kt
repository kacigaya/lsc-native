package com.gaya.lscnative.ui.mocks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gaya.lscnative.R
import app.kit.theme.Space
import app.kit.theme.ThemeMode
import app.kit.ui.SectionTitle
import com.gaya.lscnative.ui.components.StatusChip
import com.gaya.lscnative.ui.components.colourPresets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MockDeviceScreen() {
    var on by rememberSaveable { mutableStateOf(true) }
    var hue by rememberSaveable { mutableIntStateOf(180) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(MockCeilingLight.name) },
                navigationIcon = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {},
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.action_rename),
                        )
                    }
                    TextButton(
                        onClick = {},
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(stringResource(R.string.action_delete))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.ScreenMargin, vertical = Space.S16),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusChip(online = true)
                Spacer(Modifier.width(Space.S16))
                Text(
                    text = "Last update: 09:41",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MockRingDial(
                fraction = 0.82f,
                active = on,
                label = if (on) "82%" else "Off",
                subLabel = "Brightness",
                onCenterClick = { on = !on },
            )
            Column(verticalArrangement = Arrangement.spacedBy(Space.S12)) {
                SectionTitle(text = "Colour")
                MockSwatches(selectedHue = hue, onSelect = { hue = it })
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
                SectionTitle(text = "Device info")
                MockInfoStack(
                    entries = listOf(
                        "IP address" to MockCeilingLight.ip,
                        "Device ID" to MockCeilingLight.id,
                        "MAC address" to MockCeilingLight.mac.orEmpty(),
                        "Product ID" to MockCeilingLight.productId.orEmpty(),
                        "Protocol" to MockCeilingLight.protocolVersion.wireTag,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MockSwatches(selectedHue: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val motion = MaterialTheme.motionScheme
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
    ) {
        colourPresets.forEach { preset ->
            val selected = preset.hue == selectedHue
            val swatchSize by animateDpAsState(
                targetValue = if (selected) 32.dp else 26.dp,
                animationSpec = motion.fastSpatialSpec(),
                label = "swatchSize",
            )
            val ringColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                },
                animationSpec = motion.defaultEffectsSpec(),
                label = "swatchRing",
            )
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(preset.swatch)
                    .clickable { onSelect(preset.hue) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(swatchSize)
                        .border(BorderStroke(3.dp, ringColor), CircleShape),
                )
            }
        }
    }
}

@Preview(name = "Device light", widthDp = 412, heightDp = 892)
@Composable
private fun MockDeviceLight() {
    MockPreviewTheme(mode = ThemeMode.Light) { MockDeviceScreen() }
}

@Preview(name = "Device dark", widthDp = 412, heightDp = 892)
@Composable
private fun MockDeviceDark() {
    MockPreviewTheme(mode = ThemeMode.Dark) { MockDeviceScreen() }
}
