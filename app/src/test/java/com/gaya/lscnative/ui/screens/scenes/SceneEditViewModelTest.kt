package com.gaya.lscnative.ui.screens.scenes

import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.ImportedDevice
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.SceneAction
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.data.DeviceRepository
import com.gaya.lscnative.data.SceneRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
class SceneEditViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val scenes = FakeSceneRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `editing a missing scene closes the editor`() = runTest(dispatcher) {
        val viewModel = SceneEditViewModel(scenes, NoDevices, "gone")
        advanceUntilIdle()

        viewModel.closeEvents.first()
        assertTrue(scenes.upserted.isEmpty())
    }

    @Test
    fun `saving a scene deleted after loading does not recreate it`() = runTest(dispatcher) {
        scenes.stored.value = listOf(sceneOf("s1"))
        val viewModel = SceneEditViewModel(scenes, NoDevices, "s1")
        advanceUntilIdle()
        scenes.stored.value = emptyList()

        viewModel.save()
        advanceUntilIdle()

        viewModel.closeEvents.first()
        assertTrue(scenes.upserted.isEmpty())
    }

    @Test
    fun `a double tap on save stores the scene once`() = runTest(dispatcher) {
        scenes.stored.value = listOf(sceneOf("s1"))
        scenes.gate = CompletableDeferred()
        val viewModel = SceneEditViewModel(scenes, NoDevices, "s1")
        advanceUntilIdle()

        viewModel.save()
        advanceUntilIdle()
        viewModel.save()
        scenes.gate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("s1"), scenes.upserted.map { it.id })
    }

    private fun sceneOf(id: String) = Scene(
        id = id,
        name = "Morning",
        actions = listOf(SceneAction("lamp", 20, DpValue.Bool(true))),
    )

    private class FakeSceneRepository : SceneRepository {
        val stored = MutableStateFlow<List<Scene>>(emptyList())
        val upserted = mutableListOf<Scene>()
        var gate: CompletableDeferred<Unit>? = null

        override val scenes: Flow<List<Scene>> = stored

        override suspend fun upsertScene(scene: Scene) {
            gate?.await()
            upserted += scene
        }

        override suspend fun deleteScene(sceneId: String) {}

        override suspend fun runScene(sceneId: String): Result<Int> = Result.success(0)
    }

    private object NoDevices : DeviceRepository {
        override val devices: Flow<List<StoredDevice>> = flowOf(emptyList())

        override fun scanResults(): Flow<DiscoveredDevice> = emptyFlow()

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
