package com.gaya.lscnative.ui.screens.device

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.Space
import app.kit.theme.readableOn
import app.kit.ui.Choice
import app.kit.ui.ChoiceButtons
import app.kit.ui.LoadingPane
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.ui.components.CollectCloseEvents
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.DeviceAvatar
import com.gaya.lscnative.ui.components.ExpandableRow
import com.gaya.lscnative.ui.components.KnownDpRanges
import com.gaya.lscnative.ui.components.LIGHT_SWITCH_DP_ID
import com.gaya.lscnative.ui.components.SegmentPanel
import com.gaya.lscnative.ui.components.WORK_MODE_COLOUR
import com.gaya.lscnative.ui.components.WORK_MODE_DP_ID
import com.gaya.lscnative.ui.components.WORK_MODE_WHITE
import com.gaya.lscnative.ui.components.VisibilityToggle
import com.gaya.lscnative.ui.components.brightnessDpId
import com.gaya.lscnative.ui.components.brightnessOf
import com.gaya.lscnative.ui.components.brightnessPercent
import com.gaya.lscnative.ui.components.colourDpId
import com.gaya.lscnative.ui.components.colourPresets
import com.gaya.lscnative.ui.components.colourTemperatureDpId
import com.gaya.lscnative.ui.components.colourTemperaturePercent
import com.gaya.lscnative.ui.components.currentDps
import com.gaya.lscnative.ui.components.displayCategory
import com.gaya.lscnative.ui.components.dpName
import com.gaya.lscnative.ui.components.dpTypeLabel
import com.gaya.lscnative.ui.components.hasWorkMode
import com.gaya.lscnative.ui.components.hueFromTuyaColourHex
import com.gaya.lscnative.ui.components.hueSwatch
import com.gaya.lscnative.ui.components.isColourMode
import com.gaya.lscnative.ui.components.isPoweredOn
import com.gaya.lscnative.ui.components.lampColour
import com.gaya.lscnative.ui.components.lightDpIds
import com.gaya.lscnative.ui.components.powerDpId
import com.gaya.lscnative.ui.components.saturationAndValueFromTuyaColourHex
import com.gaya.lscnative.ui.components.tuyaColourHex
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

