package com.gaya.lscnative.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.data.DeviceRepository
import com.gaya.lscnative.ui.components.SnackbarMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val devices: List<StoredDevice> = emptyList(),
    val statuses: Map<String, DeviceStatus> = emptyMap(),
    val scanning: Boolean = false,
    val pendingPower: Map<String, Boolean> = emptyMap(),
)

class HomeViewModel(private val deviceRepository: DeviceRepository) : ViewModel() {

    private val scanning = MutableStateFlow(false)
    private val pendingPower = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val messages = Channel<SnackbarMessage>(Channel.BUFFERED)
    val uiMessages: Flow<SnackbarMessage> = messages.receiveAsFlow()

    @OptIn(FlowPreview::class)
    val uiState: StateFlow<HomeUiState> = combine(
        deviceRepository.devices,
        deviceRepository.devices
            .map { devices -> devices.map { device -> device.id } }
            .distinctUntilChanged()
            .flatMapLatest { deviceIds -> statusesFor(deviceIds) },
        scanning,
        pendingPower,
    ) { devices, statuses, isScanning, pending ->
        HomeUiState(
            devices = devices.sortedBy { device -> device.name.lowercase() },
            statuses = statuses,
            scanning = isScanning,
            pendingPower = pending,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch {
            deviceRepository.devices
                .map { devices -> devices.filter { device -> device.ip.isBlank() }.map { device -> device.id }.toSet() }
                .distinctUntilChanged()
                .filter { unresolved -> unresolved.isNotEmpty() }
                .collect { rescan() }
        }
    }

    private fun statusesFor(deviceIds: List<String>): Flow<Map<String, DeviceStatus>> {
        if (deviceIds.isEmpty()) return flowOf(emptyMap())
        val statusFlows = deviceIds.map { deviceId -> deviceRepository.deviceStatus(deviceId) }
        return combine(statusFlows) { statuses -> statuses.associate { status -> status.deviceId to status } }
    }

    fun togglePower(deviceId: String, dpId: Int, on: Boolean) {
        pendingPower.update { pending -> pending + (deviceId to on) }
        viewModelScope.launch {
            val result = deviceRepository.setDp(deviceId, dpId, DpValue.Bool(on))
            pendingPower.update { pending -> if (pending[deviceId] == on) pending - deviceId else pending }
            result.onFailure { error ->
                messages.send(SnackbarMessage(R.string.command_failed, listOf(error.message ?: "")))
            }
        }
    }

    fun rescan() {
        if (scanning.value) return
        scanning.value = true
        viewModelScope.launch {
            try {
                deviceRepository.scanResults().collect { }
            } catch (error: Exception) {
                messages.send(SnackbarMessage(R.string.scan_failed, listOf(error.message ?: "")))
            } finally {
                scanning.value = false
            }
        }
    }
}
