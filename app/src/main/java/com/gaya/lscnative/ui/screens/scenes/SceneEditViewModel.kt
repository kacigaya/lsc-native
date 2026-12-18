package com.gaya.lscnative.ui.screens.scenes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.SceneAction
import com.gaya.lscnative.core.model.Schedule
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.core.model.WeekDay
import com.gaya.lscnative.data.DeviceRepository
import com.gaya.lscnative.data.SceneRepository
import com.gaya.lscnative.ui.components.KnownDpRanges
import com.gaya.lscnative.ui.components.SnackbarMessage
import java.util.UUID
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditableAction(
    val deviceId: String,
    val dpId: Int,
    val value: DpValue,
)

data class AddActionState(
    val deviceId: String? = null,
    val dpId: Int? = null,
    val manualDpId: String = "",
    val boolValue: Boolean = true,
    val intValue: String = "",
    val decimalValue: String = "",
    val textValue: String = "",
)

data class SceneEditUiState(
    val name: String = "",
    val actions: List<EditableAction> = emptyList(),
    val scheduleEnabled: Boolean = false,
    val scheduleMinuteOfDay: Int = 8 * 60,
    val scheduleDays: Set<WeekDay> = emptySet(),
)

class SceneEditViewModel(
    private val sceneRepository: SceneRepository,
    deviceRepository: DeviceRepository,
    private val sceneId: String?,
) : ViewModel() {

    private val name = MutableStateFlow("")
    private val actions = MutableStateFlow<List<EditableAction>>(emptyList())
    private val scheduleEnabled = MutableStateFlow(false)
    private val scheduleMinuteOfDay = MutableStateFlow(8 * 60)
    private val scheduleDays = MutableStateFlow<Set<WeekDay>>(emptySet())
    private val addActionState = MutableStateFlow<AddActionState?>(null)
    private val messages = Channel<SnackbarMessage>(Channel.BUFFERED)
    private val close = Channel<Unit>(Channel.BUFFERED)

    val uiMessages: Flow<SnackbarMessage> = messages.receiveAsFlow()
    val closeEvents: Flow<Unit> = close.receiveAsFlow()
    val addAction: StateFlow<AddActionState?> = addActionState.asStateFlow()
    val devices: StateFlow<List<StoredDevice>> = deviceRepository.devices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<SceneEditUiState> = combine(
        name,
        actions,
        scheduleEnabled,
        scheduleMinuteOfDay,
        scheduleDays,
    ) { sceneName, sceneActions, enabled, minute, days ->
        SceneEditUiState(
            name = sceneName,
            actions = sceneActions,
            scheduleEnabled = enabled,
            scheduleMinuteOfDay = minute,
            scheduleDays = days,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SceneEditUiState())

    val isNew: Boolean
        get() = sceneId == null

    private val savedId = sceneId ?: UUID.randomUUID().toString()
    private var saving = false

    init {
        if (sceneId != null) {
            viewModelScope.launch {
                try {
                    val scene = sceneRepository.scenes.first().firstOrNull { it.id == sceneId }
                    if (scene == null) {
                        close.send(Unit)
                        return@launch
                    }
                    name.value = scene.name
                    actions.value = scene.actions.map { action ->
                        EditableAction(action.deviceId, action.dpId, action.value)
                    }
                    scene.schedule?.let { schedule ->
                        scheduleEnabled.value = true
                        scheduleMinuteOfDay.value = schedule.minuteOfDay
                        scheduleDays.value = schedule.days
                    }
                } catch (error: Exception) {
                    messages.send(SnackbarMessage(R.string.scene_save_failed, listOf(error.message ?: "")))
                }
            }
        }
    }

    fun setName(value: String) {
        name.value = value
    }

    fun removeAction(index: Int) {
        actions.update { current -> current.filterIndexed { i, _ -> i != index } }
    }

    fun setScheduleEnabled(enabled: Boolean) {
        scheduleEnabled.value = enabled
    }

    fun setScheduleTime(hour: Int, minute: Int) {
        scheduleMinuteOfDay.value = hour * 60 + minute
    }

    fun toggleScheduleDay(day: WeekDay) {
        scheduleDays.update { days -> if (day in days) days - day else days + day }
    }

    fun startAddAction() {
        addActionState.value = AddActionState(deviceId = devices.value.firstOrNull()?.id)
    }

    fun cancelAddAction() {
        addActionState.value = null
    }

    fun pickDevice(deviceId: String) {
        addActionState.update { state -> state?.copy(deviceId = deviceId, dpId = null) }
    }

    fun pickDp(dpId: Int) {
        val state = addActionState.value ?: return
        val device = devices.value.firstOrNull { it.id == state.deviceId }
        val cached = device?.cachedDps?.get(dpId)
        addActionState.value = state.copy(
            dpId = dpId,
            boolValue = (cached as? DpValue.Bool)?.value ?: true,
            intValue = (cached as? DpValue.Integer)?.value?.let { value -> clampToSlider(dpId, value) }?.toString() ?: "",
            decimalValue = (cached as? DpValue.Decimal)?.value?.toString() ?: "",
            textValue = (cached as? DpValue.Text)?.value ?: "",
        )
    }

    private fun clampToSlider(dpId: Int, value: Long): Long {
        val range = KnownDpRanges.sliderRange(dpId) ?: return value
        return value.coerceIn(range.start.toLong(), range.endInclusive.toLong())
    }

    fun setManualDpId(value: String) {
        addActionState.update { state -> state?.copy(manualDpId = value) }
    }

    fun useManualDpId() {
        val state = addActionState.value ?: return
        val dpId = state.manualDpId.trim().toIntOrNull() ?: return
        if (dpId !in 1..999) return
        addActionState.value = state.copy(
            dpId = dpId,
            boolValue = false,
            intValue = "",
            decimalValue = "",
            textValue = "",
        )
    }

    fun setBoolValue(value: Boolean) {
        addActionState.update { state -> state?.copy(boolValue = value) }
    }

    fun setIntValue(value: String) {
        addActionState.update { state -> state?.copy(intValue = value) }
    }

    fun setDecimalValue(value: String) {
        addActionState.update { state -> state?.copy(decimalValue = value) }
    }

    fun setTextValue(value: String) {
        addActionState.update { state -> state?.copy(textValue = value) }
    }

    fun confirmAddAction() {
        val state = addActionState.value ?: return
        val deviceId = state.deviceId ?: return
        val dpId = state.dpId ?: return
        val device = devices.value.firstOrNull { it.id == deviceId }
        val cached = device?.cachedDps?.get(dpId)
        val value = when (cached) {
            is DpValue.Bool -> DpValue.Bool(state.boolValue)
            is DpValue.Integer -> state.intValue.toLongOrNull()?.let { DpValue.Integer(it) } ?: return
            is DpValue.Decimal -> state.decimalValue.toDoubleOrNull()?.let { DpValue.Decimal(it) } ?: return
            is DpValue.Text -> DpValue.Text(state.textValue)
            null -> parseRawValue(state.textValue) ?: return
        }
        actions.update { current -> current + EditableAction(deviceId, dpId, value) }
        addActionState.value = null
    }

    private fun parseRawValue(raw: String): DpValue? = when (raw.trim().lowercase()) {
        "true", "on" -> DpValue.Bool(true)
        "false", "off" -> DpValue.Bool(false)
        else -> raw.toLongOrNull()?.let { DpValue.Integer(it) }
            ?: raw.toDoubleOrNull()?.let { DpValue.Decimal(it) }
            ?: raw.trim().takeIf { it.isNotEmpty() }?.let { DpValue.Text(it) }
    }

    fun save() {
        val trimmedName = name.value.trim()
        if (trimmedName.isEmpty() || actions.value.isEmpty() || saving) return
        saving = true
        viewModelScope.launch {
            try {
                if (sceneId != null && sceneRepository.scenes.first().none { it.id == sceneId }) {
                    close.send(Unit)
                    return@launch
                }
                val schedule = if (scheduleEnabled.value) {
                    Schedule(scheduleMinuteOfDay.value, scheduleDays.value)
                } else {
                    null
                }
                sceneRepository.upsertScene(
                    Scene(
                        id = savedId,
                        name = trimmedName,
                        actions = actions.value.map { action ->
                            SceneAction(action.deviceId, action.dpId, action.value)
                        },
                        schedule = schedule,
                    ),
                )
                close.send(Unit)
            } catch (error: Exception) {
                saving = false
                messages.send(SnackbarMessage(R.string.scene_save_failed, listOf(error.message ?: "")))
            }
        }
    }

    fun delete() {
        val id = sceneId ?: return
        viewModelScope.launch {
            sceneRepository.deleteScene(id)
            close.send(Unit)
        }
    }
}
