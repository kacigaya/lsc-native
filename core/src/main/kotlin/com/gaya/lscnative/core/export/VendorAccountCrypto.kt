package com.gaya.lscnative.core.export

import com.gaya.lscnative.core.export.VendorAccountProfile.APP_ID
import com.gaya.lscnative.core.export.VendorAccountProfile.APP_SECRET
import com.gaya.lscnative.core.export.VendorAccountProfile.BMP_KEY
import com.gaya.lscnative.core.export.VendorAccountProfile.CERT_SHA256
import com.gaya.lscnative.core.export.VendorAccountProfile.PACKAGE
import com.gaya.lscnative.core.tuya.TuyaCrypto.hexEncode
import java.io.ByteArrayInputStream
import java.math.BigInteger
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.spec.RSAPublicKeySpec
import java.util.Base64
import java.util.zip.GZIPInputStream
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

internal object VendorAccountCrypto {

    private const val GCM_TAG_BITS = 128
    private const val NONCE_LENGTH = 12

    private val signKeys = setOf(
        "a", "appVersion", "chKey", "clientId", "deviceId", "et", "h5", "h5Token",
        "lang", "lat", "lon", "n4h5", "os", "postData", "requestId", "sid", "sp",
        "time", "ttid", "v",
    )

    fun colonHexCert(): String =
        CERT_SHA256.chunked(2).joinToString(":").uppercase()

    fun globalMaterial(): String =
        "${PACKAGE}_${colonHexCert()}_${BMP_KEY}_${APP_SECRET}"

    fun signingKey(): ByteArray =
        sha256(globalMaterial().toByteArray())

    fun sign(canonical: String): String =
        hmacSha256Hex(signingKey(), canonical.toByteArray())

    fun channelKey(): String =
        hmacSha256Hex(APP_ID.toByteArray(), "${PACKAGE}_${colonHexCert()}".toByteArray())
            .substring(8, 16)

    fun deriveKey(requestId: String, ecode: String?): ByteArray {
        val message = if (ecode == null) {
            globalMaterial()
        } else {
            "${globalMaterial()}_$ecode"
        }
        return hmacSha256Hex(requestId.toByteArray(), message.toByteArray())
            .take(16)
            .toByteArray()
    }

    fun canonicalString(params: Map<String, String>): String =
        params.keys.sorted().filter { key ->
            key in signKeys && params.getValue(key).isNotEmpty()
        }.joinToString("||") { key ->
            val value = params.getValue(key)
            "$key=" + if (key == "postData") swapMd5(value) else value
        }

    fun swapMd5(value: String): String {
        val digest = md5Hex(value)
        return digest.substring(8, 16) + digest.substring(0, 8) +
            digest.substring(24, 32) + digest.substring(16, 24)
    }

    fun md5Hex(value: String): String =
        hexEncode(MessageDigest.getInstance("MD5").digest(value.toByteArray()))

    fun sha256(data: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(data)

    fun hmacSha256Hex(key: ByteArray, message: ByteArray): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return hexEncode(mac.doFinal(message))
    }

    fun encryptPostData(key: ByteArray, payload: JsonObject, nonce: ByteArray): String {
        require(nonce.size == NONCE_LENGTH) { "nonce must be 12 bytes" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        val encrypted = cipher.doFinal(payload.toString().toByteArray())
        return Base64.getEncoder().encodeToString(nonce + encrypted)
    }

    fun decryptPostData(key: ByteArray, encoded: String): JsonObject {
        val raw = Base64.getDecoder().decode(encoded)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, raw, 0, NONCE_LENGTH))
        val plain = cipher.doFinal(raw, NONCE_LENGTH, raw.size - NONCE_LENGTH)
        val text = gunzipIfCompressed(plain)
        return Json.parseToJsonElement(text).jsonObject
    }

    fun gunzipIfCompressed(data: ByteArray): String {
        val decompressed = runCatching {
            GZIPInputStream(ByteArrayInputStream(data)).use { stream -> stream.readBytes() }
        }.getOrNull() ?: data
        return String(decompressed)
    }

    fun rsaEncryptPassword(password: String, publicKeyDecimal: String, exponentDecimal: String): String {
        val key = KeyFactory.getInstance("RSA").generatePublic(
            RSAPublicKeySpec(BigInteger(publicKeyDecimal), BigInteger(exponentDecimal)),
        )
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        return hexEncode(cipher.doFinal(md5Hex(password).toByteArray()))
    }

    fun stableDeviceId(username: String): String {
        val material = "$PACKAGE|$APP_ID|${username.trim()}".toByteArray()
        return hexEncode(sha256(material)).take(44)
    }
}
