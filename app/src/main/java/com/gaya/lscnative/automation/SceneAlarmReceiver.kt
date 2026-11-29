package com.gaya.lscnative.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gaya.lscnative.di.AppGraph
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SceneAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_RUN_SCENE) return
        val sceneId = intent.getStringExtra(EXTRA_SCENE_ID) ?: return
        val pendingResult = goAsync() ?: return
        val graph = AppGraph.get(context)
        val run = graph.appScope.launch {
            try {
                rescheduleNext(graph, sceneId)
                graph.sceneRepository.runScene(sceneId)
            } finally {
            }
        }
        graph.appScope.launch {
            withTimeoutOrNull(BOUND_MILLIS) { run.join() }
            if (run.isActive) run.cancel()
            pendingResult.finish()
        }
    }

    private suspend fun rescheduleNext(graph: AppGraph, sceneId: String) {
        val scene = graph.sceneRepository.scenes.first().firstOrNull { it.id == sceneId } ?: return
        graph.sceneAlarmScheduler.schedule(scene)
    }

    companion object {
        const val ACTION_RUN_SCENE = "com.gaya.lscnative.action.RUN_SCENE"
        const val EXTRA_SCENE_ID = "com.gaya.lscnative.extra.SCENE_ID"
        private const val BOUND_MILLIS = 9_000L
    }
}
