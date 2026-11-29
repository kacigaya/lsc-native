package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DpValue
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TuyaFrameCodecTest {

    private val key = "0123456789abcdef"
    private val controlJson = "{\"devId\":\"dev001\",\"uid\":\"dev001\",\"t\":\"1700000000\",\"dps\":{\"1\":true}}"

    @Test
    fun control31UsesMd5DanceMatchingReferenceVector() {
        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_1, 1, TuyaCommand.CONTROL, controlJson, key)
        assertEquals(
            "000055aa000000010000000700000087332e316565393665633261643964313434373475433956776d7a79525a7233" +
                "785736396452503745742b3339426246723961753942415173573274613637355a46776c7476714b6d2f766b48" +
                "6b335530664d7749535868684776552b4354527375526f776a6d535a6a4744625953394b4d744c494747657545" +
                "694379696f3d50f25ea10000aa55",
            TuyaCrypto.hexEncode(frame),
        )
    }

    @Test
    fun control31DanceIsRecomputedIndependently() {
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES"))
        val encrypted = cipher.doFinal(controlJson.toByteArray(Charsets.UTF_8))
        val cipherBase64 = Base64.getEncoder().encodeToString(encrypted)
        val digestInput = "data=$cipherBase64||lpv=3.1||$key".toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("MD5").digest(digestInput)
            .joinToString("") { byte -> "%02x".format(byte) }
        val expectedPayload = "3.1".toByteArray(Charsets.UTF_8) +
            digest.substring(8, 24).toByteArray(Charsets.US_ASCII) +
            cipherBase64.toByteArray(Charsets.US_ASCII)
        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_1, 1, TuyaCommand.CONTROL, controlJson, key)
        val payload = ClassicFrame.decode(frame).payload
        assertArrayEquals(expectedPayload, payload)

        val response = TuyaFrameCodec.encodeResponse(TuyaProtocolVersion.V3_1, 1, TuyaCommand.CONTROL, controlJson, key)
        val decoded = TuyaFrameCodec.decode(TuyaProtocolVersion.V3_1, response, key)
        assertEquals(TuyaCommand.CONTROL, decoded.cmd)
        assertEquals(controlJson, String(decoded.payload, Charsets.UTF_8))
    }

    @Test
    fun status31RequestAndResponseArePlainJson() {
        val statusJson = "{\"gwId\":\"dev001\",\"devId\":\"dev001\"}"
        val request = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_1, 2, TuyaCommand.STATUS, statusJson, key)
        val payload = ClassicFrame.decode(request).payload
        assertEquals(statusJson, String(payload, Charsets.UTF_8))

        val responseJson = "{\"devId\":\"dev001\",\"dps\":{\"1\":true,\"20\":false,\"22\":500}}"
        val response = TuyaFrameCodec.encodeResponse(TuyaProtocolVersion.V3_1, 0, TuyaCommand.STATUS, responseJson, key)
        assertEquals(
            "000055aa000000000000000800000043000000007b226465764964223a22646576303031222c22647073223a7b2231223a" +
                "747275652c223230223a66616c73652c223232223a3530307d7dca64c4f40000aa55",
            TuyaCrypto.hexEncode(response),
        )
        val decoded = TuyaFrameCodec.decode(TuyaProtocolVersion.V3_1, response, key)
        assertEquals(0L, decoded.retCode)
        assertEquals(responseJson, String(decoded.payload, Charsets.UTF_8))
    }

    @Test
    fun status33ResponseDecodesThroughHeaderAndEncryption() {
        val responseJson = "{\"devId\":\"dev001\",\"dps\":{\"1\":true,\"20\":false,\"22\":500}}"
        val response = TuyaFrameCodec.encodeResponse(TuyaProtocolVersion.V3_3, 4, TuyaCommand.STATUS, responseJson, key)
        assertEquals(
            "000055aa00000004000000080000005b00000000332e33000000000000000000000000b82f55c26cf2459af7c56ebd7513fb12" +
                "2125e1846bd4f824d1b2e468c2399266708f99212ee762922f73287b19b6519903ba87a3aade39b6d4f22c5f0e116ba11f" +
                "6a36b80000aa55",
            TuyaCrypto.hexEncode(response),
        )
        val decoded = TuyaFrameCodec.decode(TuyaProtocolVersion.V3_3, response, key)
        assertEquals(TuyaCommand.STATUS, decoded.cmd)
        assertEquals(0L, decoded.retCode)
        assertEquals(responseJson, String(decoded.payload, Charsets.UTF_8))
    }

    @Test
    fun control34EncryptsHeaderAndPayloadTogether() {
        val json34 = "{\"protocol\":5,\"t\":1700000000,\"data\":{\"dps\":{\"1\":true}}}"
        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_4, 2, TuyaCommand.CONTROL_NEW, json34, key)
        assertEquals(
            "000055aa000000020000000d000000584490b05d74be9368c24a038cbaeded8e89ea503e4be494dfe0c010bc6c463c75723ef6" +
                "aca177a39b03b3e4fb00012c19edd249953145abb3cfa65e18d98cc3bde3d0951b8ab2e031cb512d241494e9996e3bbfe3" +
                "0000aa55",
            TuyaCrypto.hexEncode(frame),
        )
        val payload = ClassicFrame.decode(frame).payload
        assertTrue(!payload.copyOfRange(0, 3).contentEquals("3.4".toByteArray()))
        val response = TuyaFrameCodec.encodeResponse(TuyaProtocolVersion.V3_4, 2, TuyaCommand.CONTROL_NEW, json34, key)
        val decoded = TuyaFrameCodec.decode(TuyaProtocolVersion.V3_4, response, key)
        assertEquals(TuyaCommand.CONTROL_NEW, decoded.cmd)
        assertEquals(json34, String(decoded.payload, Charsets.UTF_8))
    }

    @Test
    fun dpQueryNew34SendsEncryptedEmptyObject() {
        val frame = TuyaFrameCodec.encodeRequest(TuyaProtocolVersion.V3_4, 3, TuyaCommand.DP_QUERY_NEW, "{}", key)
        assertEquals(
            "000055aa000000030000001000000018cb70ddc25a2a2045b4c13084418a9abb291afff00000aa55",
            TuyaCrypto.hexEncode(frame),
        )
        val response = TuyaFrameCodec.encodeResponse(TuyaProtocolVersion.V3_4, 3, TuyaCommand.DP_QUERY_NEW, "{}", key)
        val decoded = TuyaFrameCodec.decode(TuyaProtocolVersion.V3_4, response, key)
        assertEquals("{}", String(decoded.payload, Charsets.UTF_8))
    }

    @Test
    fun v35RoundTripsWithBothKeyStyles() {
        for (keyString in listOf("0123456789abcdef0123456789abcdef", "0123456789abcdef")) {
            for (version in listOf(TuyaProtocolVersion.V3_5, TuyaProtocolVersion.V3_5_1)) {
                val frame = TuyaFrameCodec.encodeRequest(version, 3, TuyaCommand.CONTROL_NEW, controlJson, keyString)
                assertEquals(Frame35.PREFIX, TuyaCrypto.readU32(frame, 0).toInt())
                val decoded = TuyaFrameCodec.decode(version, frame, keyString)
                assertEquals(TuyaCommand.CONTROL_NEW, decoded.cmd)
                assertEquals(3, decoded.seq)
                assertEquals(controlJson, String(decoded.payload, Charsets.UTF_8))
            }
        }
    }

    @Test
    fun v35ResponseWithoutRetCodeAndWithRetCodeBothDecode() {
        val plain = Frame35.encode(11, TuyaCommand.STATUS, controlJson.toByteArray(Charsets.UTF_8), key.toByteArray())
        val decoded = TuyaFrameCodec.decode(TuyaProtocolVersion.V3_5, plain, key)
        assertEquals(controlJson, String(decoded.payload, Charsets.UTF_8))
        assertEquals(0L, decoded.retCode)

        val withRetCode = Frame35.encode(
            12,
            TuyaCommand.STATUS,
            TuyaCrypto.u32Bytes(0) + controlJson.toByteArray(Charsets.UTF_8),
            key.toByteArray(),
        )
        val decodedRetCode = TuyaFrameCodec.decode(TuyaProtocolVersion.V3_5, withRetCode, key)
        assertEquals(controlJson, String(decodedRetCode.payload, Charsets.UTF_8))
        assertEquals(0L, decodedRetCode.retCode)
    }

    @Test
    fun responseWithWrongKeyFailsToDecode() {
        val response = TuyaFrameCodec.encodeResponse(TuyaProtocolVersion.V3_3, 1, TuyaCommand.STATUS, controlJson, key)
        assertThrows(Exception::class.java) {
            TuyaFrameCodec.decode(TuyaProtocolVersion.V3_3, response, "9999999999999999")
        }
    }

    @Test
    fun responsesCarryDpsInBothShapes() {
        for (json in listOf(
            "{\"devId\":\"dev001\",\"dps\":{\"1\":true}}",
            "{\"data\":{\"dps\":{\"1\":true}},\"t\":1700000000}",
        )) {
            val dps = TuyaPayloadCodec.parseDps(json)
            assertEquals(mapOf(1 to DpValue.Bool(true)), dps)
        }
        assertNull(TuyaPayloadCodec.parseDps("{\"devId\":\"dev001\"}"))
        assertNull(TuyaPayloadCodec.parseDps("not json"))
        assertNull(TuyaPayloadCodec.parseDps(""))
    }

    @Test
    fun framingFuzzRoundTripsAndRejectsFlippedBytes() {
        val random = Random(2024)
        val cases = listOf(
            Triple(TuyaProtocolVersion.V3_1, TuyaCommand.CONTROL, key),
            Triple(TuyaProtocolVersion.V3_1, TuyaCommand.STATUS, key),
            Triple(TuyaProtocolVersion.V3_3, TuyaCommand.CONTROL, key),
            Triple(TuyaProtocolVersion.V3_3, TuyaCommand.DP_QUERY, key),
            Triple(TuyaProtocolVersion.V3_4, TuyaCommand.CONTROL_NEW, key),
            Triple(TuyaProtocolVersion.V3_4, TuyaCommand.DP_QUERY_NEW, key),
            Triple(TuyaProtocolVersion.V3_5, TuyaCommand.CONTROL_NEW, key),
            Triple(TuyaProtocolVersion.V3_5, TuyaCommand.DP_QUERY_NEW, key),
            Triple(TuyaProtocolVersion.V3_5_1, TuyaCommand.CONTROL_NEW, "0123456789abcdef0123456789abcdef"),
        )
        repeat(20) { iteration ->
            for ((version, cmd, localKey) in cases) {
                val payload = StringBuilder("{\"dps\":{\"1\":")
                payload.append(if (iteration % 2 == 0) "true" else iteration)
                payload.append("},\"r\":\"")
                repeat(random.nextInt(80) + 1) { payload.append(('a' + random.nextInt(26))) }
                payload.append("\"}")
                val json = payload.toString()

                val frame = TuyaFrameCodec.encodeResponse(version, iteration, cmd, json, localKey)
                val decoded = TuyaFrameCodec.decode(version, frame, localKey)
                assertEquals(json, String(decoded.payload, Charsets.UTF_8))
                assertEquals(cmd, decoded.cmd)
                assertEquals(iteration, decoded.seq)
                assertEquals(0L, decoded.retCode)

                val flipped = frame.copyOf()
                val index = random.nextInt(frame.size)
                flipped[index] = (flipped[index].toInt() xor 0x20).toByte()
                assertThrows(Exception::class.java) { TuyaFrameCodec.decode(version, flipped, localKey) }
            }
        }
    }

    @Test
    fun heartbeatRequestsDecodeToEmptyPayloadForAllVersions() {
        for ((version, localKey) in listOf(
            TuyaProtocolVersion.V3_1 to key,
            TuyaProtocolVersion.V3_3 to key,
            TuyaProtocolVersion.V3_4 to key,
            TuyaProtocolVersion.V3_5 to key,
            TuyaProtocolVersion.V3_5_1 to key,
        )) {
            val frame = TuyaFrameCodec.encodeRequest(version, 5, TuyaCommand.HEART_BEAT, null, localKey)
            val decoded = TuyaFrameCodec.decode(version, frame, localKey)
            assertEquals(TuyaCommand.HEART_BEAT, decoded.cmd)
            assertEquals(0, decoded.payload.size)
            assertEquals(0L, decoded.retCode)
        }
    }
}
