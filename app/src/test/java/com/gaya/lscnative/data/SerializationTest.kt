package com.gaya.lscnative.data

import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.SceneAction
import com.gaya.lscnative.core.model.Schedule
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.core.model.WeekDay
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SerializationTest {

    @Test
    fun `device list roundtrips through json`() {
        val devices = listOf(
            StoredDevice(
                id = "dev-1",
                name = "Desk Plug",
                ip = "192.168.1.42",
                localKeyEncrypted = "sealed-blob",
                productId = "pid",
                mac = "AA:BB:CC:DD:EE:FF",
                protocolVersion = TuyaProtocolVersion.V3_4,
                category = DeviceCategory.PLUG,
                cachedDps = mapOf(
                    1 to DpValue.Bool(true),
                    2 to DpValue.Integer(150),
                    3 to DpValue.Decimal(0.5),
                    4 to DpValue.Text("hello"),
                ),
            ),
            StoredDevice(id = "dev-2", name = "Bulb", ip = "192.168.1.43"),
        )
        val decoded = DeviceStore.decodeDevices(DeviceStore.encodeDevices(devices))
        assertEquals(devices, decoded)
    }

    @Test
    fun `stored devices without the verified flag stay verified`() {
        val legacy = DeviceStore.decodeDevices("[{\"id\":\"dev-1\",\"name\":\"n\",\"ip\":\"10.0.0.5\"}]")
        assertEquals(true, legacy.single().addressVerified)
        val unverified = listOf(StoredDevice(id = "dev-1", name = "n", ip = "10.0.0.5", addressVerified = false))
        assertEquals(unverified, DeviceStore.decodeDevices(DeviceStore.encodeDevices(unverified)))
    }

    @Test
    fun `device json tolerates missing optional fields`() {
        val decoded = DeviceStore.decodeDevices("[{\"id\":\"dev-1\",\"name\":\"n\",\"ip\":\"10.0.0.5\"}]")
        assertEquals(listOf(StoredDevice(id = "dev-1", name = "n", ip = "10.0.0.5")), decoded)
    }

    @Test
    fun `scene list roundtrips through json`() {
        val scenes = listOf(
            Scene(
                id = "scene-1",
                name = "Morning",
                actions = listOf(
                    SceneAction("dev-1", 1, DpValue.Bool(true)),
                    SceneAction("dev-2", 5, DpValue.Decimal(2.75)),
                ),
                schedule = Schedule(minuteOfDay = 7 * 60, days = setOf(WeekDay.MON, WeekDay.THU)),
            ),
            Scene(id = "scene-2", name = "Off"),
        )
        val decoded = SceneStore.decodeScenes(SceneStore.encodeScenes(scenes))
        assertEquals(scenes, decoded)
    }

    @Test
    fun `dp value subclasses roundtrip through polymorphic json`() {
        val values = listOf(
            DpValue.Bool(false),
            DpValue.Integer(42),
            DpValue.Decimal(1.25),
            DpValue.Text("warm"),
        )
        values.forEach { value ->
            val encoded = Json.encodeToString(DpValue.serializer(), value)
            val decoded = Json.decodeFromString(DpValue.serializer(), encoded)
            assertEquals(value, decoded)
        }
    }

    @Test
    fun `dp value uses compact wire discriminators`() {
        assertEquals(
            "{\"type\":\"bool\",\"value\":true}",
            Json.encodeToString(DpValue.serializer(), DpValue.Bool(true)),
        )
        assertEquals(
            "{\"type\":\"int\",\"value\":7}",
            Json.encodeToString(DpValue.serializer(), DpValue.Integer(7)),
        )
        assertEquals(
            "{\"type\":\"decimal\",\"value\":2.5}",
            Json.encodeToString(DpValue.serializer(), DpValue.Decimal(2.5)),
        )
        assertEquals(
            "{\"type\":\"text\",\"value\":\"warm\"}",
            Json.encodeToString(DpValue.serializer(), DpValue.Text("warm")),
        )
    }
}
