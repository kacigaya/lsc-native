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

@Composable
fun weekdayShortLabel(day: WeekDay): String =
    DayOfWeek.of(day.ordinal + 1).getDisplayName(TextStyle.SHORT, Locale.getDefault())

fun formatMinuteOfDay(minuteOfDay: Int): String = String.format(
    Locale.getDefault(),
    "%02d:%02d",
    minuteOfDay / 60,
    minuteOfDay % 60,
)
