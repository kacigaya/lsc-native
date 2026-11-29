package com.gaya.lscnative.core.model

data class DeviceStatus(
    val deviceId: String,
    val online: Boolean,
    val dps: Map<Int, DpValue>,
    val updatedAtMillis: Long = 0L,
)
