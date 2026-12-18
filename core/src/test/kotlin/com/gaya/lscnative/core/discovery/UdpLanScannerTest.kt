package com.gaya.lscnative.core.discovery

import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.core.tuya.Frame35
import com.gaya.lscnative.core.tuya.TuyaCommand
import com.gaya.lscnative.core.tuya.TuyaCrypto
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SCHEMA_JSON =
    "{\"ip\":\"192.168.1.23\",\"gwId\":\"062000415cfac1f3d2a4\",\"active\":1,\"ability\":0,\"mode\":0," +
        "\"encrypt\":true,\"productKey\":\"keyqqwmenykfnttw\",\"version\":\"3.4\"," +
        "\"uuid\":\"062000415cfac1f3d2a4\"}"

private val SCHEMA_DEVICE = DiscoveredDevice(
    ip = "192.168.1.23",
    gwId = "062000415cfac1f3d2a4",
    productId = "keyqqwmenykfnttw",
    version = "3.4",
    active = true,
    mac = null,
)

private class FakeUdpSocket(val bindPort: Int, private val clock: () -> Long) : UdpSocket {
    val datagrams = Channel<UdpDatagram>(Channel.UNLIMITED)
    val sends = CopyOnWriteArrayList<Pair<Long, Triple<String, Int, ByteArray>>>()
    var failingSends = 0

    override suspend fun receive(): UdpDatagram = datagrams.receive()

    override suspend fun send(data: ByteArray, host: String, port: Int) {
        if (failingSends > 0) {
            failingSends--
            throw java.io.IOException("network unreachable")
        }
        sends += clock() to Triple(host, port, data)
    }

    override fun close() {
        datagrams.close()
    }
}

private class FakeUdpFactory : UdpSocketFactory {
    val sockets = ConcurrentHashMap<Int, FakeUdpSocket>()
    var clock: () -> Long = { 0L }

    override fun open(bindPort: Int): FakeUdpSocket =
        sockets.computeIfAbsent(bindPort) { FakeUdpSocket(it, clock) }
}

private fun scannerOf(factory: FakeUdpFactory) = UdpLanScanner(
    socketFactory = factory,
    localAddress = { "192.168.1.50" },
    subnetBroadcastAddress = { "192.168.1.255" },
)

