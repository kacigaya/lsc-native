package com.gaya.lscnative.ui.screens.device

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.Space
import app.kit.ui.LoadingPane
import app.kit.ui.SectionTitle
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.ui.components.CollectCloseEvents
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.COLOUR_DP_ID
import com.gaya.lscnative.ui.components.LIGHT_SWITCH_DP_ID
import com.gaya.lscnative.ui.components.WORK_MODE_COLOUR
import com.gaya.lscnative.ui.components.WORK_MODE_DP_ID
import com.gaya.lscnative.ui.components.ExpandableSection
import com.gaya.lscnative.ui.components.KnownDpRanges
import com.gaya.lscnative.ui.components.StatusChip
import com.gaya.lscnative.ui.components.colourPresets
import com.gaya.lscnative.ui.components.dpTypeLabel
import com.gaya.lscnative.ui.components.hueFromTuyaColourHex
import com.gaya.lscnative.ui.components.hueSwatch
import com.gaya.lscnative.ui.components.looksLikeTuyaColourHex
import com.gaya.lscnative.ui.components.tuyaColourHex
import java.text.DateFormat
import java.util.Date
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceScreen(viewModel: DeviceViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    CollectSnackbarMessages(snackbarHostState, viewModel.uiMessages)
    CollectCloseEvents(viewModel.closeEvents, onBack)
    var showRename by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    val device = state.device

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = device?.name.orEmpty(),
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showRename = true },
                        enabled = device != null,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.action_rename),
                        )
                    }
                    TextButton(
                        onClick = { showDelete = true },
                        enabled = device != null,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(stringResource(R.string.action_delete))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (device == null) {
            LoadingPane(
                label = stringResource(R.string.device_loading),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.ScreenMargin, vertical = Space.S16),
                verticalArrangement = Arrangement.spacedBy(Space.S16),
            ) {
                StatusRow(status = state.status)
                BrightnessDialSection(
                    device = device,
                    state = state,
                    onSetDp = viewModel::setDp,
                )
                ControlsSection(
                    device = device,
                    state = state,
                    onSetDp = viewModel::setDp,
                )
                RawDpsSection(device = device, status = state.status)
                DeviceInfoCard(device = device)
                Spacer(Modifier.height(Space.S8))
            }
        }
    }

    if (showRename && device != null) {
        RenameDialog(
            initialName = device.name,
            onConfirm = { name ->
                showRename = false
                viewModel.rename(name)
            },
            onDismiss = { showRename = false },
        )
    }

    if (showDelete && device != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.device_delete_title)) },
            text = { Text(stringResource(R.string.device_delete_body, device.name)) },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.delete() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun RenameDialog(initialName: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_rename)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(stringResource(R.string.add_name_label)) },
                isError = name.isBlank(),
                supportingText = {
                    if (name.isBlank()) Text(stringResource(R.string.add_name_support))
                },
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun StatusRow(status: DeviceStatus?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StatusChip(online = status?.online == true)
        Spacer(Modifier.width(Space.S16))
        val lastUpdate = if (status == null || status.updatedAtMillis == 0L) {
            stringResource(R.string.device_last_update_none)
        } else {
            stringResource(
                R.string.device_last_update,
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(Date(status.updatedAtMillis)),
            )
        }
        Text(
            text = lastUpdate,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun dialBrightnessDpId(device: StoredDevice): Int? =
    device.cachedDps.keys.intersect(KnownDpRanges.brightnessDpIds).minOrNull()

private fun dialSwitchDpId(device: StoredDevice): Int? =
    if (device.cachedDps.containsKey(LIGHT_SWITCH_DP_ID)) {
        LIGHT_SWITCH_DP_ID
    } else {
        device.cachedDps.entries
            .filter { (_, value) -> value is DpValue.Bool }
            .minByOrNull { (dpId, _) -> dpId }
            ?.key
    }

@Composable
private fun BrightnessDialSection(
    device: StoredDevice,
    state: DeviceUiState,
    onSetDp: (Int, DpValue) -> Unit,
) {
    val brightnessDpId = dialBrightnessDpId(device) ?: return
    val switchDpId = dialSwitchDpId(device) ?: return
    val brightness = (
        state.pending[brightnessDpId]
            ?: state.status?.dps?.get(brightnessDpId)
            ?: device.cachedDps[brightnessDpId]
        ) as? DpValue.Integer
    val switchOn = (
        state.pending[switchDpId]
            ?: state.status?.dps?.get(switchDpId)
            ?: device.cachedDps[switchDpId]
        )?.asBoolean == true
    val span = KnownDpRanges.BRIGHTNESS_MAX - KnownDpRanges.BRIGHTNESS_MIN
    val fraction = brightness?.let { value ->
        (
            (value.value - KnownDpRanges.BRIGHTNESS_MIN).coerceAtLeast(0).toFloat() / span
            ).coerceIn(0f, 1f)
    } ?: 0f
    RingDial(
        fraction = fraction,
        active = switchOn,
        label = if (switchOn) {
            stringResource(R.string.percent_format, (fraction * 100).roundToInt())
        } else {
            stringResource(R.string.state_off)
        },
        subLabel = stringResource(R.string.dp_brightness_label),
        onToggle = { on -> onSetDp(switchDpId, DpValue.Bool(on)) },
    )
}

@Composable
private fun RingDial(
    fraction: Float,
    active: Boolean,
    label: String,
    subLabel: String,
    onToggle: (Boolean) -> Unit,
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Space.S8),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(212.dp)) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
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
                .toggleable(value = active, role = Role.Switch, onValueChange = onToggle),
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
private fun ControlsSection(
    device: StoredDevice,
    state: DeviceUiState,
    onSetDp: (Int, DpValue) -> Unit,
) {
    if (device.cachedDps.isEmpty()) return
    val showDial = dialBrightnessDpId(device) != null && dialSwitchDpId(device) != null
    val dialDpIds = if (showDial) {
        setOf(dialBrightnessDpId(device), dialSwitchDpId(device))
    } else {
        emptySet()
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.S8),
    ) {
        device.cachedDps.keys.sorted().forEach { dpId ->
            if (dpId in dialDpIds) return@forEach
            val cachedValue = device.cachedDps.getValue(dpId)
            val current = state.pending[dpId] ?: state.status?.dps?.get(dpId) ?: cachedValue
            when (cachedValue) {
                is DpValue.Bool -> BoolDpRow(
                    dpId = dpId,
                    checked = current.asBoolean ?: false,
                    onCheckedChange = { checked -> onSetDp(dpId, DpValue.Bool(checked)) },
                )
                is DpValue.Integer -> {
                    val range = KnownDpRanges.sliderRange(dpId, (current as? DpValue.Integer)?.value)
                    if (range != null) {
                        SliderDpRow(
                            dpId = dpId,
                            value = (current as? DpValue.Integer)?.value?.toFloat() ?: range.start,
                            range = range,
                            onValueFinished = { value -> onSetDp(dpId, DpValue.Integer(value.toLong())) },
                        )
                    } else {
                        GenericDpRow(dpId = dpId, current = current, onSend = onSetDp)
                    }
                }
                is DpValue.Text -> {
                    if (dpId == COLOUR_DP_ID || looksLikeTuyaColourHex(cachedValue.value)) {
                        ColourDpRow(
                            dpId = dpId,
                            value = (current as? DpValue.Text)?.value ?: cachedValue.value,
                            onSend = { hex ->
                                if (device.cachedDps.containsKey(WORK_MODE_DP_ID)) {
                                    onSetDp(WORK_MODE_DP_ID, DpValue.Text(WORK_MODE_COLOUR))
                                }
                                if (device.cachedDps.containsKey(LIGHT_SWITCH_DP_ID)) {
                                    onSetDp(LIGHT_SWITCH_DP_ID, DpValue.Bool(true))
                                }
                                onSetDp(dpId, DpValue.Text(hex))
                            },
                        )
                    } else {
                        GenericDpRow(dpId = dpId, current = current, onSend = onSetDp)
                    }
                }
                is DpValue.Decimal -> GenericDpRow(dpId = dpId, current = current, onSend = onSetDp)
            }
        }
    }
}

