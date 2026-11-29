package com.gaya.lscnative.automation

import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.tuya.DeviceRepository
import kotlinx.coroutines.CancellationException

class SceneRunner(private val deviceRepository: DeviceRepository) {

    suspend fun run(scene: Scene): Result<Int> {
        var successes = 0
        for (action in scene.actions) {
            val outcome = try {
                deviceRepository.setDp(action.deviceId, action.dpId, action.value)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (throwable: Throwable) {
                Result.failure(throwable)
            }
            if (outcome.isSuccess) successes++
        }
        return Result.success(successes)
    }
}
