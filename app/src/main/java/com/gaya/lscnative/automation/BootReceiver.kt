package com.gaya.lscnative.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gaya.lscnative.di.AppGraph
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> Unit
            else -> return
        }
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