@Composable
private fun BoolDpRow(dpId: Int, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = Space.S8, vertical = Space.S12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.dp_label, dpId),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.dp_type_bool),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(Space.S16))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SliderDpRow(
    dpId: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueFinished: (Float) -> Unit,
) {
    var dragValue by remember(value) { mutableStateOf<Float?>(null) }
    val shown = (dragValue ?: value).coerceIn(range.start, range.endInclusive)
    val label = if (KnownDpRanges.isBrightness(dpId)) {
        stringResource(R.string.dp_brightness_label)
    } else {
        stringResource(R.string.dp_colour_temperature_label)
    }
    val valueLabel = if (KnownDpRanges.isBrightness(dpId)) {
        val span = (KnownDpRanges.BRIGHTNESS_MAX - KnownDpRanges.BRIGHTNESS_MIN).toFloat()
        val fraction = (
            (shown - KnownDpRanges.BRIGHTNESS_MIN) / span
            ).coerceIn(0f, 1f)
        stringResource(R.string.percent_format, (fraction * 100).roundToInt())
    } else {
        shown.roundToInt().toString()
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.dp_label, dpId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = shown,
            onValueChange = { dragging -> dragValue = dragging },
            valueRange = range,
            onValueChangeFinished = {
                dragValue?.let(onValueFinished)
                dragValue = null
            },
        )
    }
}

