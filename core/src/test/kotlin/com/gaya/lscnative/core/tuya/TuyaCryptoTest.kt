package com.gaya.lscnative.core.tuya

import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TuyaCryptoTest {

    @Test
    fun ecbEncryptMatchesVerifiedLabVector() {
        val key = TuyaCrypto.hexDecode("c6f23aef1cafb170b8d812d7509c8e6d")
        val plaintext = "{\"gwId\":\"GW1\",\"dps\":{\"1\":true}}".toByteArray(Charsets.UTF_8)
        val ciphertext = TuyaCrypto.ecbEncrypt(key, plaintext)
        assertEquals(
            "0d340a2d0325f5b9f978dec0f97b96d4db5e191072c44a190fdfed2b4460e789",
            TuyaCrypto.hexEncode(ciphertext),
        )
        assertArrayEquals(plaintext, TuyaCrypto.ecbDecrypt(key, ciphertext))
    }

    @Test
    fun hexEncodeDecodeRoundTrip() {
        val bytes = byteArrayOf(0x00, 0x0A, 0x55, 0x7F.toByte(), 0xFF.toByte(), 0xAA.toByte())
        assertEquals("000a557fffaa", TuyaCrypto.hexEncode(bytes))
        assertArrayEquals(bytes, TuyaCrypto.hexDecode("000a557fffaa"))
        assertThrows(IllegalArgumentException::class.java) { TuyaCrypto.hexDecode("0a1") }
        assertThrows(IllegalArgumentException::class.java) { TuyaCrypto.hexDecode("zz") }
    }

    @Test
    fun isHex32DetectsHexKeys() {
        assertTrue(TuyaCrypto.isHex32("0123456789abcdef0123456789abcdef"))
        assertEquals(false, TuyaCrypto.isHex32("0123456789abcdef"))
        assertEquals(false, TuyaCrypto.isHex32("g123456789abcdef0123456789abcdeg"))
    }

    @Test
    fun pkcs7PadAddsFullBlockWhenAligned() {
        assertArrayEquals(
            ByteArray(15) { 'a'.code.toByte() } + byteArrayOf(1),
            TuyaCrypto.pkcs7Pad(ByteArray(15) { 'a'.code.toByte() }),
        )
        assertArrayEquals(
            ByteArray(16) { 'a'.code.toByte() } + ByteArray(16) { 16 },
            TuyaCrypto.pkcs7Pad(ByteArray(16) { 'a'.code.toByte() }),
        )
        assertArrayEquals(ByteArray(0), TuyaCrypto.pkcs7Unpad(ByteArray(16) { 16 }))
        assertThrows(IllegalArgumentException::class.java) { TuyaCrypto.pkcs7Unpad(ByteArray(16) { 0 }) }
    }

    @Test
    fun gcmRoundTripAndTamperDetection() {
        val key = TuyaCrypto.hexDecode("c6f23aef1cafb170b8d812d7509c8e6d")
        val nonce = "0123456789ab".toByteArray(Charsets.US_ASCII)
        val aad = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14)
        val plaintext = "{\"dps\":{\"1\":true}}".toByteArray(Charsets.UTF_8)
        val sealed = TuyaCrypto.gcmEncrypt(key, nonce, aad, plaintext)
        assertEquals(plaintext.size + 16, sealed.size)
        assertArrayEquals(plaintext, TuyaCrypto.gcmDecrypt(key, nonce, aad, sealed))
        val tampered = sealed.copyOf()
        tampered[0] = (tampered[0].toInt() xor 0x01).toByte()
        assertThrows(Exception::class.java) { TuyaCrypto.gcmDecrypt(key, nonce, aad, tampered) }
        val wrongAad = aad.copyOf().also { it[0] = (it[0].toInt() xor 0x01).toByte() }
        assertThrows(Exception::class.java) { TuyaCrypto.gcmDecrypt(key, nonce, wrongAad, sealed) }
    }

    @Test
    fun gcmMatchesJavaxCryptoReference() {
        val key = TuyaCrypto.hexDecode("c6f23aef1cafb170b8d812d7509c8e6d")
        val nonce = "0123456789ab".toByteArray(Charsets.US_ASCII)
        val aad = "authenticated".toByteArray(Charsets.UTF_8)
        val plaintext = "payload".toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
        cipher.updateAAD(aad)
        val reference = cipher.doFinal(plaintext)
        assertArrayEquals(reference, TuyaCrypto.gcmEncrypt(key, nonce, aad, plaintext))
    }

    @Test
    fun md5HexMatchesKnownDigest() {
        assertEquals("900150983cd24fb0d6963f7d28e17f72", TuyaCrypto.md5Hex("abc".toByteArray(Charsets.US_ASCII)))
    }

    @Test
    fun crc32MatchesZlibReferenceValue() {
        assertEquals(0xCBF43926.toInt(), TuyaCrypto.crc32("123456789".toByteArray(Charsets.US_ASCII)))
    }

    @Test
    fun u32WriteReadRoundTrip() {
        val buffer = ByteArray(8)
        TuyaCrypto.writeU32(buffer, 0, 0x000055AA)
        TuyaCrypto.writeU32(buffer, 4, -1)
        assertEquals(0x000055AAL, TuyaCrypto.readU32(buffer, 0))
        assertEquals(0xFFFFFFFFL, TuyaCrypto.readU32(buffer, 4))
        assertArrayEquals(byteArrayOf(0x55, 0x7F, 0x00, 0x01), TuyaCrypto.u32Bytes(0x557F0001))
    }

    @Test
    fun keyResolutionHandlesHexAndAsciiKeys() {
        assertArrayEquals(
            TuyaCrypto.hexDecode("0123456789abcdef0123456789abcdef"),
            TuyaCrypto.gcmKeyBytes("0123456789abcdef0123456789abcdef"),
        )
        assertArrayEquals(
            "0123456789abcdef".toByteArray(Charsets.UTF_8),
            TuyaCrypto.gcmKeyBytes("0123456789abcdef"),
        )
        assertThrows(IllegalArgumentException::class.java) { TuyaCrypto.localKeyBytes("short") }
    }
}
