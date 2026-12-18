package com.gaya.lscnative.ui.screens.device

import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.ImportedDevice
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.data.DeviceRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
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
class DeviceViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `an earlier reply keeps the newer pending value`() = runTest(dispatcher) {
        val repository = GatedRepository()
        val viewModel = DeviceViewModel("lamp", repository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        backgroundScope.launch { viewModel.uiMessages.collect {} }

        viewModel.setDp(22, DpValue.Integer(300))
        viewModel.setDp(22, DpValue.Integer(500))
        advanceUntilIdle()
        repository.replies[0].complete(Unit)
        advanceUntilIdle()

        assertEquals(DpValue.Integer(500), viewModel.uiState.value.pending[22])

        repository.replies[1].complete(Unit)
        advanceUntilIdle()

        assertEquals(null, viewModel.uiState.value.pending[22])
    }

    private class GatedRepository : DeviceRepository {
        val replies = mutableListOf<CompletableDeferred<Unit>>()

        override val devices: Flow<List<StoredDevice>> = flowOf(emptyList())

        override fun scanResults(): Flow<DiscoveredDevice> = emptyFlow()

        override fun deviceStatus(deviceId: String): Flow<DeviceStatus> =
            flowOf(DeviceStatus(deviceId, online = true, dps = emptyMap()))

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

        override suspend fun setDp(deviceId: String, dpId: Int, value: DpValue): Result<Unit> {
            val reply = CompletableDeferred<Unit>()
            replies += reply
            reply.await()
            return Result.success(Unit)
        }

        override suspend fun refreshDevice(deviceId: String): Result<Unit> = Result.success(Unit)
    }
}
