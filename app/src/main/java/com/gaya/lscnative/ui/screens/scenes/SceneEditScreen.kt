package com.gaya.lscnative.ui.screens.scenes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.Space
import app.kit.ui.SectionTitle
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.core.model.WeekDay
import com.gaya.lscnative.ui.components.CollectCloseEvents
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.DeviceAvatar
import com.gaya.lscnative.ui.components.KnownDpRanges
import com.gaya.lscnative.ui.components.SegmentPanel
import com.gaya.lscnative.ui.components.displayCategory
import com.gaya.lscnative.ui.components.dpName
import com.gaya.lscnative.ui.components.dpTypeLabel
import com.gaya.lscnative.ui.components.dpValueLabel
import com.gaya.lscnative.ui.components.formatMinuteOfDay
import com.gaya.lscnative.ui.components.weekdayShortLabel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SceneEditScreen(viewModel: SceneEditViewModel, showBack: Boolean, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val addAction by viewModel.addAction.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    CollectSnackbarMessages(snackbarHostState, viewModel.uiMessages)
    CollectCloseEvents(viewModel.closeEvents, onBack)
    var showDelete by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val canSave = state.name.isNotBlank() && state.actions.isNotEmpty()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(
                        text = state.name.ifBlank { stringResource(R.string.scene_edit_new_title) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (showBack) {
                        IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
                            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.action_back))
                        }
                    }
                },
                actions = {
                    Button(onClick = viewModel::save, enabled = canSave, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(R.string.action_save))
                    }
                    if (!viewModel.isNew) {
                        Box {
                            IconButton(onClick = { menuOpen = true }, shapes = IconButtonDefaults.shapes()) {
                                Icon(painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.action_more))
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_delete_scene), color = MaterialTheme.colorScheme.error) },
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
                    } else {
                        Spacer(Modifier.width(Space.S8))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.ScreenMargin, vertical = Space.S8),
            verticalArrangement = Arrangement.spacedBy(Space.S24),
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::setName,
                singleLine = true,
                label = { Text(stringResource(R.string.scene_name_label)) },
                isError = state.name.isBlank(),
                supportingText = if (state.name.isBlank()) {
                    { Text(stringResource(R.string.scene_name_support)) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
            )
            ActionsSection(
                state = state,
                devices = devices,
                onRemove = viewModel::removeAction,
                onAddAction = viewModel::startAddAction,
            )
            ScheduleSection(
                state = state,
                onEnabled = viewModel::setScheduleEnabled,
                onToggleDay = viewModel::toggleScheduleDay,
                onPickTime = { showTimePicker = true },
            )
            Spacer(Modifier.height(Space.S8))
        }
    }

    addAction?.let { action ->
        AddActionDialog(
            action = action,
            devices = devices,
            onPickDevice = viewModel::pickDevice,
            onPickDp = viewModel::pickDp,
            onManualDpChange = viewModel::setManualDpId,
            onUseManualDp = viewModel::useManualDpId,
            onBoolValue = viewModel::setBoolValue,
            onIntValue = viewModel::setIntValue,
            onDecimalValue = viewModel::setDecimalValue,
            onTextValue = viewModel::setTextValue,
            onConfirm = viewModel::confirmAddAction,
            onCancel = viewModel::cancelAddAction,
        )
    }

    if (showTimePicker) {
        TimePickerDialog(
            minuteOfDay = state.scheduleMinuteOfDay,
            onConfirm = { hour, minute ->
                showTimePicker = false
                viewModel.setScheduleTime(hour, minute)
            },
            onDismiss = { showTimePicker = false },
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.scene_delete_title)) },
            text = { Text(stringResource(R.string.scene_delete_body, state.name)) },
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
private fun ActionsSection(
    state: SceneEditUiState,
    devices: List<StoredDevice>,
    onRemove: (Int) -> Unit,
    onAddAction: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
        SettingsGroup(title = stringResource(R.string.scene_actions_title)) {
            if (state.actions.isEmpty()) {
                Text(
                    text = stringResource(R.string.scene_no_actions),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Space.S8),
                )
            }
            state.actions.forEachIndexed { index, action ->
                val device = devices.firstOrNull { it.id == action.deviceId }
                val deviceName = device?.name ?: action.deviceId
                val dpLabel = dpName(action.dpId, action.value)
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(index, state.actions.size),
                    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    leadingContent = {
                        DeviceAvatar(
                            category = device?.displayCategory() ?: DeviceCategory.OTHER,
                            on = false,
                            online = true,
                            size = 36.dp,
                        )
                    },
                    supportingContent = { Text(stringResource(R.string.action_dp_value, dpLabel, dpValueLabel(action.dpId, action.value))) },
                    trailingContent = {
                        IconButton(onClick = { onRemove(index) }, shapes = IconButtonDefaults.shapes()) {
                            Icon(
                                painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.cd_remove_action, deviceName, dpLabel),
                            )
                        }
                    },
                ) {
                    Text(deviceName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        FilledTonalButton(onClick = onAddAction, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.action_add_action))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScheduleSection(
    state: SceneEditUiState,
    onEnabled: (Boolean) -> Unit,
    onToggleDay: (WeekDay) -> Unit,
    onPickTime: () -> Unit,
) {
    val count = if (state.scheduleEnabled) 3 else 1
    SettingsGroup(title = stringResource(R.string.schedule_section_title)) {
        SettingsRow(
            title = stringResource(R.string.schedule_enabled_label),
            summary = stringResource(R.string.schedule_enabled_support),
            index = 0,
            count = count,
            checked = state.scheduleEnabled,
            onCheckedChange = onEnabled,
        )
        if (state.scheduleEnabled) {
            SegmentPanel(1, count) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.schedule_time_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onPickTime) { Text(stringResource(R.string.schedule_change_time)) }
                }
                Text(
                    formatMinuteOfDay(state.scheduleMinuteOfDay),
                    style = MaterialTheme.typography.displayMediumEmphasized,
                    modifier = Modifier.clickable(onClickLabel = stringResource(R.string.schedule_change_time), onClick = onPickTime),
                )
            }
            SegmentPanel(2, count) {
                Text(
                    stringResource(R.string.schedule_days_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                    WeekDay.entries.forEachIndexed { index, day ->
                        ToggleButton(
                            checked = day in state.scheduleDays,
                            onCheckedChange = { onToggleDay(day) },
                            shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                WeekDay.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .semantics { role = Role.Checkbox },
                        ) {
                            Text(weekdayShortLabel(day), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Text(
                    stringResource(R.string.schedule_days_support),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    minuteOfDay: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val timeState = rememberTimePickerState(
        initialHour = minuteOfDay / 60,
        initialMinute = minuteOfDay % 60,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scene_time_title)) },
        text = { TimePicker(state = timeState) },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(timeState.hour, timeState.minute) },
            ) {
                Text(stringResource(R.string.action_ok))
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
private fun AddActionDialog(
    action: AddActionState,
    devices: List<StoredDevice>,
    onPickDevice: (String) -> Unit,
    onPickDp: (Int) -> Unit,
    onManualDpChange: (String) -> Unit,
    onUseManualDp: () -> Unit,
    onBoolValue: (Boolean) -> Unit,
    onIntValue: (String) -> Unit,
    onDecimalValue: (String) -> Unit,
    onTextValue: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val device = devices.firstOrNull { it.id == action.deviceId }
    when {
        action.deviceId == null -> {
            AlertDialog(
                onDismissRequest = onCancel,
                title = { Text(stringResource(R.string.add_action_choose_device)) },
                text = {
                    Column {
                        if (devices.isEmpty()) {
                            Text(stringResource(R.string.add_action_no_devices))
                        } else {
                            devices.forEach { candidate ->
                                Text(
                                    text = candidate.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPickDevice(candidate.id) }
                                        .padding(vertical = 14.dp),
                                )
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }

        action.dpId == null -> {
            AlertDialog(
                onDismissRequest = onCancel,
                title = { Text(stringResource(R.string.add_action_choose_dp)) },
                text = {
                    Column {
                        val dps = device?.cachedDps ?: emptyMap()
                        if (dps.isEmpty()) {
                            Text(
                                text = stringResource(R.string.add_action_no_dps),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            dps.toSortedMap().forEach { (dpId, value) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPickDp(dpId) }
                                        .padding(vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = stringResource(R.string.dp_label, dpId),
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.dp_type_value,
                                                dpTypeLabel(value),
                                                value.render(),
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(Space.S8))
                        OutlinedTextField(
                            value = action.manualDpId,
                            onValueChange = onManualDpChange,
                            singleLine = true,
                            label = { Text(stringResource(R.string.add_action_manual_dp_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = onUseManualDp,
                        enabled = action.manualDpId.isNotBlank(),
                    ) {
                        Text(stringResource(R.string.add_action_use_manual_dp))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }

        else -> {
            val cached = device?.cachedDps?.get(action.dpId)
            val canConfirm = when (cached) {
                is DpValue.Integer -> action.intValue.toLongOrNull() != null
                is DpValue.Decimal -> action.decimalValue.toDoubleOrNull() != null
                is DpValue.Bool -> true
                is DpValue.Text -> action.textValue.isNotBlank()
                null -> action.textValue.isNotBlank()
            }
            AlertDialog(
                onDismissRequest = onCancel,
                title = { Text(stringResource(R.string.add_action_set_value)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
                        Text(
                            text = stringResource(R.string.dp_label, action.dpId),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        when (cached) {
                            is DpValue.Bool -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.dp_type_bool),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(checked = action.boolValue, onCheckedChange = onBoolValue)
                            }

                            is DpValue.Integer -> {
                                val range = KnownDpRanges.sliderRange(action.dpId)
                                if (range != null) {
                                    val sliderValue = (
                                        action.intValue.toFloatOrNull() ?: range.start
                                        ).coerceIn(range.start, range.endInclusive)
                                    Text(
                                        text = sliderValue.roundToInt().toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    val sliderState = remember(range) { SliderState(sliderValue, 0, range) }
                                    sliderState.value = sliderValue
                                    Slider(
                                        state = sliderState,
                                        onValueChange = { value -> onIntValue(value.roundToInt().toString()) },
                                    )
                                } else {
                                    OutlinedTextField(
                                        value = action.intValue,
                                        onValueChange = onIntValue,
                                        singleLine = true,
                                        label = { Text(stringResource(R.string.dp_value_label)) },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            is DpValue.Decimal -> OutlinedTextField(
                                value = action.decimalValue,
                                onValueChange = onDecimalValue,
                                singleLine = true,
                                label = { Text(stringResource(R.string.dp_value_label)) },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            is DpValue.Text -> OutlinedTextField(
                                value = action.textValue,
                                onValueChange = onTextValue,
                                singleLine = true,
                                label = { Text(stringResource(R.string.dp_value_label)) },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            null -> OutlinedTextField(
                                value = action.textValue,
                                onValueChange = onTextValue,
                                singleLine = true,
                                label = { Text(stringResource(R.string.dp_value_label)) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onConfirm, enabled = canConfirm) {
                        Text(stringResource(R.string.action_add))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }
    }
}