@Composable
private fun ColourDpRow(dpId: Int, value: String, onSend: (String) -> Unit) {
    var hue by remember(value) {
        mutableStateOf((hueFromTuyaColourHex(value) ?: 0).toFloat())
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dp_colour_hue_label),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.dp_label, dpId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(hueSwatch(hue.roundToInt()), CircleShape),
            )
            Spacer(Modifier.width(Space.S12))
            Text(
                text = "${hue.roundToInt()}°",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = hue,
            onValueChange = { dragging -> hue = dragging },
            valueRange = 0f..360f,
            onValueChangeFinished = { onSend(tuyaColourHex(hue.roundToInt(), 255)) },
        )
        val motion = MaterialTheme.motionScheme
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
        ) {
            colourPresets.forEach { preset ->
                val selected = hue.roundToInt() == preset.hue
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
                        .clickable(
                            onClickLabel = stringResource(
                                R.string.cd_colour_preset,
                                preset.hue,
                            ),
                        ) {
                            hue = preset.hue.toFloat()
                            onSend(tuyaColourHex(preset.hue, 255))
                        },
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
}

@Composable
private fun GenericDpRow(dpId: Int, current: DpValue, onSend: (Int, DpValue) -> Unit) {
    var text by remember(current) { mutableStateOf(current.render()) }
    val parsed: DpValue? = when (current) {
        is DpValue.Bool -> DpValue.Bool(text == "on" || text == "true")
        is DpValue.Integer -> text.toLongOrNull()?.let { value -> DpValue.Integer(value) }
        is DpValue.Decimal -> text.toDoubleOrNull()?.let { value -> DpValue.Decimal(value) }
        is DpValue.Text -> if (text.isBlank()) null else DpValue.Text(text)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.S8),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            label = { Text(stringResource(R.string.dp_label, dpId)) },
            supportingText = { Text(dpTypeLabel(current)) },
            keyboardOptions = if (current is DpValue.Integer || current is DpValue.Decimal) {
                KeyboardOptions(keyboardType = KeyboardType.Number)
            } else {
                KeyboardOptions.Default
            },
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = { parsed?.let { value -> onSend(dpId, value) } },
            enabled = parsed != null,
        ) {
            Text(stringResource(R.string.action_send))
        }
    }
}

@Composable
private fun RawDpsSection(device: StoredDevice, status: DeviceStatus?) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    ExpandableSection(
        title = stringResource(R.string.device_raw_dps_title),
        expanded = expanded,
        onToggle = { expanded = !expanded },
    ) {
        val dps = when {
            status != null && status.dps.isNotEmpty() -> status.dps
            else -> device.cachedDps
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.S16),
            verticalArrangement = Arrangement.spacedBy(Space.S8),
        ) {
            if (dps.isEmpty()) {
                Text(stringResource(R.string.device_raw_dps_empty))
            }
            dps.keys.sorted().forEach { dpId ->
                val value = dps.getValue(dpId)
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.dp_label, dpId),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = dpTypeLabel(value),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = value.render(),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceInfoCard(device: StoredDevice) {
    val entries = listOf(
        stringResource(R.string.device_ip_label) to device.ip,
        stringResource(R.string.device_id_label) to device.id,
        stringResource(R.string.device_product_id_label) to
            (device.productId ?: stringResource(R.string.value_unknown)),
        stringResource(R.string.device_mac_label) to
            (device.mac ?: stringResource(R.string.value_unknown)),
        stringResource(R.string.device_version_label) to device.protocolVersion.wireTag,
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        SectionTitle(stringResource(R.string.device_info_title))
        entries.forEachIndexed { index, (label, value) ->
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
                Text(label)
            }
        }
    }
}
