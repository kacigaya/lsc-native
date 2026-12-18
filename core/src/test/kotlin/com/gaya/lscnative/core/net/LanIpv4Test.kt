package com.gaya.lscnative.core.net

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanIpv4Test {

    @Test
    fun `accepts private and local literals`() {
        assertTrue(LanIpv4.isLanLiteral("192.168.1.23"))
        assertTrue(LanIpv4.isLanLiteral("10.0.0.5"))
        assertTrue(LanIpv4.isLanLiteral("172.16.0.1"))
        assertTrue(LanIpv4.isLanLiteral("172.31.255.254"))
        assertTrue(LanIpv4.isLanLiteral("169.254.3.4"))
        assertTrue(LanIpv4.isLanLiteral("127.0.0.1"))
    }

    @Test
    fun `rejects public addresses`() {
        assertFalse(LanIpv4.isLanLiteral("8.8.8.8"))
        assertFalse(LanIpv4.isLanLiteral("1.1.1.1"))
        assertFalse(LanIpv4.isLanLiteral("172.32.0.1"))
        assertFalse(LanIpv4.isLanLiteral("0.0.0.0"))
        assertFalse(LanIpv4.isLanLiteral("255.255.255.255"))
    }

    @Test
    fun `rejects hostnames and malformed input`() {
        assertFalse(LanIpv4.isLanLiteral("example.com"))
        assertFalse(LanIpv4.isLanLiteral("evil.local"))
        assertFalse(LanIpv4.isLanLiteral("192.168.1.23.evil.com"))
        assertFalse(LanIpv4.isLanLiteral("192.168.1"))
        assertFalse(LanIpv4.isLanLiteral("192.168.1.256"))
        assertFalse(LanIpv4.isLanLiteral("192.168.01.1"))
        assertFalse(LanIpv4.isLanLiteral(" 192.168.1.23 "))
        assertFalse(LanIpv4.isLanLiteral(""))
        assertFalse(LanIpv4.isLanLiteral("fe80::1"))
        assertFalse(LanIpv4.isLanLiteral("+10.0.0.1"))
        assertFalse(LanIpv4.isLanLiteral("10.-0.0.1"))
        assertFalse(LanIpv4.isLanLiteral("10.\u0661.0.1"))
    }
}
