package com.gaya.lscnative.core.discovery

import com.gaya.lscnative.core.tuya.TuyaCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DiscoveryGuardTest {

    @Test
    fun `discovery json with a public ip is rejected`() {
        val hostile = "{\"ip\":\"8.8.8.8\",\"gwId\":\"GW1\",\"version\":\"3.3\"}"
        assertNull(parseDiscoveryJson(hostile))
    }

    @Test
    fun `discovery json with a hostname is rejected`() {
        val hostile = "{\"ip\":\"collector.example.com\",\"gwId\":\"GW1\"}"
        assertNull(parseDiscoveryJson(hostile))
    }

    @Test
    fun `encrypted datagram with a public ip is rejected`() {
        val key = TuyaCrypto.hexDecode(UdpLanScanner.DEFAULT_SECURITY_KEY_HEX)
        val hostile = "{\"ip\":\"203.0.113.9\",\"gwId\":\"GW2\"}".toByteArray(Charsets.UTF_8)
        val encrypted = TuyaCrypto.ecbEncrypt(key, hostile)
        assertNull(parseDiscoveryDatagram(encrypted, listOf(key)))
    }

    @Test
    fun `discovery json with a lan ip is accepted`() {
        val friendly = "{\"ip\":\"192.168.1.50\",\"gwId\":\"GW3\",\"productKey\":\"pk\"}"
        val device = parseDiscoveryJson(friendly)
        assertNotNull(device)
        assertEquals("GW3", device?.gwId)
    }
}
