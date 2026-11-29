package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion

class FrameExtractor(private val version: TuyaProtocolVersion) {
    private var buffer = ByteArray(0)

    fun feed(chunk: ByteArray, length: Int): List<ByteArray> {
        buffer = if (buffer.isEmpty()) chunk.copyOf(length) else buffer + chunk.copyOf(length)
        val frames = ArrayList<ByteArray>()
        while (buffer.size >= headerLength()) {
            val header = try {
                parseHeader()
            } catch (e: Exception) {
                dropOne()
                continue
            }
            if (header.second !in 0..ClassicFrame.MAX_LENGTH_FIELD ||
                header.first < headerLength()
            ) {
                dropOne()
                continue
            }
            if (buffer.size < header.first) break
            frames += buffer.copyOfRange(0, header.first)
            buffer = buffer.copyOfRange(header.first, buffer.size)
        }
        return frames
    }

    private fun headerLength(): Int =
        if (TuyaFrameCodec.isVersion35(version)) Frame35.HEADER_LENGTH else ClassicFrame.HEADER_LENGTH

    private fun parseHeader(): Pair<Int, Int> =
        if (TuyaFrameCodec.isVersion35(version)) {
            val header = Frame35.parseHeader(buffer)
            header.totalLength to header.length
        } else {
            val header = ClassicFrame.parseHeader(buffer)
            header.totalLength to header.length
        }

    private fun dropOne() {
        buffer = buffer.copyOfRange(1, buffer.size)
    }
}
