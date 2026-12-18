package com.gaya.lscnative.data

import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.core.model.StoredDevice
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class AddressUpdateTest {

    private val announcement = DiscoveredDevice(ip = "192.168.1.30", gwId = "dev", version = "3.3")
    private val imported = StoredDevice(id = "dev", name = "Lamp", ip = "")
    private val verified = StoredDevice(id = "dev", name = "Lamp", ip = "192.168.1.20")
    private val unverified = verified.copy(addressVerified = false)

    private fun probe(answers: Boolean): suspend (StoredDevice) -> Boolean = { answers }

    @Test
    fun `an imported device gets an unverified address when the probe fails`() = runTest {
        val update = addressUpdate(imported, announcement, probe(false))
        assertEquals(imported.copy(ip = "192.168.1.30", addressVerified = false), update)
    }

    @Test
    fun `an imported device gets a verified address when the probe passes`() = runTest {
        assertEquals(imported.copy(ip = "192.168.1.30"), addressUpdate(imported, announcement, probe(true)))
    }

    @Test
    fun `an unverified address can be replaced without a probe`() = runTest {
        assertEquals(
            unverified.copy(ip = "192.168.1.30"),
            addressUpdate(unverified, announcement, probe(false)),
        )
    }

    @Test
    fun `a verified address moves only when the probe passes`() = runTest {
        assertNull(addressUpdate(verified, announcement, probe(false)))
        assertEquals(verified.copy(ip = "192.168.1.30"), addressUpdate(verified, announcement, probe(true)))
    }

    @Test
    fun `announcements claiming 3_1 are ignored without a probe`() = runTest {
        var probed = false
        val update = addressUpdate(imported, announcement.copy(version = "3.1")) { probed = true; true }
        assertNull(update)
        assertFalse(probed)
    }

    @Test
    fun `an unchanged address needs no probe`() = runTest {
        var probed = false
        val same = announcement.copy(ip = verified.ip, version = TuyaProtocolVersion.V3_3.wireTag)
        assertNull(addressUpdate(verified, same) { probed = true; true })
        assertFalse(probed)
    }
}
