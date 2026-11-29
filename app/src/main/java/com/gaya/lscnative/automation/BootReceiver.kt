package com.gaya.lscnative.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gaya.lscnative.di.AppGraph
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync() ?: return
        val graph = AppGraph.get(context)
        graph.appScope.launch {
            try {
                graph.sceneRepository.scenes.first().filter { it.schedule != null }.forEach { scene ->
                    graph.sceneAlarmScheduler.schedule(scene)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
