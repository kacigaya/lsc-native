package com.gaya.lscnative.ui.components

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.gaya.lscnative.R
import java.util.Locale
import kotlin.math.roundToInt

object KnownDpRanges {
    const val BRIGHTNESS_MIN = 10
    const val BRIGHTNESS_MAX = 1000
    const val COLOUR_TEMPERATURE_MIN = 0
    const val COLOUR_TEMPERATURE_MAX = 1000

    val brightnessDpIds = setOf(22)
    val colourTemperatureDpIds = setOf(23)

    fun isBrightness(dpId: Int): Boolean = dpId in brightnessDpIds

    fun sliderRange(dpId: Int, current: Long? = null): ClosedFloatingPointRange<Float>? {
        val base = when {
            dpId in brightnessDpIds -> BRIGHTNESS_MIN.toFloat()..BRIGHTNESS_MAX.toFloat()
            dpId in colourTemperatureDpIds -> COLOUR_TEMPERATURE_MIN.toFloat()..COLOUR_TEMPERATURE_MAX.toFloat()
            else -> return null
        }
        val value = current?.toFloat() ?: return base
        return if (value > base.endInclusive) base.start..value else base
    }
}

const val COLOUR_DP_ID = 24
const val LIGHT_SWITCH_DP_ID = 20
const val WORK_MODE_DP_ID = 21
const val WORK_MODE_COLOUR = "colour"
const val COLOUR_HEX_LENGTH_RRGGBBHHHHSSVV = 14

fun looksLikeTuyaColourHex(value: String): Boolean =
    value.length == COLOUR_HEX_LENGTH_RRGGBBHHHHSSVV &&
        value.all { char -> char.isDigit() || char in 'a'..'f' || char in 'A'..'F' }

fun tuyaColourHex(hue: Int, saturation: Int, value: Int = 255): String {
    val clampedHue = hue.coerceIn(0, 360)
    val clampedSaturation = saturation.coerceIn(0, 255)
    val clampedValue = value.coerceIn(0, 255)
    val rgb = hsvToRgb(clampedHue, clampedSaturation, clampedValue)
    return String.format(
        Locale.ROOT,
        "%02x%02x%02x%04x%02x%02x",
        rgb[0],
        rgb[1],
        rgb[2],
        clampedHue,
        clampedSaturation,
        clampedValue,
    )
}

fun saturationAndValueFromTuyaColourHex(hex: String): Pair<Int, Int>? {
    if (!looksLikeTuyaColourHex(hex)) return null
    val saturation = hex.substring(10, 12).toIntOrNull(16) ?: return null
    val value = hex.substring(12, 14).toIntOrNull(16) ?: return null
    return saturation to value
}

fun hueFromTuyaColourHex(hex: String): Int? {
    if (!looksLikeTuyaColourHex(hex)) return null
    return hex.substring(6, 10).toIntOrNull(16)?.coerceIn(0, 360)
}

fun hueSwatch(hue: Int): Color {
    val rgb = hsvToRgb(hue.coerceIn(0, 360), 255, 255)
    return Color(
        red = rgb[0] / 255f,
        green = rgb[1] / 255f,
        blue = rgb[2] / 255f,
    )
}

private fun hsvToRgb(hue: Int, saturation: Int, value: Int): IntArray {
    val sat = saturation / 255.0
    val bright = value / 255.0
    val chroma = bright * sat
    val secondary = chroma * (1 - kotlin.math.abs(((hue / 60.0) % 2) - 1))
    val match = bright - chroma
    val rgb = when {
        hue < 60 -> doubleArrayOf(chroma, secondary, 0.0)
        hue < 120 -> doubleArrayOf(secondary, chroma, 0.0)
        hue < 180 -> doubleArrayOf(0.0, chroma, secondary)
        hue < 240 -> doubleArrayOf(0.0, secondary, chroma)
        hue < 300 -> doubleArrayOf(secondary, 0.0, chroma)
        else -> doubleArrayOf(chroma, 0.0, secondary)
    }
    return intArrayOf(
        ((rgb[0] + match) * 255).roundToInt(),
        ((rgb[1] + match) * 255).roundToInt(),
        ((rgb[2] + match) * 255).roundToInt(),
    )
}

data class ColourPreset(val hue: Int, val swatch: Color, @StringRes val name: Int)

val colourPresets: List<ColourPreset> = listOf(
    ColourPreset(0, Color(0xFFF44336), R.string.colour_red),
    ColourPreset(30, Color(0xFFFF9800), R.string.colour_orange),
    ColourPreset(60, Color(0xFFFFEB3B), R.string.colour_yellow),
    ColourPreset(120, Color(0xFF4CAF50), R.string.colour_green),
    ColourPreset(180, Color(0xFF00BCD4), R.string.colour_cyan),
    ColourPreset(240, Color(0xFF3F51B5), R.string.colour_indigo),
    ColourPreset(285, Color(0xFF9C27B0), R.string.colour_purple),
    ColourPreset(330, Color(0xFFE91E63), R.string.colour_pink),
)
