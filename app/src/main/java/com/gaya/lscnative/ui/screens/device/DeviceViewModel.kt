package com.gaya.lscnative.ui.screens.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.data.DeviceRepository
import com.gaya.lscnative.ui.components.SnackbarMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeviceUiState(
    val device: StoredDevice? = null,
    val status: DeviceStatus? = null,
    val pending: Map<Int, DpValue> = emptyMap(),
)

class DeviceViewModel(
    private val deviceId: String,
    private val deviceRepository: DeviceRepository,
) : ViewModel() {

    private val pending = MutableStateFlow<Map<Int, DpValue>>(emptyMap())
    private val latestRequest = mutableMapOf<Int, Long>()
    private var requestCount = 0L
    private val messages = Channel<SnackbarMessage>(Channel.BUFFERED)
    val uiMessages: Flow<SnackbarMessage> = messages.receiveAsFlow()
    private val close = Channel<Unit>(Channel.BUFFERED)
    val closeEvents: Flow<Unit> = close.receiveAsFlow()

    val uiState: StateFlow<DeviceUiState> = combine(
        deviceRepository.devices.map { devices -> devices.firstOrNull { it.id == deviceId } },
        deviceRepository.deviceStatus(deviceId),
        pending,
    ) { device, status, pendingValues ->
        DeviceUiState(device, status, pendingValues)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeviceUiState())

    fun setDp(dpId: Int, value: DpValue) {
        pending.update { values -> values + (dpId to value) }
        val request = ++requestCount
        latestRequest[dpId] = request
        viewModelScope.launch {
            val result = deviceRepository.setDp(deviceId, dpId, value)
            if (latestRequest.remove(dpId, request)) pending.update { values -> values - dpId }
            result.fold(
                onSuccess = { messages.send(SnackbarMessage(R.string.command_sent)) },
                onFailure = { error ->
                    messages.send(SnackbarMessage(R.string.command_failed, listOf(error.message ?: "")))
                },
            )
        }
    }

    fun rename(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            deviceRepository.renameDevice(deviceId, name.trim())
            messages.send(SnackbarMessage(R.string.device_renamed))
        }
    }

    fun replaceLocalKey(localKey: String) {
        val key = localKey.trim()
        if (key.isEmpty()) return
        viewModelScope.launch {
            deviceRepository.replaceLocalKey(deviceId, key).fold(
                onSuccess = { messages.send(SnackbarMessage(R.string.key_replaced)) },
                onFailure = { error ->
                    messages.send(SnackbarMessage(R.string.key_replace_failed, listOf(error.message ?: "")))
                },
            )
        }
    }

    fun delete() {
        viewModelScope.launch {
            deviceRepository.removeDevice(deviceId)
            close.send(Unit)
        }
    }
}
