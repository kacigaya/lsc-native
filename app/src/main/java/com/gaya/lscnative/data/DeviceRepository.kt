package com.gaya.lscnative.data

import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.ImportedDevice
import com.gaya.lscnative.core.model.StoredDevice
import kotlinx.coroutines.flow.Flow

interface DeviceRepository {
    val devices: Flow<List<StoredDevice>>

    fun scanResults(): Flow<DiscoveredDevice>

    fun deviceStatus(deviceId: String): Flow<DeviceStatus>

    suspend fun addDevice(
        discovered: DiscoveredDevice,
        name: String,
        localKey: String,
    ): Result<StoredDevice>

    suspend fun importDevices(devices: List<ImportedDevice>): Result<Int>

    suspend fun testConnection(
        discovered: DiscoveredDevice,
        localKey: String,
    ): Result<Map<Int, DpValue>>

    suspend fun removeDevice(deviceId: String)

    suspend fun renameDevice(deviceId: String, name: String)

    suspend fun replaceLocalKey(deviceId: String, localKey: String): Result<Unit>

    suspend fun setCategory(deviceId: String, category: com.gaya.lscnative.core.model.DeviceCategory)

    suspend fun setDp(deviceId: String, dpId: Int, value: DpValue): Result<Unit>

    suspend fun refreshDevice(deviceId: String): Result<Unit>
}
