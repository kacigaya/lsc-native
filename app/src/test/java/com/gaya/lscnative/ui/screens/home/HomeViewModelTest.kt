package com.gaya.lscnative.ui.screens.home

import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.ImportedDevice
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.data.DeviceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = ScanCountingRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `scans at start when a device has no address`() = runTest(dispatcher) {
        repository.stored.value = listOf(device("a", ip = ""), device("b", ip = "192.168.1.20"))

        HomeViewModel(repository)
        advanceUntilIdle()

        assertEquals(1, repository.scans)
    }

    @Test
    fun `scans again when an import adds devices without an address`() = runTest(dispatcher) {
        repository.stored.value = listOf(device("b", ip = "192.168.1.20"))
        HomeViewModel(repository)
        advanceUntilIdle()
        assertEquals(0, repository.scans)

        repository.stored.value = repository.stored.value + device("c", ip = "")
        advanceUntilIdle()

        assertEquals(1, repository.scans)
    }

    private fun device(id: String, ip: String) = StoredDevice(id = id, name = id, ip = ip)

    private class ScanCountingRepository : DeviceRepository {
        val stored = MutableStateFlow<List<StoredDevice>>(emptyList())
        var scans = 0

        override val devices: Flow<List<StoredDevice>> = stored

        override fun scanResults(): Flow<DiscoveredDevice> = flow { scans++ }

        override fun deviceStatus(deviceId: String): Flow<DeviceStatus> = emptyFlow()

        override suspend fun addDevice(discovered: DiscoveredDevice, name: String, localKey: String): Result<StoredDevice> =
            Result.failure(UnsupportedOperationException())

        override suspend fun importDevices(devices: List<ImportedDevice>): Result<Int> =
            Result.failure(UnsupportedOperationException())

        override suspend fun testConnection(discovered: DiscoveredDevice, localKey: String): Result<Map<Int, DpValue>> =
            Result.failure(UnsupportedOperationException())

        override suspend fun removeDevice(deviceId: String) {}

        override suspend fun renameDevice(deviceId: String, name: String) {}

        override suspend fun replaceLocalKey(deviceId: String, localKey: String): Result<Unit> =
            Result.failure(UnsupportedOperationException())

        override suspend fun setCategory(deviceId: String, category: DeviceCategory) {}

        override suspend fun setDp(deviceId: String, dpId: Int, value: DpValue): Result<Unit> =
            Result.failure(UnsupportedOperationException())

        override suspend fun refreshDevice(deviceId: String): Result<Unit> = Result.success(Unit)
    }
}
