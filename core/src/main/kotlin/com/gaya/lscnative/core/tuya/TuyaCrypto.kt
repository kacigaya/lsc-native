package com.gaya.lscnative.core.tuya

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.CRC32
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object TuyaCrypto {

    val AES_BLOCK_SIZE: Int = 16
    const val GCM_NONCE_SIZE: Int = 12
    const val GCM_TAG_BITS: Int = 128

    private val random = SecureRandom()

    fun hexEncode(bytes: ByteArray): String =
        buildString(bytes.size * 2) {
            for (byte in bytes) {
                append(((byte.toInt() ushr 4) and 0xF).toString(16))
                append((byte.toInt() and 0xF).toString(16))
            }
        }

    fun hexDecode(text: String): ByteArray {
        require(text.length % 2 == 0) { "hex string must have even length" }
        return ByteArray(text.length / 2) { i ->
            val high = Character.digit(text[i * 2], 16)
            val low = Character.digit(text[i * 2 + 1], 16)
            require(high >= 0 && low >= 0) { "invalid hex character" }
            ((high shl 4) or low).toByte()
        }
    }

    fun isHex32(text: String): Boolean =
        text.length == 32 && text.all { Character.digit(it, 16) >= 0 }

    fun writeU32(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value ushr 24).toByte()
        target[offset + 1] = (value ushr 16).toByte()
        target[offset + 2] = (value ushr 8).toByte()
        target[offset + 3] = value.toByte()
    }

    fun readU32(source: ByteArray, offset: Int): Long {
        var value = 0L
        repeat(4) { i ->
            value = (value shl 8) or (source[offset + i].toLong() and 0xFF)
        }
        return value
    }

    fun u32Bytes(value: Int): ByteArray =
        ByteArray(4) { i -> (value ushr (24 - 8 * i)).toByte() }

    fun crc32(data: ByteArray, from: Int = 0, to: Int = data.size): Int {
        val crc = CRC32()
        crc.update(data, from, to - from)
        return crc.value.toInt()
    }

    fun md5Hex(data: ByteArray): String =
        hexEncode(MessageDigest.getInstance("MD5").digest(data))

    fun base64Encode(data: ByteArray): String = Base64.getEncoder().encodeToString(data)

    fun base64Decode(text: String): ByteArray = Base64.getDecoder().decode(text)

    fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)

    fun pkcs7Pad(data: ByteArray): ByteArray {
        val pad = AES_BLOCK_SIZE - (data.size % AES_BLOCK_SIZE)
        return data + ByteArray(pad) { pad.toByte() }
    }

    fun pkcs7Unpad(data: ByteArray): ByteArray {
        require(data.isNotEmpty() && data.size % AES_BLOCK_SIZE == 0) { "invalid padded length" }
        val pad = data.last().toInt() and 0xFF
        require(pad in 1..AES_BLOCK_SIZE && pad <= data.size) { "invalid padding length" }
        repeat(pad) { i ->
            require((data[data.size - 1 - i].toInt() and 0xFF) == pad) { "invalid padding bytes" }
        }
        return data.copyOfRange(0, data.size - pad)
    }

    fun ecbEncrypt(key: ByteArray, data: ByteArray): ByteArray =
        aesEcbCipher(key, Cipher.ENCRYPT_MODE).doFinal(pkcs7Pad(data))

    fun ecbDecrypt(key: ByteArray, data: ByteArray): ByteArray {
        require(data.isNotEmpty() && data.size % AES_BLOCK_SIZE == 0) { "invalid ciphertext length" }
        return pkcs7Unpad(aesEcbCipher(key, Cipher.DECRYPT_MODE).doFinal(data))
    }

    fun gcmEncrypt(key: ByteArray, nonce: ByteArray, aad: ByteArray, plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        cipher.updateAAD(aad)
        return cipher.doFinal(plaintext)
    }

    fun gcmDecrypt(key: ByteArray, nonce: ByteArray, aad: ByteArray, ciphertextAndTag: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        cipher.updateAAD(aad)
        return cipher.doFinal(ciphertextAndTag)
    }

    fun localKeyBytes(localKey: String): ByteArray {
        val bytes = localKey.toByteArray(Charsets.UTF_8)
        require(bytes.size == AES_BLOCK_SIZE) { "local key must be 16 bytes" }
        return bytes
    }

    fun gcmKeyBytes(keyString: String): ByteArray =
        if (isHex32(keyString)) hexDecode(keyString.substring(0, 32)) else localKeyBytes(keyString)

    private fun aesEcbCipher(key: ByteArray, mode: Int): Cipher {
        val cipher = Cipher.getInstance("AES/ECB/NoPadding")
        cipher.init(mode, SecretKeySpec(key, "AES"))
        return cipher
    }
}
