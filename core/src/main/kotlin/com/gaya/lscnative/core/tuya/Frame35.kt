package com.gaya.lscnative.core.tuya

data class Frame35Header(val seq: Int, val cmd: Int, val length: Int) {
    val totalLength: Int get() = Frame35.HEADER_LENGTH + length + Frame35.SUFFIX_LENGTH
}

data class Frame35Payload(val seq: Int, val cmd: Int, val plaintext: ByteArray)

object Frame35 {
    const val PREFIX: Int = 0x00006699
    const val SUFFIX: Int = 0x00009966
    const val HEADER_LENGTH: Int = 18
    const val SUFFIX_LENGTH: Int = 4
    const val NONCE_LENGTH: Int = TuyaCrypto.GCM_NONCE_SIZE
    const val TAG_LENGTH: Int = TuyaCrypto.GCM_TAG_BITS / 8
    const val MAX_LENGTH_FIELD: Int = 1440

    fun encode(
        seq: Int,
        cmd: Int,
        plaintext: ByteArray,
        key: ByteArray,
        nonce: ByteArray = TuyaCrypto.randomBytes(NONCE_LENGTH),
    ): ByteArray {
        require(nonce.size == NONCE_LENGTH) { "nonce must be 12 bytes" }
        val length = NONCE_LENGTH + plaintext.size + TAG_LENGTH
        val frame = ByteArray(HEADER_LENGTH + length + SUFFIX_LENGTH)
        TuyaCrypto.writeU32(frame, 0, PREFIX)
        TuyaCrypto.writeU32(frame, 6, seq)
        TuyaCrypto.writeU32(frame, 10, cmd)
        TuyaCrypto.writeU32(frame, 14, length)
        nonce.copyInto(frame, HEADER_LENGTH)
        val aad = aad(frame)
        val sealed = TuyaCrypto.gcmEncrypt(key, nonce, aad, plaintext)
        sealed.copyInto(frame, HEADER_LENGTH + NONCE_LENGTH)
        TuyaCrypto.writeU32(frame, frame.size - 4, SUFFIX)
        return frame
    }

    fun parseHeader(bytes: ByteArray, offset: Int = 0): Frame35Header {
        require(bytes.size >= offset + HEADER_LENGTH) { "v3.5 header truncated" }
        require(TuyaCrypto.readU32(bytes, offset).toInt() == PREFIX) { "v3.5 prefix mismatch" }
        return Frame35Header(
            seq = TuyaCrypto.readU32(bytes, offset + 6).toInt(),
            cmd = TuyaCrypto.readU32(bytes, offset + 10).toInt(),
            length = TuyaCrypto.readU32(bytes, offset + 14).toInt(),
        )
    }

    fun aad(bytes: ByteArray, offset: Int = 0): ByteArray =
        bytes.copyOfRange(offset + 4, offset + HEADER_LENGTH)

    fun decode(bytes: ByteArray, offset: Int = 0, key: ByteArray): Frame35Payload {
        val header = parseHeader(bytes, offset)
        val end = offset + header.totalLength
        require(header.length >= NONCE_LENGTH + TAG_LENGTH) { "v3.5 length too small" }
        require(bytes.size >= end) { "v3.5 frame truncated" }
        require(TuyaCrypto.readU32(bytes, end - 4).toInt() == SUFFIX) { "v3.5 suffix mismatch" }
        val nonce = bytes.copyOfRange(offset + HEADER_LENGTH, offset + HEADER_LENGTH + NONCE_LENGTH)
        val ciphertextAndTag = bytes.copyOfRange(offset + HEADER_LENGTH + NONCE_LENGTH, end - SUFFIX_LENGTH)
        val plaintext = TuyaCrypto.gcmDecrypt(key, nonce, aad(bytes, offset), ciphertextAndTag)
        return Frame35Payload(seq = header.seq, cmd = header.cmd, plaintext = plaintext)
    }
}
