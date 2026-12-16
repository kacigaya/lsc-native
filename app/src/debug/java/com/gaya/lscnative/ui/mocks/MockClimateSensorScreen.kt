package com.gaya.lscnative.ui.mocks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gaya.lscnative.R
import app.kit.theme.Space
import app.kit.theme.ThemeMode
import app.kit.ui.SectionTitle
import com.gaya.lscnative.ui.components.StatusChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MockClimateSensorScreen() {
    var celsius by rememberSaveable { mutableStateOf(true) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(MockClimateSensor.name) },
                navigationIcon = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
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
                    text = "Last update: 09:38",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MockRingDial(
                fraction = 0.5f,
                active = true,
                label = if (celsius) "22.5°" else "72.5°",
                subLabel = "Living room",
                onCenterClick = { celsius = !celsius },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Space.S8)) {
                MockChip(text = "61% humidity")
                MockChip(text = "84% battery")
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
                SectionTitle(text = "Last 12 hours")
                MockTemperatureChart()
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
                SectionTitle(text = "Device info")
                MockInfoStack(
                    entries = listOf(
                        "IP address" to MockClimateSensor.ip,
                        "Device ID" to MockClimateSensor.id,
                        "Protocol" to MockClimateSensor.protocolVersion.wireTag,
                    ),
                )
            }
        }
    }
}

@Composable
private fun MockTemperatureChart() {
    val points = MockTemperatureHistory
    val lineColor = MaterialTheme.colorScheme.primary
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
    ) {
        Column(
            modifier = Modifier.padding(Space.CardPadding),
            verticalArrangement = Arrangement.spacedBy(Space.S8),
        ) {
            Text(text = "Temperature", style = MaterialTheme.typography.titleSmall)
            Canvas(modifier = Modifier.fillMaxWidth().height(76.dp)) {
                val w = size.width
                val h = size.height
                val min = points.min()
                val max = points.max()
                val range = (max - min).coerceAtLeast(1f)
                val stepX = w / (points.size - 1)
                fun yFor(value: Float): Float = h - 6 - (value - min) / range * (h - 16)

                val line = Path()
                val area = Path()
                points.forEachIndexed { index, value ->
                    val x = stepX * index
                    val y = yFor(value)
                    if (index == 0) {
                        line.moveTo(x, y)
                        area.moveTo(x, y)
                    } else {
                        line.lineTo(x, y)
                        area.lineTo(x, y)
                    }
                }
                area.lineTo(w, h)
                area.lineTo(0f, h)
                area.close()
                drawPath(
                    path = area,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.22f),
                            lineColor.copy(alpha = 0f),
                        ),
                        startY = 0f,
                        endY = h,
                    ),
                )
                drawPath(
                    path = line,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(
                    color = lineColor,
                    radius = 4.dp.toPx() / 2,
                    center = Offset(stepX * (points.size - 1), yFor(points.last())),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "21:41 · 19.2°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "now · 22.5°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(name = "Sensor light", widthDp = 412, heightDp = 892)
@Composable
private fun MockSensorLight() {
    MockPreviewTheme(mode = ThemeMode.Light) { MockClimateSensorScreen() }
}

@Preview(name = "Sensor dark", widthDp = 412, heightDp = 892)
@Composable
private fun MockSensorDark() {
    MockPreviewTheme(mode = ThemeMode.Dark) { MockClimateSensorScreen() }
}
