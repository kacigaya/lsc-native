package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class Frame35Test {

    private val keyHex = "0123456789abcdef0123456789abcdef"
    private val key = TuyaCrypto.hexDecode(keyHex)
    private val nonce = "0123456789ab".toByteArray(Charsets.US_ASCII)
    private val json = "{\"protocol\":5,\"t\":1700000000,\"data\":{\"dps\":{\"1\":true}}}"

    private fun build(cmd: Int, seq: Int, plaintext: ByteArray): ByteArray =
        Frame35.encode(seq, cmd, plaintext, key, nonce)

    @Test
    fun frameLayoutOffsetsMatchSpec() {
        val plaintext = json.toByteArray(Charsets.UTF_8)
        val frame = build(TuyaCommand.CONTROL_NEW, 5, plaintext)

        assertEquals(0x00006699, TuyaCrypto.readU32(frame, 0).toInt())
        assertEquals(0, frame[4].toInt())
        assertEquals(0, frame[5].toInt())
        assertEquals(5, TuyaCrypto.readU32(frame, 6).toInt())
        assertEquals(TuyaCommand.CONTROL_NEW, TuyaCrypto.readU32(frame, 10).toInt())
        assertEquals(12 + plaintext.size + 16, TuyaCrypto.readU32(frame, 14).toInt())
        assertArrayEquals(nonce, frame.copyOfRange(18, 30))
        assertEquals(plaintext.size, frame.copyOfRange(30, frame.size - 20).size)
        assertEquals(0x00009966, TuyaCrypto.readU32(frame, frame.size - 4).toInt())
        assertEquals(plaintext.size + 50, frame.size)
        assertEquals(18 + 12 + plaintext.size + 16 + 4, frame.size)
    }

    @Test
    fun aadCoversFlagsSeqCmdLength() {
        val frame = build(TuyaCommand.CONTROL_NEW, 5, json.toByteArray(Charsets.UTF_8))
        assertArrayEquals(frame.copyOfRange(4, 18), Frame35.aad(frame))
        assertEquals(14, Frame35.aad(frame).size)
    }

    @Test
    fun decryptWithJavaxGcmUsingAadSlice() {
        val plaintext = json.toByteArray(Charsets.UTF_8)
        val frame = build(TuyaCommand.CONTROL_NEW, 5, plaintext)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, frame.copyOfRange(18, 30)))
        cipher.updateAAD(frame.copyOfRange(4, 18))
        val decrypted = cipher.doFinal(frame.copyOfRange(30, frame.size - 4))
        assertArrayEquals(plaintext, decrypted)
    }

    @Test
    fun decodeVerifiesTagAndRejectsFlippedByte() {
        val plaintext = json.toByteArray(Charsets.UTF_8)
        val frame = build(TuyaCommand.CONTROL_NEW, 5, plaintext)
        val decoded = Frame35.decode(frame, key = key)
        assertEquals(TuyaCommand.CONTROL_NEW, decoded.cmd)
        assertEquals(5, decoded.seq)
        assertArrayEquals(plaintext, decoded.plaintext)

        for (index in listOf(6, 20, frame.size - 10, frame.size - 2)) {
            val flipped = frame.copyOf()
            flipped[index] = (flipped[index].toInt() xor 0x01).toByte()
            assertThrows(Exception::class.java) { Frame35.decode(flipped, key = key) }
        }
        assertThrows(Exception::class.java) { Frame35.decode(frame.copyOf(frame.size - 1), key = key) }
    }

    @Test
    fun tamperedAadHeaderBreaksDecryption() {
        val frame = build(TuyaCommand.CONTROL_NEW, 5, json.toByteArray(Charsets.UTF_8))
        val tampered = frame.copyOf()
        tampered[10] = (tampered[10].toInt() xor 0x01).toByte()
        assertThrows(Exception::class.java) { Frame35.decode(tampered, key = key) }
    }

    @Test
    fun emptyHeartbeatFrameMatchesReferenceVector() {
        val frame = build(TuyaCommand.HEART_BEAT, 6, ByteArray(0))
        assertEquals("00006699000000000006000000090000001c30313233343536373839616221fb563da04caa9864a4745e3f0734a300009966", TuyaCrypto.hexEncode(frame))
        assertEquals(50, frame.size)
        val decoded = Frame35.decode(frame, key = key)
        assertEquals(0, decoded.plaintext.size)
    }

    @Test
    fun control35FrameMatchesReferenceVector() {
        val frame = build(TuyaCommand.CONTROL_NEW, 5, json.toByteArray(Charsets.UTF_8))
        assertEquals(
            "000066990000000000050000000d000000533031323334353637383961620f2143b6eec453eb09290c7aed2ff27c17cd5" +
                "3203f83016d2bd25ace4d31d2a77137a9d1ce32af3acb8c68b1827dcd38efa1fa84c20d83ce90f6520e6e33537136" +
                "6d570623d8e700009966",
            TuyaCrypto.hexEncode(frame),
        )
    }

    @Test
    fun asciiLocalKeyResolvesToUtf8Bytes() {
        val asciiKey = "0123456789abcdef".toByteArray(Charsets.UTF_8)
        val plaintext = "{}".toByteArray(Charsets.UTF_8)
        val frame = Frame35.encode(7, TuyaCommand.DP_QUERY_NEW, plaintext, asciiKey, nonce)
        assertEquals(
            "00006699000000000007000000100000001e303132333435363738396162193f5ead70b2bc762f11903b87d38ed9510a00009966",
            TuyaCrypto.hexEncode(frame),
        )
        val decoded = Frame35.decode(frame, key = asciiKey)
        assertArrayEquals(plaintext, decoded.plaintext)
    }

    @Test
    fun frame35ToleratesArbitraryPayloads() {
        val payloads = listOf(
            ByteArray(0),
            "{}".toByteArray(),
            ByteArray(300) { (it * 31).toByte() },
        )
        for (payload in payloads) {
            val frame = build(TuyaCommand.STATUS, 1, payload)
            val decoded = Frame35.decode(frame, key = key)
            assertArrayEquals(payload, decoded.plaintext)
            assertEquals(payload.size + 28, TuyaCrypto.readU32(frame, 14).toInt())
        }
    }

    @Test
    fun gcmKeyResolutionHandlesHexKeys() {
        assertTrue(TuyaCrypto.gcmKeyBytes(keyHex).contentEquals(key))
        assertThrows(IllegalArgumentException::class.java) { TuyaCrypto.gcmKeyBytes("short") }
    }
}
