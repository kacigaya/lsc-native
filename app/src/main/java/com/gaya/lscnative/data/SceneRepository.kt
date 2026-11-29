package com.gaya.lscnative.data

import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.Schedule
import kotlinx.coroutines.flow.Flow

interface SceneRepository {
    val scenes: Flow<List<Scene>>

    suspend fun upsertScene(scene: Scene)

    suspend fun deleteScene(sceneId: String)

    suspend fun runScene(sceneId: String): Result<Int>

    suspend fun applySchedule(sceneId: String, schedule: Schedule?)
}
