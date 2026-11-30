package com.gaya.lscnative.ui.screens.adddevice

import com.gaya.lscnative.R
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddDeviceViewModelImportTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `import passes parsed devices and reports added and skipped counts`() = runTest(dispatcher) {
        repository.importResult = Result.success(1)
        val json = """
            {"devices": [
                {"id": "dev1", "name": "Light 1", "localKey": "key1"},
                {"id": "dev2", "localKey": "key2"}
            ]}
        """.trimIndent()
        val viewModel = AddDeviceViewModel(repository)
        advanceUntilIdle()

        viewModel.importDevices(json)
        advanceUntilIdle()

        assertEquals(listOf("dev1", "dev2"), repository.imported.single().map { it.id })
        val message = viewModel.uiMessages.first()
        assertEquals(R.string.import_result, message.resId)
        assertEquals(listOf(1, 1), message.args)
    }

    @Test
    fun `import reports a parse failure and touches no storage`() = runTest(dispatcher) {
        val viewModel = AddDeviceViewModel(repository)
        advanceUntilIdle()

        viewModel.importDevices("""{"devices": []}""")
        advanceUntilIdle()

        assertTrue(repository.imported.isEmpty())
        val message = viewModel.uiMessages.first()
        assertEquals(R.string.import_failed, message.resId)
    }

    @Test
    fun `import reports an unreadable file`() = runTest(dispatcher) {
        val viewModel = AddDeviceViewModel(repository)
        advanceUntilIdle()

        viewModel.importDevices(null)
        advanceUntilIdle()

        assertTrue(repository.imported.isEmpty())
        assertEquals(R.string.import_unreadable, viewModel.uiMessages.first().resId)
    }

    private class FakeRepository : DeviceRepository {
        val imported = mutableListOf<List<ImportedDevice>>()
        var importResult: Result<Int> = Result.success(0)
        private val storedDevices = MutableStateFlow<List<StoredDevice>>(emptyList())

        override val devices: Flow<List<StoredDevice>> = storedDevices

        override fun scanResults(): Flow<DiscoveredDevice> = emptyFlow()

        override fun deviceStatus(deviceId: String): Flow<DeviceStatus> = emptyFlow()

        override suspend fun addDevice(
            discovered: DiscoveredDevice,
            name: String,
            localKey: String,
        ): Result<StoredDevice> = Result.failure(UnsupportedOperationException())

        override suspend fun importDevices(devices: List<ImportedDevice>): Result<Int> {
            imported += devices
            return importResult
        }

        override suspend fun testConnection(
            discovered: DiscoveredDevice,
            localKey: String,
        ): Result<Map<Int, DpValue>> = Result.failure(UnsupportedOperationException())

        override suspend fun removeDevice(deviceId: String) {}

        override suspend fun renameDevice(deviceId: String, name: String) {}

        override suspend fun setCategory(deviceId: String, category: DeviceCategory) {}

        override suspend fun setDp(deviceId: String, dpId: Int, value: DpValue): Result<Unit> =
            Result.failure(UnsupportedOperationException())

        override suspend fun refreshDevice(deviceId: String): Result<Unit> =
            Result.failure(UnsupportedOperationException())
    }
}
