package com.gaya.lscnative.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import kotlin.math.roundToInt

const val WORK_MODE_WHITE = "white"

private val WarmWhite = Color(0xFFFFC57A)
private val CoolWhite = Color(0xFFD6E7FF)

fun StoredDevice.displayCategory(): DeviceCategory = when {
    category != DeviceCategory.OTHER -> category
    cachedDps.keys.any { dpId -> dpId in KnownDpRanges.brightnessDpIds || dpId == WORK_MODE_DP_ID } -> DeviceCategory.LIGHT
    cachedDps.values.any { value -> value is DpValue.Bool } -> DeviceCategory.PLUG
    else -> DeviceCategory.OTHER
}

fun StoredDevice.powerDpId(): Int? =
    if (cachedDps[LIGHT_SWITCH_DP_ID] is DpValue.Bool) {
        LIGHT_SWITCH_DP_ID
    } else {
        cachedDps.entries.filter { (_, value) -> value is DpValue.Bool }.minByOrNull { (dpId, _) -> dpId }?.key
    }

fun StoredDevice.brightnessDpId(): Int? = cachedDps.keys.intersect(KnownDpRanges.brightnessDpIds).minOrNull()

fun StoredDevice.colourTemperatureDpId(): Int? = cachedDps.keys.intersect(KnownDpRanges.colourTemperatureDpIds).minOrNull()

fun StoredDevice.colourDpId(): Int? = cachedDps.entries.firstOrNull { (dpId, value) ->
    value is DpValue.Text && (dpId == COLOUR_DP_ID || looksLikeTuyaColourHex(value.value))
}?.key

fun StoredDevice.hasWorkMode(): Boolean = cachedDps[WORK_MODE_DP_ID] is DpValue.Text

fun StoredDevice.lightDpIds(): Set<Int> = setOfNotNull(
    powerDpId().takeIf { displayCategory() == DeviceCategory.LIGHT },
    brightnessDpId(),
    colourTemperatureDpId(),
    colourDpId(),
    WORK_MODE_DP_ID.takeIf { hasWorkMode() },
)

fun currentDps(device: StoredDevice, status: DeviceStatus?, pending: Map<Int, DpValue> = emptyMap()): Map<Int, DpValue> =
    device.cachedDps + (status?.dps ?: emptyMap()) + pending

fun isPoweredOn(device: StoredDevice, dps: Map<Int, DpValue>): Boolean =
    device.powerDpId()?.let { dpId -> dps[dpId]?.asBoolean } == true

fun brightnessPercent(raw: Long): Int = rangePercent(raw, KnownDpRanges.BRIGHTNESS_MIN, KnownDpRanges.BRIGHTNESS_MAX)

fun colourTemperaturePercent(raw: Long): Int =
    rangePercent(raw, KnownDpRanges.COLOUR_TEMPERATURE_MIN, KnownDpRanges.COLOUR_TEMPERATURE_MAX)

private fun rangePercent(raw: Long, min: Int, max: Int): Int =
    ((raw - min).coerceAtLeast(0).toFloat() / (max - min) * 100).roundToInt().coerceIn(0, 100)

fun brightnessOf(device: StoredDevice, dps: Map<Int, DpValue>): Int? =
    device.brightnessDpId()?.let { dpId -> (dps[dpId] as? DpValue.Integer)?.value }?.let(::brightnessPercent)

fun isColourMode(device: StoredDevice, dps: Map<Int, DpValue>): Boolean =
    (dps[WORK_MODE_DP_ID] as? DpValue.Text)?.value == WORK_MODE_COLOUR ||
        (!device.hasWorkMode() && device.colourDpId() != null && device.brightnessDpId() == null)

fun lampColour(device: StoredDevice, dps: Map<Int, DpValue>): Color {
    if (isColourMode(device, dps)) {
        val hex = device.colourDpId()?.let { dpId -> (dps[dpId] as? DpValue.Text)?.value }
        return hueSwatch(hex?.let(::hueFromTuyaColourHex) ?: 0)
    }
    val temperature = device.colourTemperatureDpId()?.let { dpId -> (dps[dpId] as? DpValue.Integer)?.value }
        ?: return WarmWhite
    return lerp(WarmWhite, CoolWhite, colourTemperaturePercent(temperature) / 100f)
}
