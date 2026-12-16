package com.gaya.lscnative.ui.mocks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import app.kit.theme.ThemeMode
import com.gaya.lscnative.ui.components.KnownDpRanges
import app.kit.theme.KitTheme
import app.kit.theme.Space
import app.kit.ui.FloatingNavBar
import com.gaya.lscnative.ui.theme.LscBrand
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun MockPreviewTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    KitTheme(brand = LscBrand, themeMode = mode, dynamicColor = false) { content() }
}

private data class MockNavItem(val icon: ImageVector, val label: String)

private val MockNavItems = listOf(
    MockNavItem(Icons.Filled.Home, "Home"),
    MockNavItem(Icons.Filled.PlayArrow, "Scenes"),
    MockNavItem(Icons.Filled.Settings, "Settings"),
)

@Composable
internal fun MockBottomNav(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = Space.S16),
        contentAlignment = Alignment.Center,
    ) {
        FloatingNavBar(
            tabs = MockNavItems.mapIndexed { index, item ->
                Triple(index, item.label, @Composable { Icon(item.icon, contentDescription = null) })
            },
            selected = selected,
            onSelect = onSelect,
        )
    }
}

@Composable
internal fun MockChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(32.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun MockPowerGlyph(modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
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
internal fun MockTileToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    IconToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.size(34.dp),
        shapes = IconButtonDefaults.toggleableShapes(),
    ) {
        MockPowerGlyph(modifier = Modifier.size(16.dp))
    }
}

@Composable
internal fun MockRingDial(
    fraction: Float,
    active: Boolean,
    label: String,
    subLabel: String,
    onCenterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    val sweep by animateFloatAsState(
        targetValue = if (active) fraction else 0f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "ringSweep",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val arcColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(212.dp)) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
            val arcTopLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
            if (sweep > 0.005f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                val angle = Math.toRadians((270 + 360 * sweep).toDouble())
                val radius = size.minDimension / 2 - inset
                val knobCenter = Offset(
                    x = center.x + radius * cos(angle).toFloat(),
                    y = center.y + radius * sin(angle).toFloat(),
                )
                drawCircle(color = arcColor, radius = 11.dp.toPx() / 2, center = knobCenter)
            }
        }
        Column(
            modifier = Modifier
                .size(168.dp)
                .clip(RoundedCornerShape(84.dp))
                .clickable(onClick = onCenterClick),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineLargeEmphasized,
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun MockInfoStack(entries: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        entries.forEachIndexed { index, (title, value) ->
            SegmentedListItem(
                onClick = {},
                shapes = ListItemDefaults.segmentedShapes(index = index, count = entries.size),
                supportingContent = {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            ) {
                Text(title)
            }
        }
    }
}

@Composable
internal fun mockStateLine(device: StoredDevice, status: DeviceStatus?): String {
    val dps = if (status != null && status.dps.isNotEmpty()) status.dps else device.cachedDps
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
