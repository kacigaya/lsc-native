package com.gaya.lscnative.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.WeekDay
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun dpTypeLabel(value: DpValue): String = when (value) {
    is DpValue.Bool -> stringResource(R.string.dp_type_bool)
    is DpValue.Integer -> stringResource(R.string.dp_type_int)
    is DpValue.Decimal -> stringResource(R.string.dp_type_decimal)
    is DpValue.Text -> stringResource(R.string.dp_type_text)
}

fun weekdayShortLabel(day: WeekDay): String =
    DayOfWeek.of(day.ordinal + 1).getDisplayName(TextStyle.SHORT, Locale.getDefault())

fun formatMinuteOfDay(minuteOfDay: Int): String = String.format(
    Locale.getDefault(),
    "%02d:%02d",
    minuteOfDay / 60,
    minuteOfDay % 60,
)

@Composable
fun dpName(dpId: Int, value: DpValue): String = when {
    dpId == WORK_MODE_DP_ID && value is DpValue.Text -> stringResource(R.string.dp_mode_label)
    dpId in KnownDpRanges.brightnessDpIds -> stringResource(R.string.dp_brightness_label)
    dpId in KnownDpRanges.colourTemperatureDpIds -> stringResource(R.string.dp_colour_temperature_label)
    dpId == COLOUR_DP_ID || (value is DpValue.Text && looksLikeTuyaColourHex(value.value)) -> stringResource(R.string.dp_colour_label)
    value is DpValue.Bool -> stringResource(R.string.dp_type_bool)
    else -> stringResource(R.string.dp_label, dpId)
}

@Composable
fun dpValueLabel(dpId: Int, value: DpValue): String = when {
    value is DpValue.Bool -> stringResource(if (value.value) R.string.power_on else R.string.power_off)
    value is DpValue.Integer && dpId in KnownDpRanges.brightnessDpIds ->
        stringResource(R.string.percent_format, brightnessPercent(value.value))
    value is DpValue.Integer && dpId in KnownDpRanges.colourTemperatureDpIds ->
        stringResource(R.string.percent_format, colourTemperaturePercent(value.value))
    else -> value.render()
}
