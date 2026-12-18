package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DpValue
import java.io.EOFException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DEVICE_IP = "192.168.1.23"
private const val DEVICE_ID = "dev001"
private const val CLASSIC_KEY = "0123456789abcdef"
private const val KEY_35 = "0123456789abcdef0123456789abcdef"
private val QUERY_RESPONSE = "{\"devId\":\"dev001\",\"dps\":{\"1\":true,\"20\":false,\"22\":500}}"
private val CONTROL_RESPONSE = "{\"data\":{\"dps\":{\"1\":true,\"20\":false,\"22\":500}}}"
private val EXPECTED_DPS = mapOf(
    1 to DpValue.Bool(true),
    20 to DpValue.Bool(false),
    22 to DpValue.Integer(500),
)

private class FakeDeviceSocket(
    private val version: TuyaProtocolVersion,
    private val localKey: String,
) : TcpSocket {
    private val requests = Channel<ByteArray>(Channel.UNLIMITED)
    val writes = CopyOnWriteArrayList<Pair<Long, ByteArray>>()
    var clock: () -> Long = { 0L }
    var respondTo: (request: ByteArray) -> ByteArray? = { request -> defaultResponse(request) }

    override suspend fun connect(timeoutMillis: Int) {}

    override suspend fun write(bytes: ByteArray) {
        writes += clock() to bytes
        requests.send(bytes)
    }

    override suspend fun read(into: ByteArray): Int {
        val request = requests.receive()
        val response = respondTo(request) ?: awaitForever()
        check(response.size <= into.size)
        response.copyInto(into)
        return response.size
    }

    override fun close() {
        requests.close()
    }

    fun defaultResponse(request: ByteArray): ByteArray = when (requestCmd(request)) {
        TuyaCommand.DP_QUERY, TuyaCommand.DP_QUERY_NEW ->
            TuyaFrameCodec.encodeResponse(version, requestSeq(request), requestCmd(request), QUERY_RESPONSE, localKey)
        TuyaCommand.CONTROL, TuyaCommand.CONTROL_NEW ->
            TuyaFrameCodec.encodeResponse(version, requestSeq(request), requestCmd(request), CONTROL_RESPONSE, localKey)
        TuyaCommand.HEART_BEAT ->
            TuyaFrameCodec.encodeResponse(version, requestSeq(request), TuyaCommand.HEART_BEAT, null, localKey)
        else -> request
    }

    private suspend fun awaitForever(): Nothing {
        CompletableDeferred<Unit>().await()
        throw IllegalStateException("unreachable")
    }

    private fun requestCmd(request: ByteArray): Int =
        if (TuyaFrameCodec.isVersion35(version)) Frame35.parseHeader(request).cmd
        else ClassicFrame.parseHeader(request).cmd

    private fun requestSeq(request: ByteArray): Int =
        if (TuyaFrameCodec.isVersion35(version)) Frame35.parseHeader(request).seq
        else ClassicFrame.parseHeader(request).seq
}

