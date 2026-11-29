package com.gaya.lscnative.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gaya.lscnative.di.AppGraph
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SceneAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_RUN_SCENE) return
        val sceneId = intent.getStringExtra(EXTRA_SCENE_ID) ?: return
        val pendingResult = goAsync() ?: return
        val graph = AppGraph.get(context)
        graph.appScope.launch {
            try {
                graph.sceneRepository.runScene(sceneId)
                rescheduleNext(graph, sceneId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun rescheduleNext(graph: AppGraph, sceneId: String) {
        val scene = graph.sceneRepository.scenes.first().firstOrNull { it.id == sceneId } ?: return
        graph.sceneAlarmScheduler.schedule(scene)
    }

    companion object {
        const val ACTION_RUN_SCENE = "com.gaya.lscnative.action.RUN_SCENE"
        const val EXTRA_SCENE_ID = "com.gaya.lscnative.extra.SCENE_ID"
    }
}
