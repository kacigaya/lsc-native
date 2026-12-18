package com.gaya.lscnative.data

import com.gaya.lscnative.core.model.Scene
import kotlinx.coroutines.flow.Flow

interface SceneRepository {
    val scenes: Flow<List<Scene>>

    suspend fun upsertScene(scene: Scene)

    suspend fun deleteScene(sceneId: String)

    suspend fun runScene(sceneId: String): Result<Int>
}