private fun connectionOf(
    scope: CoroutineScope,
    fake: FakeDeviceSocket,
    version: TuyaProtocolVersion,
    localKey: String = CLASSIC_KEY,
): TuyaLanDeviceConnection = TuyaLanDeviceConnection(
    ip = DEVICE_IP,
    devId = DEVICE_ID,
    localKey = localKey,
    version = version,
    socketFactory = TcpSocketFactory { _, _ -> fake },
    scope = scope,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TuyaLanDeviceConnectionTest {

    @Test
    fun openQueryAndControlRoundTrip33() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)

        assertTrue(connection.open().isSuccess)
        assertEquals(EXPECTED_DPS, connection.queryDps().getOrThrow())
        assertEquals(EXPECTED_DPS, connection.setDp(1, DpValue.Bool(true)).getOrThrow())

        val firstIncoming = CompletableDeferred<Map<Int, DpValue>>()
        backgroundScope.launch { firstIncoming.complete(connection.incomingDps().first()) }
        assertEquals(EXPECTED_DPS, firstIncoming.await())

        val written = fake.writes.map { it.second }
        assertEquals(TuyaCommand.DP_QUERY, ClassicFrame.parseHeader(written[0]).cmd)
        assertEquals(TuyaCommand.HEART_BEAT, ClassicFrame.parseHeader(written[1]).cmd)
        assertEquals(TuyaCommand.DP_QUERY, ClassicFrame.parseHeader(written[2]).cmd)
        assertEquals(TuyaCommand.CONTROL, ClassicFrame.parseHeader(written[3]).cmd)
        connection.close()
    }

    @Test
    fun openFailsWhenThePeerEchoesTheRequest() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        fake.respondTo = { request -> request }
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)

        assertTrue(connection.open().isFailure)
    }

    @Test
    fun openFailsWhenTheDeviceReportsNoDataPoints() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        fake.respondTo = { request ->
            TuyaFrameCodec.encodeResponse(
                TuyaProtocolVersion.V3_3,
                ClassicFrame.parseHeader(request).seq,
                ClassicFrame.parseHeader(request).cmd,
                "{\"devId\":\"dev001\",\"dps\":{}}",
                CLASSIC_KEY,
            )
        }
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)

        assertTrue(connection.open().isFailure)
    }

    @Test
    fun timedOutRequestRetiresTheConnection() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)
        assertTrue(connection.open().isSuccess)
        fake.respondTo = { null }

        assertTrue(connection.setDp(1, DpValue.Bool(true)).isFailure)

        assertEquals("connection is not open", connection.queryDps().exceptionOrNull()?.message)
    }

    @Test
    fun openQueryAndControlRoundTrip35() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_5, KEY_35)
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_5, KEY_35)

        assertTrue(connection.open().isSuccess)
        assertEquals(EXPECTED_DPS, connection.queryDps().getOrThrow())
        assertEquals(EXPECTED_DPS, connection.setDp(20, DpValue.Bool(true)).getOrThrow())

        for ((_, frame) in fake.writes) {
            assertEquals(Frame35.PREFIX, TuyaCrypto.readU32(frame, 0).toInt())
        }
        assertEquals(TuyaCommand.DP_QUERY_NEW, Frame35.parseHeader(fake.writes[0].second).cmd)
        assertEquals(1, Frame35.parseHeader(fake.writes[0].second).seq)
        assertEquals(TuyaCommand.HEART_BEAT, Frame35.parseHeader(fake.writes[1].second).cmd)
        assertEquals(TuyaCommand.DP_QUERY_NEW, Frame35.parseHeader(fake.writes[2].second).cmd)
        assertEquals(3, Frame35.parseHeader(fake.writes[2].second).seq)
        assertEquals(TuyaCommand.CONTROL_NEW, Frame35.parseHeader(fake.writes[3].second).cmd)
        assertEquals(4, Frame35.parseHeader(fake.writes[3].second).seq)
        connection.close()
    }

    @Test
    fun operationsBeforeOpenOrAfterCloseFail() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)
        assertTrue(connection.queryDps().isFailure)
        assertTrue(connection.setDp(1, DpValue.Bool(true)).isFailure)
        assertTrue(connection.open().isSuccess)
        connection.close()
        assertTrue(connection.queryDps().isFailure)
        assertTrue(connection.setDp(1, DpValue.Bool(true)).isFailure)
        assertTrue(connection.open().isFailure)
    }

    @Test
    fun openFailsWhenDeviceSpeaksAnotherKey() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, "9999999999999999")
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)
        val result = connection.open()
        assertTrue(result.isFailure)
        assertTrue(connection.queryDps().isFailure)
    }

    @Test
    fun openFailsWhenDeviceNeverResponds() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        fake.respondTo = { null }
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)
        assertTrue(connection.open().isFailure)
    }

    @Test
    fun heartbeatSentAt10sAnd20s() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        fake.clock = { testScheduler.currentTime }
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)
        assertTrue(connection.open().isSuccess)

        advanceTimeBy(21_000)

        val beatTimes = fake.writes
            .filter { ClassicFrame.parseHeader(it.second).cmd == TuyaCommand.HEART_BEAT }
            .map { it.first }
        assertEquals(listOf(0L, 10_000L, 20_000L), beatTimes)
        connection.close()
    }

    @Test
    fun missingHeartbeatResponseClosesConnectionWithError() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        val answered = AtomicInteger(0)
        fake.respondTo = { request ->
            if (answered.incrementAndGet() == 1) fake.defaultResponse(request) else null
        }
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)

        val outcome = CompletableDeferred<Result<List<Map<Int, DpValue>>>>()
        backgroundScope.launch {
            outcome.complete(runCatching { connection.incomingDps().toList() })
        }

        assertTrue(connection.open().isSuccess)
        advanceTimeBy(21_000)

        val result = outcome.await()
        assertTrue(result.isFailure)
        assertTrue(connection.queryDps().isFailure)
    }

    @Test
    fun unsolicitedStatusFrameFeedsIncomingDps() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        fake.respondTo = { request ->
            if (ClassicFrame.parseHeader(request).cmd == TuyaCommand.HEART_BEAT) {
                TuyaFrameCodec.encodeResponse(
                    TuyaProtocolVersion.V3_3,
                    ClassicFrame.parseHeader(request).seq,
                    TuyaCommand.STATUS,
                    "{\"devId\":\"dev001\",\"dps\":{\"1\":false}}",
                    CLASSIC_KEY,
                )
            } else {
                fake.defaultResponse(request)
            }
        }
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)
        val received = CompletableDeferred<List<Map<Int, DpValue>>>()
        backgroundScope.launch { received.complete(connection.incomingDps().take(2).toList()) }
        assertTrue(connection.open().isSuccess)
        assertEquals(listOf(EXPECTED_DPS, mapOf(1 to DpValue.Bool(false))), received.await())
        connection.close()
    }

    @Test
    fun closeCompletesIncomingDpsFlow() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)
        assertTrue(connection.open().isSuccess)

        val drained = CompletableDeferred<List<Map<Int, DpValue>>>()
        backgroundScope.launch { drained.complete(connection.incomingDps().toList()) }
        connection.close()

        assertEquals(listOf(EXPECTED_DPS), drained.await())
    }

    @Test
    fun deviceEofFailsOpen() = runTest {
        val fake = FakeDeviceSocket(TuyaProtocolVersion.V3_3, CLASSIC_KEY)
        fake.respondTo = { throw EOFException("device gone") }
        val connection = connectionOf(backgroundScope, fake, TuyaProtocolVersion.V3_3)
        assertTrue(connection.open().isFailure)
    }
}