private typealias SegmentRow = @Composable (index: Int, count: Int) -> Unit

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeviceScreen(viewModel: DeviceViewModel, showBack: Boolean, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    CollectSnackbarMessages(snackbarHostState, viewModel.uiMessages)
    CollectCloseEvents(viewModel.closeEvents, onBack)
    var showRename by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    var showReplaceKey by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val device = state.device
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(device?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                subtitle = { Text(statusLine(state.status)) },
                navigationIcon = {
                    if (showBack) {
                        IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
                            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.action_back))
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showRename = true }, enabled = device != null, shapes = IconButtonDefaults.shapes()) {
                        Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.action_rename))
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, enabled = device != null, shapes = IconButtonDefaults.shapes()) {
                            Icon(painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.action_more))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_replace_key)) },
                                leadingIcon = { Icon(painterResource(R.drawable.ic_key), contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    showReplaceKey = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete_device), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = {
                                    menuOpen = false
                                    showDelete = true
                                },
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (device == null) {
            LoadingPane(label = stringResource(R.string.device_loading), modifier = Modifier.fillMaxSize().padding(innerPadding))
        } else {
            val dps = currentDps(device, state.status, state.pending)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.ScreenMargin, vertical = Space.S8),
                verticalArrangement = Arrangement.spacedBy(Space.S24),
            ) {
                PowerCard(device = device, dps = dps, onSetDp = viewModel::setDp)
                LightSection(device = device, dps = dps, onSetDp = viewModel::setDp)
                OtherDataPoints(device = device, dps = dps, status = state.status, onSetDp = viewModel::setDp)
                DeviceInfo(device = device, onReplaceKey = { showReplaceKey = true })
                Spacer(Modifier.height(Space.S8))
            }
        }
    }

    if (showRename && device != null) {
        TextFieldDialog(
            title = stringResource(R.string.action_rename),
            label = stringResource(R.string.add_name_label),
            initial = device.name,
            confirm = stringResource(R.string.action_save),
            secret = false,
            onConfirm = { name ->
                showRename = false
                viewModel.rename(name)
            },
            onDismiss = { showRename = false },
        )
    }
    if (showReplaceKey && device != null) {
        TextFieldDialog(
            title = stringResource(R.string.action_replace_key),
            label = stringResource(R.string.add_local_key_label),
            body = stringResource(R.string.replace_key_body),
            initial = "",
            confirm = stringResource(R.string.action_replace),
            secret = true,
            onConfirm = { key ->
                showReplaceKey = false
                viewModel.replaceLocalKey(key)
            },
            onDismiss = { showReplaceKey = false },
        )
    }
    if (showDelete && device != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.device_delete_title)) },
            text = { Text(stringResource(R.string.device_delete_body, device.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDelete = false
                        viewModel.delete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun statusLine(status: DeviceStatus?): String {
    if (status == null || status.updatedAtMillis == 0L) return stringResource(R.string.device_last_update_none)
    val time = Date(status.updatedAtMillis)
    val sameDay = DateFormat.getDateInstance().format(time) == DateFormat.getDateInstance().format(Date())
    val formatted = if (sameDay) {
        DateFormat.getTimeInstance(DateFormat.SHORT).format(time)
    } else {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(time)
    }
    val online = stringResource(if (status.online) R.string.device_online else R.string.device_offline)
    return stringResource(R.string.device_status_updated, online, formatted)
}

@Composable
private fun PowerCard(device: StoredDevice, dps: Map<Int, DpValue>, onSetDp: (Int, DpValue) -> Unit) {
    val powerDpId = device.powerDpId() ?: return
    val on = isPoweredOn(device, dps)
    val category = device.displayCategory()
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (on) scheme.primaryContainer else scheme.surfaceContainer,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "powerCard",
    )
    Surface(color = container, contentColor = readableOn(container, scheme.onSurface), shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.padding(Space.S16), verticalArrangement = Arrangement.spacedBy(Space.S16)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S16)) {
                DeviceAvatar(
                    category = category,
                    on = on,
                    online = true,
                    size = 72.dp,
                    lamp = if (category == DeviceCategory.LIGHT) lampColour(device, dps) else null,
                )
                Column {
                    Text(
                        text = stringResource(if (on) R.string.power_on else R.string.power_off),
                        style = MaterialTheme.typography.displaySmallEmphasized,
                    )
                    lightSummary(device, dps)?.let { summary -> Text(summary, style = MaterialTheme.typography.bodyMedium) }
                }
            }
            ToggleButton(
                checked = on,
                onCheckedChange = { checked -> onSetDp(powerDpId, DpValue.Bool(checked)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = ButtonDefaults.MediumContainerHeight),
            ) {
                Icon(painterResource(R.drawable.ic_power_settings_new), contentDescription = null)
                Spacer(Modifier.width(Space.S8))
                Text(stringResource(R.string.device_power), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun lightSummary(device: StoredDevice, dps: Map<Int, DpValue>): String? {
    if (device.displayCategory() != DeviceCategory.LIGHT) return null
    val brightness = brightnessOf(device, dps) ?: return null
    if (!device.hasWorkMode()) return stringResource(R.string.percent_format, brightness)
    val mode = stringResource(if (isColourMode(device, dps)) R.string.mode_colour else R.string.mode_white)
    return stringResource(R.string.light_summary, brightness, mode)
}

@Composable
private fun LightSection(device: StoredDevice, dps: Map<Int, DpValue>, onSetDp: (Int, DpValue) -> Unit) {
    if (device.displayCategory() != DeviceCategory.LIGHT) return
    val colourMode = isColourMode(device, dps)
    val rows = buildList<SegmentRow> {
        if (device.hasWorkMode()) add { index, count -> ModeRow(colourMode, index, count) { mode -> onSetDp(WORK_MODE_DP_ID, DpValue.Text(mode)) } }
        device.brightnessDpId()?.let { dpId ->
            add { index, count ->
                RangeRow(
                    title = stringResource(R.string.dp_brightness_label),
                    raw = (dps[dpId] as? DpValue.Integer)?.value,
                    range = KnownDpRanges.BRIGHTNESS_MIN.toFloat()..KnownDpRanges.BRIGHTNESS_MAX.toFloat(),
                    valueLabel = { raw -> stringResource(R.string.percent_format, brightnessPercent(raw)) },
                    index = index,
                    count = count,
                    onFinished = { raw -> onSetDp(dpId, DpValue.Integer(raw)) },
                )
            }
        }
        device.colourTemperatureDpId()?.takeIf { !colourMode }?.let { dpId ->
            add { index, count ->
                RangeRow(
                    title = stringResource(R.string.dp_colour_temperature_label),
                    raw = (dps[dpId] as? DpValue.Integer)?.value,
                    range = KnownDpRanges.COLOUR_TEMPERATURE_MIN.toFloat()..KnownDpRanges.COLOUR_TEMPERATURE_MAX.toFloat(),
                    valueLabel = { raw -> stringResource(R.string.percent_format, colourTemperaturePercent(raw)) },
                    index = index,
                    count = count,
                    onFinished = { raw -> onSetDp(dpId, DpValue.Integer(raw)) },
                    footer = {
                        Row(Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.temperature_warm), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            Text(stringResource(R.string.temperature_cool), style = MaterialTheme.typography.labelSmall)
                        }
                    },
                )
            }
        }
        device.colourDpId()?.takeIf { colourMode || !device.hasWorkMode() }?.let { dpId ->
            add { index, count ->
                ColourRow(
                    hex = (dps[dpId] as? DpValue.Text)?.value.orEmpty(),
                    index = index,
                    count = count,
                    onSend = { hex ->
                        if (device.hasWorkMode()) onSetDp(WORK_MODE_DP_ID, DpValue.Text(WORK_MODE_COLOUR))
                        if (device.cachedDps.containsKey(LIGHT_SWITCH_DP_ID)) onSetDp(LIGHT_SWITCH_DP_ID, DpValue.Bool(true))
                        onSetDp(dpId, DpValue.Text(hex))
                    },
                )
            }
        }
    }
    if (rows.isEmpty()) return
    SettingsGroup(title = stringResource(R.string.light_section_title)) {
        rows.forEachIndexed { index, row -> row(index, rows.size) }
    }
}

@Composable
private fun ModeRow(colourMode: Boolean, index: Int, count: Int, onMode: (String) -> Unit) {
    SegmentPanel(index, count) {
        Text(stringResource(R.string.dp_mode_label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceButtons(
            choices = listOf(
                Choice(stringResource(R.string.mode_white), icon = painterResource(R.drawable.ic_light_mode)),
                Choice(stringResource(R.string.mode_colour), icon = painterResource(R.drawable.ic_palette)),
            ),
            selected = if (colourMode) 1 else 0,
            onSelect = { choice -> onMode(if (choice == 1) WORK_MODE_COLOUR else WORK_MODE_WHITE) },
        )
    }
}

@Composable
private fun RangeRow(
    title: String,
    raw: Long?,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: @Composable (Long) -> String,
    index: Int,
    count: Int,
    onFinished: (Long) -> Unit,
    footer: (@Composable () -> Unit)? = null,
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val upper = maxOf(range.endInclusive, raw?.toFloat() ?: range.endInclusive)
    val shown = (dragging ?: raw?.toFloat() ?: range.start).coerceIn(range.start, upper)
    SegmentPanel(index, count) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                valueLabel(shown.roundToInt().toLong()),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        val sliderState = remember(range.start, upper) { SliderState(shown, 0, range.start..upper) }
        sliderState.value = shown
        Slider(
            state = sliderState,
            onValueChange = { value -> dragging = value },
            onValueChangeFinished = {
                dragging?.let { value -> onFinished(value.roundToInt().toLong()) }
                dragging = null
            },
            modifier = Modifier.semantics { contentDescription = title },
        )
        footer?.invoke()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ColourRow(hex: String, index: Int, count: Int, onSend: (String) -> Unit) {
    val (saturation, value) = saturationAndValueFromTuyaColourHex(hex) ?: (255 to 255)
    var dragging by remember { mutableStateOf<Float?>(null) }
    val hue = dragging ?: (hueFromTuyaColourHex(hex) ?: 0).toFloat()
    val send = { target: Int -> onSend(tuyaColourHex(target, saturation, value)) }
    val title = stringResource(R.string.dp_colour_label)
    SegmentPanel(index, count) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.degrees_format, hue.roundToInt()),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        val sliderState = remember { SliderState(hue, 0, 0f..359f) }
        sliderState.value = hue
        Slider(
            state = sliderState,
            onValueChange = { target -> dragging = target },
            onValueChangeFinished = {
                dragging?.let { target -> send(target.roundToInt()) }
                dragging = null
            },
            track = {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient((0..360 step 60).map(::hueSwatch))),
                )
            },
            modifier = Modifier.semantics { contentDescription = title },
        )
        val selectedShape = MaterialShapes.Cookie12Sided.toShape()
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            colourPresets.forEach { preset ->
                val selected = hue.roundToInt() == preset.hue
                val name = stringResource(preset.name)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { send(preset.hue) })
                        .semantics { contentDescription = name },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(if (selected) 40.dp else 32.dp)
                            .clip(if (selected) selectedShape else CircleShape)
                            .background(preset.swatch),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = readableOn(preset.swatch),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OtherDataPoints(
    device: StoredDevice,
    dps: Map<Int, DpValue>,
    status: DeviceStatus?,
    onSetDp: (Int, DpValue) -> Unit,
) {
    var rawExpanded by rememberSaveable { mutableStateOf(false) }
    val hidden = device.lightDpIds() + setOfNotNull(device.powerDpId())
    val others = device.cachedDps.keys.sorted().filter { dpId -> dpId !in hidden }
    val count = others.size + 1
    SettingsGroup(title = stringResource(R.string.other_dps_title)) {
        others.forEachIndexed { index, dpId ->
            val current = dps[dpId] ?: device.cachedDps.getValue(dpId)
            val range = KnownDpRanges.sliderRange(dpId, (current as? DpValue.Integer)?.value)
            when {
                current is DpValue.Bool -> SettingsRow(
                    title = dpName(dpId, current),
                    summary = stringResource(R.string.dp_label, dpId),
                    index = index,
                    count = count,
                    checked = current.value,
                    onCheckedChange = { checked -> onSetDp(dpId, DpValue.Bool(checked)) },
                )
                current is DpValue.Integer && range != null -> RangeRow(
                    title = dpName(dpId, current),
                    raw = current.value,
                    range = range,
                    valueLabel = { raw -> raw.toString() },
                    index = index,
                    count = count,
                    onFinished = { raw -> onSetDp(dpId, DpValue.Integer(raw)) },
                )
                else -> SegmentPanel(index, count) { GenericDpRow(dpId = dpId, current = current, onSend = onSetDp) }
            }
        }
        ExpandableRow(
            title = stringResource(R.string.device_raw_dps_title),
            expanded = rawExpanded,
            onExpandedChange = { rawExpanded = it },
            index = count - 1,
            count = count,
            icon = R.drawable.ic_data_object,
        ) {
            val raw = status?.dps?.takeIf { it.isNotEmpty() } ?: device.cachedDps
            if (raw.isEmpty()) Text(stringResource(R.string.device_raw_dps_empty))
            raw.toSortedMap().forEach { (dpId, value) ->
                Row(Modifier.fillMaxWidth().padding(vertical = Space.S4)) {
                    Text(dpId.toString(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.widthIn(min = 40.dp))
                    Text(
                        value.render(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GenericDpRow(dpId: Int, current: DpValue, onSend: (Int, DpValue) -> Unit) {
    var text by rememberSaveable(current.render()) { mutableStateOf(current.render()) }
    val parsed: DpValue? = when (current) {
        is DpValue.Bool -> DpValue.Bool(text == "on" || text == "true")
        is DpValue.Integer -> text.trim().toLongOrNull()?.let { value -> DpValue.Integer(value) }
        is DpValue.Decimal -> text.trim().toDoubleOrNull()?.let { value -> DpValue.Decimal(value) }
        is DpValue.Text -> if (text.isBlank()) null else DpValue.Text(text)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S8)) {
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
        FilledTonalButton(onClick = { parsed?.let { value -> onSend(dpId, value) } }, enabled = parsed != null) {
            Text(stringResource(R.string.action_send))
        }
    }
}

@Composable
private fun DeviceInfo(device: StoredDevice, onReplaceKey: () -> Unit) {
    val unknown = stringResource(R.string.value_unknown)
    val entries = listOf(
        stringResource(R.string.device_ip_label) to device.ip,
        stringResource(R.string.device_id_label) to device.id,
        stringResource(R.string.device_product_id_label) to (device.productId ?: unknown),
        stringResource(R.string.device_mac_label) to (device.mac ?: unknown),
        stringResource(R.string.device_version_label) to device.protocolVersion.wireTag,
    )
    val count = entries.size + 1
    val colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    SettingsGroup(title = stringResource(R.string.device_info_title)) {
        entries.forEachIndexed { index, (label, value) ->
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index, count),
                colors = colors,
                overlineContent = { Text(label) },
            ) {
                Text(value, fontFamily = FontFamily.Monospace)
            }
        }
        SegmentedListItem(
            shapes = ListItemDefaults.segmentedShapes(count - 1, count),
            colors = colors,
            overlineContent = { Text(stringResource(R.string.add_local_key_label)) },
            trailingContent = { TextButton(onClick = onReplaceKey) { Text(stringResource(R.string.action_replace)) } },
        ) {
            Text(stringResource(R.string.key_stored))
        }
    }
}

@Composable
private fun TextFieldDialog(
    title: String,
    label: String,
    initial: String,
    confirm: String,
    secret: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    body: String? = null,
) {
    var value by rememberSaveable { mutableStateOf(initial) }
    var visible by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.S12)) {
                if (body != null) Text(body)
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    label = { Text(label) },
                    visualTransformation = if (secret && !visible) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = if (secret) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
                    trailingIcon = if (secret) {
                        { VisibilityToggle(visible = visible, onToggle = { visible = !visible }) }
                    } else {
                        null
                    },
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(value) }, enabled = value.isNotBlank()) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
