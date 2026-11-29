package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameExtractorTest {

    private fun List<ByteArray>.matchesSingle(expected: ByteArray): Boolean =
        size == 1 && this[0].contentEquals(expected)

    @Test
    fun `frame split across chunks is reassembled`() {
        val extractor = FrameExtractor(TuyaProtocolVersion.V3_3)
        val frame = ClassicFrame.encode(seq = 1, cmd = TuyaCommand.CONTROL, payload = "abc".toByteArray())
        val first = extractor.feed(frame.copyOfRange(0, 9), 9)
        assertTrue(first.isEmpty())
        val second = extractor.feed(frame.copyOfRange(9, frame.size), frame.size - 9)
        assertTrue(second.matchesSingle(frame))
    }

    @Test
    fun `negative length field is dropped without throwing`() {
        val extractor = FrameExtractor(TuyaProtocolVersion.V3_3)
        val hostile = ByteArray(ClassicFrame.HEADER_LENGTH)
        TuyaCrypto.writeU32(hostile, 0, 0x000055AA)
        TuyaCrypto.writeU32(hostile, 4, 1)
        TuyaCrypto.writeU32(hostile, 8, TuyaCommand.CONTROL)
        TuyaCrypto.writeU32(hostile, 12, 0xFFFFFF00.toInt())
        val frames = extractor.feed(hostile, hostile.size)
        assertTrue(frames.isEmpty())
    }

    @Test
    fun `absurdly large length is dropped and stream resyncs`() {
        val extractor = FrameExtractor(TuyaProtocolVersion.V3_3)
        val garbage = ByteArray(ClassicFrame.HEADER_LENGTH)
        TuyaCrypto.writeU32(garbage, 0, 0x000055AA)
        TuyaCrypto.writeU32(garbage, 4, 1)
        TuyaCrypto.writeU32(garbage, 8, TuyaCommand.CONTROL)
        TuyaCrypto.writeU32(garbage, 12, 0x7FFFFFFF)
        val good = ClassicFrame.encode(seq = 2, cmd = TuyaCommand.HEART_BEAT, payload = ByteArray(0))
        val combined = garbage + good
        val frames = extractor.feed(combined, combined.size)
        assertEquals(1, frames.size)
        assertTrue(frames.matchesSingle(good))
    }
}
