package com.gaya.lscnative.data

import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.discovery.LanScanner
import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.ImportedDevice
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.core.tuya.LanDeviceConnection
import com.gaya.lscnative.device.DeviceSessionManager
import com.gaya.lscnative.device.MulticastLockOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transform

class DeviceRepositoryImpl(
    private val deviceStore: DeviceStore,
    private val keyVault: KeyVault,
    private val sessionManager: DeviceSessionManager,
    private val connectionFactory: (StoredDevice, String) -> LanDeviceConnection,
    private val scannerProvider: () -> LanScanner,
    private val multicastLock: MulticastLockOwner,
) : DeviceRepository {

    override val devices: Flow<List<StoredDevice>> = deviceStore.devices()

    override fun scanResults(): Flow<DiscoveredDevice> = flow {
        multicastLock.acquire()
        try {
            emitAll(scannerProvider().scan())
        } finally {
            multicastLock.release()
        }
    }.transform { discovered ->
        emit(discovered)
        refreshDeviceAddress(discovered)
    }

    private suspend fun refreshDeviceAddress(discovered: DiscoveredDevice) {
        val stored = devices.first().firstOrNull { it.id == discovered.gwId } ?: return
        val update = addressUpdate(stored, discovered, ::answersWithStoredKey) ?: return
        deviceStore.mutateDevices { list ->
            list.map { device ->
                if (device.id != update.id) {
                    device
                } else {
                    device.copy(
                        ip = update.ip,
                        protocolVersion = update.protocolVersion,
                        addressVerified = update.addressVerified,
                    )
                }
            }
        }
    }

    private suspend fun answersWithStoredKey(device: StoredDevice): Boolean {
        if (device.localKeyEncrypted.isEmpty()) return false
        val connection = try {
            connectionFactory(device, keyVault.open(device.localKeyEncrypted))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (throwable: Throwable) {
            return false
        }
        return try {
            connection.open().isSuccess
        } finally {
            runCatching { connection.close() }
        }
    }

    override fun deviceStatus(deviceId: String): Flow<DeviceStatus> = sessionManager.status(deviceId)

    override suspend fun addDevice(
        discovered: DiscoveredDevice,
        name: String,
        localKey: String,
    ): Result<StoredDevice> = try {
        val device = StoredDevice(
            id = discovered.gwId,
            name = name,
            ip = discovered.ip,
            localKeyEncrypted = keyVault.seal(localKey),
            productId = discovered.productId,
            mac = discovered.mac,
            protocolVersion = TuyaProtocolVersion.fromWire(discovered.version) ?: TuyaProtocolVersion.V3_3,
            category = DeviceCategory.OTHER,
        )
        deviceStore.mutateDevices { stored -> stored.filter { it.id != device.id } + device }
        sessionManager.invalidate(device.id)
        Result.success(device)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (throwable: Throwable) {
        Result.failure(throwable)
    }

    override suspend fun importDevices(devices: List<ImportedDevice>): Result<Int> = try {
        val existingIds = this.devices.first().map { it.id }.toSet()
        var added = 0
        for (device in devices) {
            if (device.id in existingIds) continue
            val discovered = DiscoveredDevice(
                ip = device.ip ?: "",
                gwId = device.id,
                productId = device.productId,
                mac = device.mac,
                version = device.version,
            )
            addDevice(discovered, device.name ?: device.id, device.localKey).getOrThrow()
            added++
        }
        Result.success(added)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (throwable: Throwable) {
        Result.failure(throwable)
    }

    override suspend fun testConnection(
        discovered: DiscoveredDevice,
        localKey: String,
    ): Result<Map<Int, DpValue>> {
        val probe = StoredDevice(
            id = discovered.gwId,
            name = "",
            ip = discovered.ip,
            productId = discovered.productId,
            mac = discovered.mac,
            protocolVersion = TuyaProtocolVersion.fromWire(discovered.version) ?: TuyaProtocolVersion.V3_3,
        )
        val connection = connectionFactory(probe, localKey)
        return try {
            connection.open().getOrThrow()
            connection.queryDps()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (throwable: Throwable) {
            Result.failure(throwable)
        } finally {
            runCatching { connection.close() }
        }
    }

    override suspend fun removeDevice(deviceId: String) {
        deviceStore.mutateDevices { stored -> stored.filter { it.id != deviceId } }
        sessionManager.invalidate(deviceId)
    }

    override suspend fun renameDevice(deviceId: String, name: String) {
        deviceStore.mutateDevices { stored ->
            stored.map { device -> if (device.id == deviceId) device.copy(name = name) else device }
        }
    }

    override suspend fun replaceLocalKey(deviceId: String, localKey: String): Result<Unit> = try {
        val device = devices.first().firstOrNull { it.id == deviceId }
            ?: throw IllegalStateException("device not stored: $deviceId")
        val probe = DiscoveredDevice(
            ip = device.ip,
            gwId = device.id,
            productId = device.productId,
            mac = device.mac,
            version = device.protocolVersion.wireTag,
        )
        testConnection(probe, localKey).getOrThrow()
        val sealed = keyVault.seal(localKey)
        deviceStore.mutateDevices { stored ->
            stored.map { candidate -> if (candidate.id == deviceId) candidate.copy(localKeyEncrypted = sealed) else candidate }
        }
        sessionManager.reconnect(deviceId)
        Result.success(Unit)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (throwable: Throwable) {
        Result.failure(throwable)
    }

    override suspend fun setCategory(deviceId: String, category: DeviceCategory) {
        deviceStore.mutateDevices { stored ->
            stored.map { device -> if (device.id == deviceId) device.copy(category = category) else device }
        }
    }

    override suspend fun setDp(deviceId: String, dpId: Int, value: DpValue): Result<Unit> =
        sessionManager.send(deviceId, dpId, value)

    override suspend fun refreshDevice(deviceId: String): Result<Unit> =
        sessionManager.query(deviceId).map { }
}

internal suspend fun addressUpdate(
    stored: StoredDevice,
    discovered: DiscoveredDevice,
    answersWithStoredKey: suspend (StoredDevice) -> Boolean,
): StoredDevice? {
    val version = TuyaProtocolVersion.fromWire(discovered.version)
    if (version == TuyaProtocolVersion.V3_1) return null
    val announced = stored.copy(ip = discovered.ip, protocolVersion = version ?: stored.protocolVersion)
    if (announced.ip == stored.ip && announced.protocolVersion == stored.protocolVersion) return null
    val verified = answersWithStoredKey(announced)
    if (!verified && stored.addressVerified && stored.ip.isNotBlank()) return null
    return announced.copy(addressVerified = verified)
}
