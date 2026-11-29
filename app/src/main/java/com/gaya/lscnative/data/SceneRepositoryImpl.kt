package com.gaya.lscnative.data

import com.gaya.lscnative.automation.SceneAlarmScheduler
import com.gaya.lscnative.automation.SceneRunner
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.Schedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class SceneRepositoryImpl(
    private val sceneStore: SceneStore,
    private val sceneRunner: SceneRunner,
    private val scheduler: SceneAlarmScheduler,
) : SceneRepository {

    override val scenes: Flow<List<Scene>> = sceneStore.scenes()

    override suspend fun upsertScene(scene: Scene) {
        sceneStore.mutateScenes { stored -> stored.filter { it.id != scene.id } + scene }
        reschedule(scene)
    }

    override suspend fun deleteScene(sceneId: String) {
        sceneStore.mutateScenes { stored -> stored.filter { it.id != sceneId } }
        scheduler.cancel(sceneId)
    }

    override suspend fun runScene(sceneId: String): Result<Int> {
        val scene = sceneStore.scenes().first().firstOrNull { it.id == sceneId }
            ?: return Result.failure(IllegalArgumentException("scene not stored: $sceneId"))
        return sceneRunner.run(scene)
    }

    override suspend fun applySchedule(sceneId: String, schedule: Schedule?) {
        val updated = sceneStore.mutateScenes { stored ->
            stored.map { scene -> if (scene.id == sceneId) scene.copy(schedule = schedule) else scene }
        }
        val scene = updated.firstOrNull { it.id == sceneId } ?: return
        reschedule(scene)
    }

    private fun reschedule(scene: Scene) {
        if (scene.schedule == null) scheduler.cancel(scene.id) else scheduler.schedule(scene)
    }
}
