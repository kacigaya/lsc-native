package com.gaya.lscnative.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceImportTest {

    @Test
    fun `parses devices and trims fields`() {
        val json = """
            {
              "devices": [
                {"id": " dev1 ", "name": " Light 1 ", "localKey": " key1 ", "ip": " 192.168.1.5 ", "productId": " pid ", "mac": " AA:BB ", "version": " 3.4 "},
                {"id": "dev2", "localKey": "key2"}
              ]
            }
        """.trimIndent()

        val parsed = parseDeviceImport(json).getOrThrow()

        assertEquals(
            listOf(
                ImportedDevice(
                    id = "dev1",
                    localKey = "key1",
                    name = "Light 1",
                    ip = "192.168.1.5",
                    productId = "pid",
                    mac = "AA:BB",
                    version = "3.4",
                ),
                ImportedDevice(id = "dev2", localKey = "key2"),
            ),
            parsed,
        )
    }

    @Test
    fun `ignores unknown fields`() {
        val json = """{"devices": [{"id": "dev1", "localKey": "key1", "extra": 1}], "source": "test"}"""

        val parsed = parseDeviceImport(json).getOrThrow()

        assertEquals(listOf(ImportedDevice(id = "dev1", localKey = "key1")), parsed)
    }

    @Test
    fun `rejects a file without devices`() {
        val result = parseDeviceImport("""{"devices": []}""")

        assertTrue(result.isFailure)
        assertEquals("no devices in file", result.exceptionOrNull()?.message)
    }

    @Test
    fun `malformed files do not echo their content`() {
        val result = parseDeviceImport("""{"devices": [{"id": "a", "localKey": "SENTINELKEY0001", "name": 5x}]}""")

        assertEquals("the file is not a valid device list", result.exceptionOrNull()?.message)
    }

    @Test
    fun `rejects a file without the devices field`() {
        val result = parseDeviceImport("""{"items": []}""")

        assertTrue(result.isFailure)
    }

    @Test
    fun `rejects a blank device id`() {
        val json = """{"devices": [{"id": " ", "localKey": "key1"}]}"""

        val result = parseDeviceImport(json)

        assertTrue(result.isFailure)
        assertEquals("device 1: id is empty", result.exceptionOrNull()?.message)
    }

    @Test
    fun `rejects a blank local key`() {
        val json = """{"devices": [{"id": "dev1", "localKey": ""}]}"""

        val result = parseDeviceImport(json)

        assertTrue(result.isFailure)
        assertEquals("device 1: localKey is empty", result.exceptionOrNull()?.message)
    }

    @Test
    fun `rejects duplicate device ids`() {
        val json = """
            {"devices": [
                {"id": "dev1", "localKey": "key1"},
                {"id": "dev1", "localKey": "key2"}
            ]}
        """.trimIndent()

        val result = parseDeviceImport(json)

        assertTrue(result.isFailure)
        assertEquals("duplicate device id: dev1", result.exceptionOrNull()?.message)
    }

    @Test
    fun `turns blank optional fields into null`() {
        val json = """{"devices": [{"id": "dev1", "localKey": "key1", "name": " ", "ip": ""}]}"""

        val parsed = parseDeviceImport(json).getOrThrow()

        assertEquals(listOf(ImportedDevice(id = "dev1", localKey = "key1")), parsed)
    }
}