private fun securityKey(): ByteArray =
    TuyaCrypto.hexDecode(UdpLanScanner.DEFAULT_SECURITY_KEY_HEX)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class UdpLanScannerTest {

    @Test
    fun discoveryJsonSchemaExampleParsesToDiscoveredDevice() {
        assertEquals(SCHEMA_DEVICE, parseDiscoveryJson(SCHEMA_JSON))
        assertEquals(
            SCHEMA_DEVICE.copy(ip = "192.168.1.24", active = false),
            parseDiscoveryJson(SCHEMA_JSON.replace("\"192.168.1.23\"", "\"192.168.1.24\"").replace("\"active\":1", "\"active\":0")),
        )
        assertEquals(
            SCHEMA_DEVICE.copy(active = false),
            parseDiscoveryJson(SCHEMA_JSON.replace("\"active\":1", "\"active\":false")),
        )
        assertNull(parseDiscoveryJson("{{"))
        assertNull(parseDiscoveryJson("{\"ip\":\"1.2.3.4\"}"))
        assertNull(parseDiscoveryJson("[1,2]"))
    }

    @Test
    fun scanFailsWhenNoAnnouncementPortCanBeBound() = runTest {
        val probe = FakeUdpSocket(UdpLanScanner.PROBE_SOURCE_PORT) { 0L }
        val scanner = UdpLanScanner(
            socketFactory = { port -> if (port in UdpLanScanner.LISTEN_PORTS) throw java.net.BindException("in use") else probe },
            localAddress = { "192.168.1.50" },
            subnetBroadcastAddress = { "192.168.1.255" },
        )

        val error = runCatching { scanner.scan().toList() }.exceptionOrNull()

        assertTrue(error is java.io.IOException)
    }

    @Test
    fun failedBroadcastKeepsTheScanRunning() = runTest {
        val factory = FakeUdpFactory()
        factory.open(UdpLanScanner.PROBE_SOURCE_PORT).failingSends = 1
        factory.open(6666)
        val scanner = scannerOf(factory)
        val devices = CompletableDeferred<List<DiscoveredDevice>>()
        val job = backgroundScope.launch { devices.complete(scanner.scan().toList()) }

        advanceTimeBy(5_000)
        factory.sockets.getValue(6666).datagrams.send(UdpDatagram(SCHEMA_JSON.toByteArray(), "192.168.1.23", 6666))
        advanceTimeBy(10_000)
        job.join()
        assertEquals(listOf(SCHEMA_DEVICE), devices.await())
        assertEquals(2, factory.sockets.getValue(UdpLanScanner.PROBE_SOURCE_PORT).sends.size)
    }

    @Test
    fun plaintextAnnouncementOn6666IsEmittedOnce() = runTest {
        val factory = FakeUdpFactory()
        factory.open(6666)
        val scanner = scannerOf(factory)
        val devices = CompletableDeferred<List<DiscoveredDevice>>()
        val job = backgroundScope.launch { devices.complete(scanner.scan().toList()) }

        factory.sockets.getValue(6666).datagrams.send(UdpDatagram(SCHEMA_JSON.toByteArray(), "192.168.1.23", 6666))
        factory.sockets.getValue(6666).datagrams.send(UdpDatagram(SCHEMA_JSON.toByteArray(), "192.168.1.23", 6666))

        advanceTimeBy(15_000)
        job.join()
        assertEquals(listOf(SCHEMA_DEVICE), devices.await())
    }

    @Test
    fun encryptedAnnouncementOn6667IsDecryptedWithSecurityKey() = runTest {
        val factory = FakeUdpFactory()
        factory.open(6667)
        val scanner = scannerOf(factory)
        val devices = CompletableDeferred<List<DiscoveredDevice>>()
        val job = backgroundScope.launch { devices.complete(scanner.scan().toList()) }

        val encrypted = TuyaCrypto.ecbEncrypt(securityKey(), SCHEMA_JSON.toByteArray())
        factory.sockets.getValue(6667).datagrams.send(UdpDatagram(encrypted, "192.168.1.23", 6667))

        advanceTimeBy(15_000)
        job.join()
        assertEquals(listOf(SCHEMA_DEVICE), devices.await())
    }

    @Test
    fun gcmFramedAnnouncementIsAcceptedAndApConfigFramesIgnored() = runTest {
        val factory = FakeUdpFactory()
        factory.open(6667)
        val scanner = scannerOf(factory)
        val devices = CompletableDeferred<List<DiscoveredDevice>>()
        val job = backgroundScope.launch { devices.complete(scanner.scan().toList()) }

        val gcm = Frame35.encode(9, TuyaCommand.STATUS, SCHEMA_JSON.toByteArray(), securityKey())
        factory.sockets.getValue(6667).datagrams.send(UdpDatagram(gcm, "192.168.1.23", 6667))

        val apConfig = Frame35.encode(10, 17, SCHEMA_JSON.toByteArray(), securityKey())
        factory.sockets.getValue(6667).datagrams.send(UdpDatagram(apConfig, "192.168.1.23", 6667))

        val corrupt = gcm.copyOf()
        corrupt[30] = (corrupt[30].toInt() xor 0x01).toByte()
        factory.sockets.getValue(6667).datagrams.send(UdpDatagram(corrupt, "192.168.1.23", 6667))

        advanceTimeBy(15_000)
        job.join()
        assertEquals(listOf(SCHEMA_DEVICE), devices.await())
    }

    @Test
    fun repeatsAreDedupedButAnotherAddressForTheSameIdIsKept() = runTest {
        val factory = FakeUdpFactory()
        factory.open(6666)
        factory.open(6667)
        val scanner = scannerOf(factory)
        val devices = CompletableDeferred<List<DiscoveredDevice>>()
        val job = backgroundScope.launch { devices.complete(scanner.scan().toList()) }

        factory.sockets.getValue(6666).datagrams.send(UdpDatagram(SCHEMA_JSON.toByteArray(), "192.168.1.23", 6666))
        factory.sockets.getValue(6667).datagrams.send(
            UdpDatagram(TuyaCrypto.ecbEncrypt(securityKey(), SCHEMA_JSON.toByteArray()), "192.168.1.23", 6667),
        )
        val otherIp = SCHEMA_JSON.replace("192.168.1.23", "192.168.1.99")
        factory.sockets.getValue(6666).datagrams.send(UdpDatagram(otherIp.toByteArray(), "192.168.1.99", 6666))

        advanceTimeBy(15_000)
        job.join()
        assertEquals(listOf("192.168.1.23", "192.168.1.99"), devices.await().map { it.ip }.sorted())
    }

    @Test
    fun announcementsClaimingProtocol31AreIgnored() = runTest {
        val factory = FakeUdpFactory()
        factory.open(6666)
        val scanner = scannerOf(factory)
        val devices = CompletableDeferred<List<DiscoveredDevice>>()
        val job = backgroundScope.launch { devices.complete(scanner.scan().toList()) }

        val downgraded = SCHEMA_JSON.replace("\"version\":\"3.4\"", "\"version\":\"3.1\"")
        factory.sockets.getValue(6666).datagrams.send(UdpDatagram(downgraded.toByteArray(), "192.168.1.23", 6666))

        advanceTimeBy(15_000)
        job.join()
        assertTrue(devices.await().isEmpty())
    }

    @Test
    fun probeSendsGcmCmd37ToGlobalThenSubnetBroadcast() = runTest {
        val factory = FakeUdpFactory()
        factory.clock = { testScheduler.currentTime }
        val scanner = scannerOf(factory)
        val finished = CompletableDeferred<Unit>()
        val job = backgroundScope.launch {
            scanner.scan().toList()
            finished.complete(Unit)
        }

        advanceTimeBy(3_000)
        advanceTimeBy(12_000)
        job.join()
        assertTrue(finished.isCompleted)

        val probe = factory.sockets.getValue(6000)
        assertEquals(3, probe.sends.size)
        val first = probe.sends[0]
        assertEquals(0L, first.first)
        assertEquals("255.255.255.255", first.second.first)
        assertEquals(UdpLanScanner.DISCOVERY_PORT, first.second.second)
        assertEquals(Frame35.PREFIX, TuyaCrypto.readU32(first.second.third, 0).toInt())
        assertEquals(TuyaCommand.APP_SEND_BROADCAST, Frame35.parseHeader(first.second.third).cmd)
        assertEquals(1, Frame35.parseHeader(first.second.third).seq)
        val firstPlain = Frame35.decode(first.second.third, key = securityKey())
        assertEquals("{\"ip\":\"192.168.1.50\",\"from\":\"app\"}", String(firstPlain.plaintext, Charsets.UTF_8))

        val second = probe.sends[1]
        assertEquals(3_000L, second.first)
        assertEquals("192.168.1.255", second.second.first)
        assertEquals(2, Frame35.parseHeader(second.second.third).seq)
        val secondPlain = Frame35.decode(second.second.third, key = securityKey())
        assertEquals("{\"ip\":\"192.168.1.50\",\"from\":\"app\"}", String(secondPlain.plaintext, Charsets.UTF_8))

        val third = probe.sends[2]
        assertEquals(6_000L, third.first)
        assertEquals("255.255.255.255", third.second.first)
        assertEquals(3, Frame35.parseHeader(third.second.third).seq)
    }

    @Test
    fun scanCompletesAfterWindowEvenWithNoDevices() = runTest {
        val factory = FakeUdpFactory()
        val scanner = scannerOf(factory)
        val devices = CompletableDeferred<List<DiscoveredDevice>>()
        val job = backgroundScope.launch { devices.complete(scanner.scan().toList()) }
        advanceTimeBy(15_000)
        job.join()
        assertEquals(emptyList<DiscoveredDevice>(), devices.await())
    }

    @Test
    fun replyOnProbeSocketIsEmitted() = runTest {
        val factory = FakeUdpFactory()
        factory.open(6000)
        val scanner = scannerOf(factory)
        val devices = CompletableDeferred<List<DiscoveredDevice>>()
        val job = backgroundScope.launch { devices.complete(scanner.scan().toList()) }

        factory.sockets.getValue(6000).datagrams.send(UdpDatagram(SCHEMA_JSON.toByteArray(), "192.168.1.23", 7000))
        advanceTimeBy(15_000)
        job.join()
        assertEquals(listOf(SCHEMA_DEVICE), devices.await())
    }

    @Test
    fun defaultSecurityKeyIsTheExtractedVendorKey() {
        assertEquals("c6f23aef1cafb170b8d812d7509c8e6d", UdpLanScanner.DEFAULT_SECURITY_KEY_HEX)
        assertEquals(16, securityKey().size)
    }

    @Test
    fun encryptedAnnouncementWithFirmwareKeyIsDecrypted() {
        val digest = java.security.MessageDigest.getInstance("MD5")
        digest.update("yGAdlopoPVldABfn".toByteArray(Charsets.US_ASCII))
        val firmwareKey = digest.digest()
        assertEquals(16, firmwareKey.size)

        val encrypted = TuyaCrypto.ecbEncrypt(firmwareKey, SCHEMA_JSON.toByteArray())
        val device = parseDiscoveryDatagram(encrypted, listOf(firmwareKey))
        assertEquals(SCHEMA_DEVICE, device)
    }

    @Test
    fun gcmFramedAnnouncementWithFirmwareKeyIsDecrypted() {
        val digest = java.security.MessageDigest.getInstance("MD5")
        digest.update("yGAdlopoPVldABfn".toByteArray(Charsets.US_ASCII))
        val firmwareKey = digest.digest()

        val frame = Frame35.encode(11, TuyaCommand.STATUS, SCHEMA_JSON.toByteArray(), firmwareKey)
        val device = parseDiscoveryDatagram(frame, listOf(securityKey(), firmwareKey))
        assertEquals(SCHEMA_DEVICE, device)
    }
}
