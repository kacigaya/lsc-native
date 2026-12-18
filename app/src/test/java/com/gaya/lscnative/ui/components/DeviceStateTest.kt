package com.gaya.lscnative.ui.components

import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceStateTest {

    private fun device(dps: Map<Int, DpValue>, category: DeviceCategory = DeviceCategory.OTHER) =
        StoredDevice(id = "dev", name = "Lamp", ip = "192.168.1.20", category = category, cachedDps = dps)

    private val colourLamp = device(
        mapOf(
            20 to DpValue.Bool(true),
            21 to DpValue.Text("colour"),
            22 to DpValue.Integer(1000),
            23 to DpValue.Integer(0),
            24 to DpValue.Text("ff8000001eff80"),
        ),
    )

    @Test
    fun `infers a light from brightness or work mode data points`() {
        assertEquals(DeviceCategory.LIGHT, colourLamp.displayCategory())
        assertEquals(DeviceCategory.PLUG, device(mapOf(1 to DpValue.Bool(true), 18 to DpValue.Integer(5))).displayCategory())
        assertEquals(DeviceCategory.OTHER, device(mapOf(3 to DpValue.Integer(21))).displayCategory())
        assertEquals(DeviceCategory.SENSOR, device(mapOf(1 to DpValue.Bool(true)), DeviceCategory.SENSOR).displayCategory())
    }

    @Test
    fun `power prefers the light switch, else the lowest switch`() {
        assertEquals(20, device(mapOf(1 to DpValue.Bool(false), 20 to DpValue.Bool(true))).powerDpId())
        assertEquals(1, device(mapOf(7 to DpValue.Bool(false), 1 to DpValue.Bool(true))).powerDpId())
        assertNull(device(mapOf(22 to DpValue.Integer(10))).powerDpId())
    }

    @Test
    fun `live status and pending values override the cache`() {
        val status = DeviceStatus("dev", online = true, dps = mapOf(20 to DpValue.Bool(false)))
        assertFalse(isPoweredOn(colourLamp, currentDps(colourLamp, status)))
        assertTrue(isPoweredOn(colourLamp, currentDps(colourLamp, status, mapOf(20 to DpValue.Bool(true)))))
    }

    @Test
    fun `brightness maps the 10 to 1000 range to percent`() {
        assertEquals(0, brightnessPercent(10))
        assertEquals(50, brightnessPercent(505))
        assertEquals(100, brightnessPercent(1000))
        assertEquals(0, brightnessPercent(0))
        assertEquals(100, brightnessOf(colourLamp, colourLamp.cachedDps))
    }

    @Test
    fun `work mode decides colour mode`() {
        assertTrue(isColourMode(colourLamp, colourLamp.cachedDps))
        assertFalse(isColourMode(colourLamp, colourLamp.cachedDps + (21 to DpValue.Text("white"))))
        assertEquals(setOf(20, 21, 22, 23, 24), colourLamp.lightDpIds())
    }

    @Test
    fun `a hue change keeps saturation and value`() {
        val hex = tuyaColourHex(hue = 120, saturation = 0x80, value = 0x33)
        assertEquals(120, hueFromTuyaColourHex(hex))
        assertEquals(0x80 to 0x33, saturationAndValueFromTuyaColourHex(hex))
        assertEquals("ff0000000000ff".length, hex.length)
        assertNull(saturationAndValueFromTuyaColourHex("zz"))
    }
}
