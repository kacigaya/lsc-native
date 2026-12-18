package com.gaya.lscnative.ui.screens.adddevice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gaya.lscnative.R
import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.export.VendorAccountExporter
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.parseDeviceImport
import com.gaya.lscnative.data.DeviceRepository
import com.gaya.lscnative.ui.components.SnackbarMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddDeviceUiState(
    val found: List<DiscoveredDevice> = emptyList(),
    val savedIds: Set<String> = emptySet(),
    val savedIps: Set<String> = emptySet(),
    val selected: DiscoveredDevice? = null,
    val name: String = "",
    val localKey: String = "",
    val manualIp: String = "",
    val manualDeviceId: String = "",
    val manualVersion: TuyaProtocolVersion = TuyaProtocolVersion.V3_3,
    val scanning: Boolean = true,
    val testing: Boolean = false,
    val testDps: Map<Int, DpValue>? = null,
    val testError: String? = null,
    val adding: Boolean = false,
    val accountEmail: String = "",
    val accountPassword: String = "",
    val accountImporting: Boolean = false,
    val accountError: String? = null,
)

class AddDeviceViewModel(
    private val deviceRepository: DeviceRepository,
    private val accountExporter: VendorAccountExporter,
) : ViewModel() {

    private val uiState = MutableStateFlow(AddDeviceUiState())
    private val messages = Channel<SnackbarMessage>(Channel.BUFFERED)
    val uiMessages: Flow<SnackbarMessage> = messages.receiveAsFlow()
    private val close = Channel<Unit>(Channel.BUFFERED)
    val closeEvents: Flow<Unit> = close.receiveAsFlow()
    private val accountImported = Channel<Unit>(Channel.BUFFERED)
    val accountImportedEvents: Flow<Unit> = accountImported.receiveAsFlow()
    private var scanJob: Job? = null

    val state: StateFlow<AddDeviceUiState> = combine(
        uiState,
        deviceRepository.devices,
    ) { current, devices ->
        current.copy(
            savedIds = devices.map { device -> device.id }.toSet(),
            savedIps = devices.map { device -> device.ip }.toSet(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddDeviceUiState())

    init {
        rescan()
    }

    fun rescan() {
        if (scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            uiState.update { it.copy(scanning = true) }
            try {
                deviceRepository.scanResults().collect { discovered ->
                    uiState.update { current ->
                        val others = current.found.filterNot { it.gwId == discovered.gwId }
                        current.copy(found = others + discovered)
                    }
                }
            } catch (error: Exception) {
                messages.send(SnackbarMessage(R.string.scan_failed, listOf(error.message ?: "")))
            } finally {
                uiState.update { it.copy(scanning = false) }
            }
        }
    }

    fun setName(value: String) {
        uiState.update { it.copy(name = value) }
    }

    fun setLocalKey(value: String) {
        uiState.update { it.copy(localKey = value, testDps = null, testError = null) }
    }

    fun setManualIp(value: String) {
        uiState.update { it.copy(manualIp = value) }
    }

    fun setManualDeviceId(value: String) {
        uiState.update { it.copy(manualDeviceId = value) }
    }

    fun setManualVersion(version: TuyaProtocolVersion) {
        uiState.update { it.copy(manualVersion = version) }
    }

    fun setAccountEmail(value: String) {
        uiState.update { it.copy(accountEmail = value, accountError = null) }
    }

    fun setAccountPassword(value: String) {
        uiState.update { it.copy(accountPassword = value, accountError = null) }
    }

    fun importFromAccount() {
        val current = uiState.value
        val email = current.accountEmail.trim()
        if (email.isEmpty() || current.accountPassword.isEmpty()) return
        if (current.accountImporting) return
        viewModelScope.launch {
            uiState.update { it.copy(accountImporting = true, accountPassword = "", accountError = null) }
            val exported = accountExporter.exportDevices(email, current.accountPassword).getOrElse { error ->
                uiState.update { it.copy(accountImporting = false, accountError = error.message.orEmpty()) }
                messages.send(SnackbarMessage(R.string.import_account_failed, listOf(error.message ?: "")))
                return@launch
            }
            deviceRepository.importDevices(exported).fold(
                onSuccess = { added ->
                    uiState.update { it.copy(accountImporting = false) }
                    accountImported.send(Unit)
                    messages.send(SnackbarMessage(R.plurals.import_result, listOf(added, exported.size - added), added))
                },
                onFailure = { error ->
                    uiState.update { it.copy(accountImporting = false, accountError = error.message.orEmpty()) }
                    messages.send(SnackbarMessage(R.string.import_failed, listOf(error.message ?: "")))
                },
            )
        }
    }

    fun selectDevice(discovered: DiscoveredDevice) {
        uiState.update {
            it.copy(
                selected = discovered,
                name = discovered.productId ?: discovered.gwId,
                localKey = "",
                testDps = null,
                testError = null,
            )
        }
    }

    fun clearSelection() {
        uiState.update { it.copy(selected = null, testDps = null, testError = null) }
    }

    fun useManualDevice() {
        val ip = uiState.value.manualIp.trim()
        val id = uiState.value.manualDeviceId.trim()
        if (ip.isEmpty() || id.isEmpty()) return
        selectDevice(
            DiscoveredDevice(
                ip = ip,
                gwId = id,
                version = uiState.value.manualVersion.wireTag,
            ),
        )
    }

    fun importDevices(json: String?) {
        if (json == null) {
            viewModelScope.launch { messages.send(SnackbarMessage(R.string.import_unreadable)) }
            return
        }
        val parsed = parseDeviceImport(json).getOrElse { error ->
            viewModelScope.launch {
                messages.send(SnackbarMessage(R.string.import_failed, listOf(error.message ?: "")))
            }
            return
        }
        viewModelScope.launch {
            deviceRepository.importDevices(parsed).fold(
                onSuccess = { added ->
                    messages.send(
                        SnackbarMessage(R.plurals.import_result, listOf(added, parsed.size - added), added),
                    )
                },
                onFailure = { error ->
                    messages.send(SnackbarMessage(R.string.import_failed, listOf(error.message ?: "")))
                },
            )
        }
    }

    fun testConnection() {
        val selectedDevice = uiState.value.selected ?: return
        val localKey = uiState.value.localKey.trim()
        if (localKey.isEmpty() || uiState.value.testing) return
        viewModelScope.launch {
            uiState.update { it.copy(testing = true, testError = null) }
            val result = deviceRepository.testConnection(selectedDevice, localKey)
            uiState.update { current ->
                if (current.selected != selectedDevice || current.localKey.trim() != localKey) {
                    return@update current.copy(testing = false)
                }
                result.fold(
                    onSuccess = { dps -> current.copy(testing = false, testDps = dps, testError = null) },
                    onFailure = { error ->
                        current.copy(testing = false, testDps = null, testError = error.message ?: "")
                    },
                )
            }
        }
    }

    fun addDevice() {
        val current = uiState.value
        val selectedDevice = current.selected
        if (selectedDevice == null || current.testDps == null || current.adding) return
        if (current.name.isBlank() || current.localKey.isBlank()) return
        viewModelScope.launch {
            uiState.update { it.copy(adding = true) }
            deviceRepository
                .addDevice(selectedDevice, current.name.trim(), current.localKey.trim())
                .fold(
                    onSuccess = {
                        uiState.update { it.copy(adding = false, localKey = "") }
                        messages.send(SnackbarMessage(R.string.add_device_added))
                        close.send(Unit)
                    },
                    onFailure = { error ->
                        uiState.update { it.copy(adding = false) }
                        messages.send(
                            SnackbarMessage(R.string.add_device_failed, listOf(error.message ?: "")),
                        )
                    },
                )
        }
    }
}
