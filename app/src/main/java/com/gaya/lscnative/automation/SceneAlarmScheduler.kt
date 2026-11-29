package com.gaya.lscnative.automation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.gaya.lscnative.core.model.Schedule
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.WeekDay
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class SceneAlarmScheduler(
    private val context: Context,
    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)
        ?: error("AlarmManager unavailable"),
) {
    fun schedule(scene: Scene) {
        val schedule = scene.schedule ?: return
        val triggerAtMillis = nextTriggerMillis(schedule, ZonedDateTime.now(), ZoneId.systemDefault())
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent(scene.id))
    }

    fun cancel(sceneId: String) {
        alarmManager.cancel(pendingIntent(sceneId))
    }

    private fun pendingIntent(sceneId: String): PendingIntent {
        val intent = Intent(context, SceneAlarmReceiver::class.java)
            .setAction(SceneAlarmReceiver.ACTION_RUN_SCENE)
            .setData(Uri.parse("urn:lsc-native:scene:$sceneId"))
            .putExtra(SceneAlarmReceiver.EXTRA_SCENE_ID, sceneId)
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

fun nextTriggerMillis(schedule: Schedule, now: ZonedDateTime, zone: ZoneId): Long {
    val zonedNow = now.withZoneSameInstant(zone)
    val minuteOfDay = schedule.minuteOfDay.toLong()
    val today = zonedNow.toLocalDate()
    if (schedule.days.isEmpty()) {
        val todaySlot = today.atStartOfDay(zone).plusMinutes(minuteOfDay)
        val next = if (todaySlot.isAfter(zonedNow)) todaySlot else today.plusDays(1).atStartOfDay(zone).plusMinutes(minuteOfDay)
        return next.toInstant().toEpochMilli()
    }
    val allowed = schedule.days.map(::toJavaDayOfWeek).toSet()
    for (dayOffset in 0..7L) {
        val dayStart = today.plusDays(dayOffset).atStartOfDay(zone)
        if (dayStart.dayOfWeek !in allowed) continue
        val slot = dayStart.plusMinutes(minuteOfDay)
        if (slot.isAfter(zonedNow)) return slot.toInstant().toEpochMilli()
    }
    throw IllegalStateException("no upcoming trigger for schedule")
}

private fun toJavaDayOfWeek(day: WeekDay): DayOfWeek = when (day) {
    WeekDay.MON -> DayOfWeek.MONDAY
    WeekDay.TUE -> DayOfWeek.TUESDAY
    WeekDay.WED -> DayOfWeek.WEDNESDAY
    WeekDay.THU -> DayOfWeek.THURSDAY
    WeekDay.FRI -> DayOfWeek.FRIDAY
    WeekDay.SAT -> DayOfWeek.SATURDAY
    WeekDay.SUN -> DayOfWeek.SUNDAY
}
