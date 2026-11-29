package com.gaya.lscnative.core.model

import kotlinx.serialization.Serializable

enum class WeekDay { MON, TUE, WED, THU, FRI, SAT, SUN }

@Serializable
data class Schedule(
    val minuteOfDay: Int,
    val days: Set<WeekDay> = emptySet(),
)

@Serializable
data class SceneAction(
    val deviceId: String,
    val dpId: Int,
    val value: DpValue,
)

@Serializable
data class Scene(
    val id: String,
    val name: String,
    val actions: List<SceneAction> = emptyList(),
    val schedule: Schedule? = null,
)
