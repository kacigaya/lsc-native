package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion
import java.util.zip.CRC32
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassicFrameTest {

    private val key = "0123456789abcdef"
    private val controlJson = "{\"devId\":\"dev001\",\"uid\":\"dev001\",\"t\":\"1700000000\",\"dps\":{\"1\":true}}"

    private fun putU32(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value ushr 24).toByte()
        target[offset + 1] = (value ushr 16).toByte()
        target[offset + 2] = (value ushr 8).toByte()
        target[offset + 3] = value.toByte()
    }

    private fun assertFramesEqual(expected: List<ByteArray>, actual: List<ByteArray>) {
        assertEquals(expected.size, actual.size)
        for (i in expected.indices) {
            assertArrayEquals(expected[i], actual[i])
        }
    }

    @Test
    fun control33FrameMatchesHandAssembledBuffer() {
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES"))
        val encrypted = cipher.doFinal(controlJson.toByteArray(Charsets.UTF_8))
        val payload = "3.3".toByteArray(Charsets.UTF_8) + ByteArray(12) + encrypted
        val length = payload.size + 8
        val expected = ByteArray(16 + payload.size + 8)
        putU32(expected, 0, 0x000055AA)
        putU32(expected, 4, 7)
        putU32(expected, 8, 7)
        putU32(expected, 12, length)
        payload.copyInto(expected, 16)
        val crc = CRC32()
        crc.update(expected, 0, 16 + payload.size)
        putU32(expected, 16 + payload.size, crc.value.toInt())
        putU32(expected, expected.size - 4, 0x0000AA55)

        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_3, 7, TuyaCommand.CONTROL, controlJson, key)
        assertArrayEquals(expected, frame)
        assertEquals(0x000055AA, TuyaCrypto.readU32(frame, 0).toInt())
    }

    @Test
    fun control33FrameMatchesReferenceVector() {
        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_3, 7, TuyaCommand.CONTROL, controlJson, key)
        assertEquals(
            "000055aa000000070000000700000067332e33000000000000000000000000b82f55c26cf2459af7c56ebd7513fb12" +
                "dfb7f416c5afd6aef41010b16dad6baef9645c25b6fa8a9bfbe41e4dd4d1f3302125e1846bd4f824d1b2e468c" +
                "239926631836d84bd28cb4b20619eb84882ca2a35080eb10000aa55",
            TuyaCrypto.hexEncode(frame),
        )
    }

    @Test
    fun dpQuery33CarriesNoVersionHeader() {
        val queryJson = "{\"gwId\":\"dev001\",\"devId\":\"dev001\",\"uid\":\"dev001\",\"t\":\"1700000000\"}"
        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_3, 0, TuyaCommand.DP_QUERY, queryJson, key)
        assertEquals(
            "000055aa000000000000000a000000589b8a623379b06a5f504d6eb1d0a7345121b73ca9ff553b4869a17e6359e3f" +
                "905dfb7f416c5afd6aef41010b16dad6baef9645c25b6fa8a9bfbe41e4dd4d1f3300efea48a0091daa595a3a7" +
                "80fe13bd0e10c8ee040000aa55",
            TuyaCrypto.hexEncode(frame),
        )
        val payload = ClassicFrame.decode(frame).payload
        assertTrue(!payload.copyOfRange(0, 3).contentEquals("3.3".toByteArray()))
    }

    @Test
    fun status33RequestCarriesVersionHeader() {
        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_3, 0, TuyaCommand.STATUS, "{}", key)
        val payload = ClassicFrame.decode(frame).payload
        assertArrayEquals("3.3".toByteArray(), payload.copyOfRange(0, 3))
        assertArrayEquals(ByteArray(12), payload.copyOfRange(3, 15))
    }

    @Test
    fun heartbeatFrameIsEmptyAndAckDecodes() {
        val request = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_3, 0, TuyaCommand.HEART_BEAT, null, key)
        assertEquals("000055aa00000000000000090000000865930c220000aa55", TuyaCrypto.hexEncode(request))
        assertEquals(24, request.size)
        val message = TuyaFrameCodec.decode(TuyaProtocolVersion.V3_3, request, key)
        assertEquals(TuyaCommand.HEART_BEAT, message.cmd)
        assertEquals(0, message.payload.size)

        val ack = TuyaFrameCodec.encodeResponse(TuyaProtocolVersion.V3_3, 0, TuyaCommand.HEART_BEAT, null, key)
        assertEquals("000055aa00000000000000090000000c00000000b051ab030000aa55", TuyaCrypto.hexEncode(ack))
        assertEquals(28, ack.size)
        val ackMessage = TuyaFrameCodec.decode(TuyaProtocolVersion.V3_3, ack, key)
        assertEquals(TuyaCommand.HEART_BEAT, ackMessage.cmd)
        assertEquals(0L, ackMessage.retCode)
        assertEquals(0, ackMessage.payload.size)
    }

    @Test
    fun classicDecodeRejectsFlippedByte() {
        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_3, 1, TuyaCommand.STATUS, "{\"a\":1}", key)
        for (index in listOf(0, 6, 18, frame.size - 2)) {
            val flipped = frame.copyOf()
            flipped[index] = (flipped[index].toInt() xor 0x01).toByte()
            assertThrows(Exception::class.java) { ClassicFrame.decode(flipped) }
        }
        assertThrows(IllegalArgumentException::class.java) { ClassicFrame.parseHeader(ByteArray(8)) }
        assertThrows(Exception::class.java) { ClassicFrame.decode(frame.copyOf(frame.size - 1)) }
    }

    @Test
    fun classicFrameToleratesArbitraryPayloads() {
        val payloads = listOf(
            ByteArray(0),
            "x".toByteArray(),
            ByteArray(100) { (it * 7).toByte() },
        )
        for (payload in payloads) {
            val frame = ClassicFrame.encode(3, TuyaCommand.CONTROL, payload)
            val decoded = ClassicFrame.decode(frame)
            assertEquals(3, decoded.seq)
            assertEquals(TuyaCommand.CONTROL, decoded.cmd)
            assertArrayEquals(payload, decoded.payload)
            assertEquals(payload.size + 8, ClassicFrame.parseHeader(frame).length)
        }
    }

    @Test
    fun extractorReassemblesSplitFramesAndResyncs() {
        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_3, 9, TuyaCommand.CONTROL, controlJson, key)
        val extractor = FrameExtractor(TuyaProtocolVersion.V3_3)
        val frames = ArrayList<ByteArray>()
        for (byte in frame) {
            frames += extractor.feed(byteArrayOf(byte), 1)
        }
        assertFramesEqual(listOf(frame), frames)

        val junk = byteArrayOf(0x11, 0x22) + frame + frame
        val secondExtractor = FrameExtractor(TuyaProtocolVersion.V3_3)
        assertFramesEqual(listOf(frame, frame), secondExtractor.feed(junk, junk.size))
    }

    @Test
    fun extractorResyncsPastCorruptLength() {
        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_3, 9, TuyaCommand.CONTROL, controlJson, key)
        val corrupt = frame.copyOf()
        TuyaCrypto.writeU32(corrupt, 12, 100_000)
        val junk = corrupt + frame
        val extractor = FrameExtractor(TuyaProtocolVersion.V3_3)
        assertFramesEqual(listOf(frame), extractor.feed(junk, junk.size))
    }
}
