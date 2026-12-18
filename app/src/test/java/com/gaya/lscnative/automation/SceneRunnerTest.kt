package com.gaya.lscnative.automation

import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.ImportedDevice
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.SceneAction
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.data.DeviceRepository
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SceneRunnerTest {

    private class FakeDeviceRepository(
        private val failingDeviceIds: Set<String> = emptySet(),
        private val throwingDeviceIds: Set<String> = emptySet(),
        private val hangingDeviceIds: Set<String> = emptySet(),
    ) : DeviceRepository {
        val attempted = mutableListOf<SceneAction>()

        override val devices: Flow<List<StoredDevice>> = emptyFlow()

        override fun scanResults(): Flow<DiscoveredDevice> = emptyFlow()

        override fun deviceStatus(deviceId: String): Flow<DeviceStatus> = emptyFlow()

        override suspend fun addDevice(
            discovered: DiscoveredDevice,
            name: String,
            localKey: String,
        ): Result<StoredDevice> = Result.failure(UnsupportedOperationException("not implemented"))

        override suspend fun importDevices(
            devices: List<ImportedDevice>,
        ): Result<Int> = Result.failure(UnsupportedOperationException("not implemented"))

        override suspend fun testConnection(
            discovered: DiscoveredDevice,
            localKey: String,
        ): Result<Map<Int, DpValue>> = Result.failure(UnsupportedOperationException("not implemented"))

        override suspend fun removeDevice(deviceId: String) {}

        override suspend fun renameDevice(deviceId: String, name: String) {}

        override suspend fun replaceLocalKey(deviceId: String, localKey: String): Result<Unit> =
            Result.failure(UnsupportedOperationException())

        override suspend fun setCategory(deviceId: String, category: DeviceCategory) {}

        override suspend fun setDp(deviceId: String, dpId: Int, value: DpValue): Result<Unit> {
            attempted += SceneAction(deviceId, dpId, value)
            if (deviceId in throwingDeviceIds) throw IllegalStateException("device offline")
            if (deviceId in hangingDeviceIds) awaitCancellation()
            return if (deviceId in failingDeviceIds) {
                Result.failure(IllegalStateException("rejected"))
            } else {
                Result.success(Unit)
            }
        }

        override suspend fun refreshDevice(deviceId: String): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun `counts every successful action`() = runTest {
        val repository = FakeDeviceRepository()
        val scene = Scene(
            id = "scene-1",
            name = "Evening",
            actions = listOf(
                SceneAction("lamp", 1, DpValue.Bool(true)),
                SceneAction("plug", 2, DpValue.Integer(25)),
                SceneAction("strip", 20, DpValue.Text("warm")),
            ),
        )
        val result = SceneRunner(repository).run(scene)
        assertEquals(3, result.getOrThrow())
        assertEquals(3, repository.attempted.size)
    }

    @Test
    fun `single failure does not stop remaining actions`() = runTest {
        val repository = FakeDeviceRepository(failingDeviceIds = setOf("plug"))
        val scene = Scene(
            id = "scene-1",
            name = "Evening",
            actions = listOf(
                SceneAction("lamp", 1, DpValue.Bool(true)),
                SceneAction("plug", 2, DpValue.Integer(25)),
                SceneAction("strip", 20, DpValue.Decimal(0.5)),
            ),
        )
        val result = SceneRunner(repository).run(scene)
        assertEquals(2, result.getOrThrow())
        assertEquals(listOf("lamp", "plug", "strip"), repository.attempted.map { it.deviceId })
    }

    @Test
    fun `throwing repository call does not stop remaining actions`() = runTest {
        val repository = FakeDeviceRepository(throwingDeviceIds = setOf("plug"))
        val scene = Scene(
            id = "scene-1",
            name = "Evening",
            actions = listOf(
                SceneAction("plug", 2, DpValue.Integer(25)),
                SceneAction("lamp", 1, DpValue.Bool(true)),
            ),
        )
        val result = SceneRunner(repository).run(scene)
        assertEquals(1, result.getOrThrow())
        assertEquals(listOf("plug", "lamp"), repository.attempted.map { it.deviceId })
    }

    @Test
    fun `timeout keeps the actions that already succeeded`() = runTest {
        val repository = FakeDeviceRepository(hangingDeviceIds = setOf("strip"))
        val scene = Scene(
            id = "scene-1",
            name = "Evening",
            actions = listOf(
                SceneAction("lamp", 1, DpValue.Bool(true)),
                SceneAction("strip", 1, DpValue.Bool(true)),
                SceneAction("plug", 1, DpValue.Bool(true)),
            ),
        )
        val result = SceneRunner(repository).run(scene)
        assertEquals(2, result.getOrThrow())
    }

    @Test
    fun `scene without actions succeeds with zero count`() = runTest {
        val result = SceneRunner(FakeDeviceRepository()).run(Scene(id = "scene-1", name = "Empty"))
        assertEquals(0, result.getOrThrow())
    }
}
