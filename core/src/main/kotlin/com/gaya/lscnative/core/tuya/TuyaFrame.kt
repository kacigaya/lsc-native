package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion

class TuyaProtocolException(message: String, cause: Throwable? = null) : Exception(message, cause)

data class TuyaFrame(val cmd: Int, val seq: Int, val retCode: Long, val payload: ByteArray)

object TuyaFrameCodec {

    private val NO_PROTOCOL_HEADER_COMMANDS = setOf(
        TuyaCommand.DP_QUERY,
        TuyaCommand.DP_QUERY_NEW,
        TuyaCommand.HEART_BEAT,
        TuyaCommand.UPDATEDPS,
    )

    fun isVersion35(version: TuyaProtocolVersion): Boolean =
        version == TuyaProtocolVersion.V3_5 || version == TuyaProtocolVersion.V3_5_1

    fun encodeRequest(
        version: TuyaProtocolVersion,
        seq: Int,
        cmd: Int,
        json: String?,
        localKey: String,
    ): ByteArray = encode(version, seq, cmd, json, localKey, withRetCode = false)

    fun encodeResponse(
        version: TuyaProtocolVersion,
        seq: Int,
        cmd: Int,
        json: String?,
        localKey: String,
    ): ByteArray = encode(version, seq, cmd, json, localKey, withRetCode = true)

    fun decode(version: TuyaProtocolVersion, frame: ByteArray, localKey: String): TuyaFrame {
        if (isVersion35(version)) {
            val decoded = Frame35.decode(frame, key = TuyaCrypto.gcmKeyBytes(localKey))
            val (retCode, body) = strip35RetCode(decoded.plaintext)
            return TuyaFrame(cmd = decoded.cmd, seq = decoded.seq, retCode = retCode, payload = body)
        }
        val classic = ClassicFrame.decode(frame)
        val retCode: Long
        val body: ByteArray
        if (classic.payload.size < 4) {
            retCode = 0L
            body = ByteArray(0)
        } else {
            retCode = TuyaCrypto.readU32(classic.payload, 0)
            body = classic.payload.copyOfRange(4, classic.payload.size)
        }
        val jsonBytes = decodeClassicBody(version, classic.cmd, body, localKey)
        return TuyaFrame(cmd = classic.cmd, seq = classic.seq, retCode = retCode, payload = jsonBytes)
    }

    private fun encode(
        version: TuyaProtocolVersion,
        seq: Int,
        cmd: Int,
        json: String?,
        localKey: String,
        withRetCode: Boolean,
    ): ByteArray {
        val jsonBytes = json?.toByteArray(Charsets.UTF_8) ?: ByteArray(0)
        if (isVersion35(version)) {
            return Frame35.encode(seq, cmd, jsonBytes, TuyaCrypto.gcmKeyBytes(localKey))
        }
        val key = TuyaCrypto.localKeyBytes(localKey)
        val body = when {
            cmd == TuyaCommand.HEART_BEAT -> ByteArray(0)
            version == TuyaProtocolVersion.V3_1 && cmd == TuyaCommand.CONTROL -> control31Body(jsonBytes, localKey)
            version == TuyaProtocolVersion.V3_1 -> jsonBytes
            version == TuyaProtocolVersion.V3_3 -> classic33Body(cmd, jsonBytes, key)
            version == TuyaProtocolVersion.V3_4 -> classic34Body(cmd, jsonBytes, key)
            else -> throw TuyaProtocolException("unsupported version ${version.wireTag}")
        }
        val payload = if (withRetCode) TuyaCrypto.u32Bytes(0) + body else body
        return ClassicFrame.encode(seq, cmd, payload)
    }

    private fun classic33Body(cmd: Int, jsonBytes: ByteArray, key: ByteArray): ByteArray {
        val encrypted = TuyaCrypto.ecbEncrypt(key, jsonBytes)
        if (cmd in NO_PROTOCOL_HEADER_COMMANDS) return encrypted
        return "3.3".toByteArray(Charsets.UTF_8) + ByteArray(12) + encrypted
    }

    private fun classic34Body(cmd: Int, jsonBytes: ByteArray, key: ByteArray): ByteArray {
        val plain = if (cmd in NO_PROTOCOL_HEADER_COMMANDS) {
            jsonBytes
        } else {
            "3.4".toByteArray(Charsets.UTF_8) + ByteArray(12) + jsonBytes
        }
        return TuyaCrypto.ecbEncrypt(key, plain)
    }

    private fun control31Body(jsonBytes: ByteArray, localKey: String): ByteArray {
        val key = TuyaCrypto.localKeyBytes(localKey)
        val cipherBase64 = TuyaCrypto.base64Encode(TuyaCrypto.ecbEncrypt(key, jsonBytes))
        val digestInput = "data=$cipherBase64||lpv=3.1||$localKey".toByteArray(Charsets.UTF_8)
        val digest = TuyaCrypto.md5Hex(digestInput)
        return "3.1".toByteArray(Charsets.UTF_8) +
            digest.substring(8, 24).toByteArray(Charsets.US_ASCII) +
            cipherBase64.toByteArray(Charsets.US_ASCII)
    }

    private fun decodeClassicBody(
        version: TuyaProtocolVersion,
        cmd: Int,
        body: ByteArray,
        localKey: String,
    ): ByteArray {
        if (cmd == TuyaCommand.HEART_BEAT || body.isEmpty()) return ByteArray(0)
        val key = TuyaCrypto.localKeyBytes(localKey)
        return when (version) {
            TuyaProtocolVersion.V3_1 ->
                if (startsWithTag(body, "3.1")) decrypt31Body(body, key) else body
            TuyaProtocolVersion.V3_3 ->
                TuyaCrypto.ecbDecrypt(key, stripVersionTag(body, "3.3"))
            TuyaProtocolVersion.V3_4 -> {
                val plain = TuyaCrypto.ecbDecrypt(key, body)
                stripVersionTag(plain, "3.4")
            }
            else -> throw TuyaProtocolException("unsupported version ${version.wireTag}")
        }
    }

    private fun decrypt31Body(body: ByteArray, key: ByteArray): ByteArray {
        require(body.size > 19) { "truncated 3.1 payload" }
        val cipherBase64 = String(body, 19, body.size - 19, Charsets.US_ASCII)
        return TuyaCrypto.ecbDecrypt(key, TuyaCrypto.base64Decode(cipherBase64))
    }

    private fun startsWithTag(body: ByteArray, tag: String): Boolean {
        val tagBytes = tag.toByteArray(Charsets.UTF_8)
        if (body.size < tagBytes.size) return false
        return body.copyOfRange(0, tagBytes.size).contentEquals(tagBytes)
    }

    private fun stripVersionTag(body: ByteArray, tag: String): ByteArray =
        if (startsWithTag(body, tag)) body.copyOfRange(15, body.size) else body

    private fun strip35RetCode(plaintext: ByteArray): Pair<Long, ByteArray> {
        val openBrace = '{'.code.toByte()
        if (plaintext.size >= 5 && plaintext[0] != openBrace && plaintext[4] == openBrace) {
            return TuyaCrypto.readU32(plaintext, 0) to plaintext.copyOfRange(4, plaintext.size)
        }
        return 0L to plaintext
    }
}
