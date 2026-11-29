package com.gaya.lscnative.core.tuya

data class ClassicHeader(val seq: Int, val cmd: Int, val length: Int) {
    val totalLength: Int get() = ClassicFrame.HEADER_LENGTH + length
}

data class ClassicPayload(val seq: Int, val cmd: Int, val payload: ByteArray)

object ClassicFrame {
    const val PREFIX: Int = 0x000055AA
    const val SUFFIX: Int = 0x0000AA55
    const val HEADER_LENGTH: Int = 16
    const val TRAILER_LENGTH: Int = 8
    const val MAX_LENGTH_FIELD: Int = 1440

    fun encode(seq: Int, cmd: Int, payload: ByteArray): ByteArray {
        val length = payload.size + TRAILER_LENGTH
        val frame = ByteArray(HEADER_LENGTH + length)
        TuyaCrypto.writeU32(frame, 0, PREFIX)
        TuyaCrypto.writeU32(frame, 4, seq)
        TuyaCrypto.writeU32(frame, 8, cmd)
        TuyaCrypto.writeU32(frame, 12, length)
        payload.copyInto(frame, HEADER_LENGTH)
        TuyaCrypto.writeU32(frame, HEADER_LENGTH + payload.size, TuyaCrypto.crc32(frame, 0, HEADER_LENGTH + payload.size))
        TuyaCrypto.writeU32(frame, frame.size - 4, SUFFIX)
        return frame
    }

    fun parseHeader(bytes: ByteArray, offset: Int = 0): ClassicHeader {
        require(bytes.size >= offset + HEADER_LENGTH) { "classic header truncated" }
        require(TuyaCrypto.readU32(bytes, offset).toInt() == PREFIX) { "classic prefix mismatch" }
        return ClassicHeader(
            seq = TuyaCrypto.readU32(bytes, offset + 4).toInt(),
            cmd = TuyaCrypto.readU32(bytes, offset + 8).toInt(),
            length = TuyaCrypto.readU32(bytes, offset + 12).toInt(),
        )
    }

    fun decode(bytes: ByteArray, offset: Int = 0): ClassicPayload {
        val header = parseHeader(bytes, offset)
        val end = offset + header.totalLength
        require(header.length >= TRAILER_LENGTH) { "classic length too small" }
        require(bytes.size >= end) { "classic frame truncated" }
        val crcOffset = end - TRAILER_LENGTH
        require(TuyaCrypto.readU32(bytes, end - 4).toInt() == SUFFIX) { "classic suffix mismatch" }
        require(TuyaCrypto.readU32(bytes, crcOffset).toInt() == TuyaCrypto.crc32(bytes, offset, crcOffset)) { "classic crc mismatch" }
        return ClassicPayload(
            seq = header.seq,
            cmd = header.cmd,
            payload = bytes.copyOfRange(offset + HEADER_LENGTH, crcOffset),
        )
    }
}
