package com.gaya.lscnative.automation

import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.data.DeviceRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

class SceneRunner(private val deviceRepository: DeviceRepository) {

    suspend fun run(scene: Scene): Result<Int> {
        if (scene.actions.isEmpty()) return Result.success(0)
        val successes = withTimeoutOrNull(RUN_TIMEOUT_MILLIS) {
            coroutineScope {
                scene.actions.map { action ->
                    async {
                        try {
                            deviceRepository.setDp(action.deviceId, action.dpId, action.value)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (throwable: Throwable) {
                            Result.failure(throwable)
                        }
                    }
                }
            }.map { outcome -> outcome.await() }.count { it.isSuccess }
        } ?: return Result.success(0)
        return Result.success(successes)
    }

    companion object {
        private const val RUN_TIMEOUT_MILLIS = 30_000L
    }
}
