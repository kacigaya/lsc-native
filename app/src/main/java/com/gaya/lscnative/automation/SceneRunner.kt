package com.gaya.lscnative.automation

import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.data.DeviceRepository
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SceneRunner(private val deviceRepository: DeviceRepository) {

    suspend fun run(scene: Scene): Result<Int> {
        val successes = AtomicInteger()
        withTimeoutOrNull(RUN_TIMEOUT_MILLIS) {
            coroutineScope {
                scene.actions.forEach { action ->
                    launch {
                        val outcome = try {
                            deviceRepository.setDp(action.deviceId, action.dpId, action.value)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (throwable: Throwable) {
                            Result.failure(throwable)
                        }
                        if (outcome.isSuccess) successes.incrementAndGet()
                    }
                }
            }
        }
        return Result.success(successes.get())
    }

    companion object {
        private const val RUN_TIMEOUT_MILLIS = 30_000L
    }
}
