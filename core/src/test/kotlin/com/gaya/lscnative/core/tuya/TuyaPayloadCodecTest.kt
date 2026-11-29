package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DpValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TuyaPayloadCodecTest {

    @Test
    fun dpsMapSerializesToJsonWithSortedStringKeys() {
        val dps = mapOf(
            22 to DpValue.Integer(500),
            1 to DpValue.Bool(true),
            24 to DpValue.Text("00ff000e1000ff"),
            23 to DpValue.Decimal(0.5),
            40 to DpValue.Bool(false),
        )
        assertEquals(
            "{\"1\":true,\"22\":500,\"23\":0.5,\"24\":\"00ff000e1000ff\",\"40\":false}",
            TuyaPayloadCodec.dpsJson(dps).toString(),
        )
    }

    @Test
    fun dpsJsonRoundTripsThroughParse() {
        val dps = mapOf(
            1 to DpValue.Bool(true),
            20 to DpValue.Bool(false),
            22 to DpValue.Integer(500L),
            23 to DpValue.Integer(0L),
            24 to DpValue.Text("00ff000e1000ff"),
            25 to DpValue.Decimal(0.5),
            26 to DpValue.Decimal(10.25),
            27 to DpValue.Text("white"),
        )
        val json = "{\"devId\":\"dev001\",\"dps\":" + TuyaPayloadCodec.dpsJson(dps).toString() + "}"
        assertEquals(dps, TuyaPayloadCodec.parseDps(json))
    }

    @Test
    fun numbersWithDecimalPointParseAsDecimal() {
        assertEquals(mapOf(5 to DpValue.Decimal(0.5)), TuyaPayloadCodec.parseDps("{\"dps\":{\"5\":0.5}}"))
        assertEquals(mapOf(5 to DpValue.Integer(500)), TuyaPayloadCodec.parseDps("{\"dps\":{\"5\":500}}"))
        assertEquals(mapOf(5 to DpValue.Decimal(-1.5)), TuyaPayloadCodec.parseDps("{\"dps\":{\"5\":-1.5}}"))
        assertEquals(mapOf(5 to DpValue.Integer(-3)), TuyaPayloadCodec.parseDps("{\"dps\":{\"5\":-3}}"))
    }

    @Test
    fun parseSkipsUnknownKeysAndValues() {
        assertEquals(
            emptyMap<Int, DpValue>(),
            TuyaPayloadCodec.parseDps("{\"dps\":{\"unknown\":true}}"),
        )
        assertEquals(
            mapOf(1 to DpValue.Bool(true)),
            TuyaPayloadCodec.parseDps("{\"dps\":{\"1\":true,\"x\":null}}"),
        )
        assertNull(TuyaPayloadCodec.parseDps("{\"dps\":[1,2]}"))
    }

    @Test
    fun colourHexStringsAreTextDps() {
        val json = "{\"dps\":{\"24\":\"00ff000e1000ff\"}}"
        assertEquals(mapOf(24 to DpValue.Text("00ff000e1000ff")), TuyaPayloadCodec.parseDps(json))
        assertEquals(DpValue.Text("00ff000e1000ff"), TuyaPayloadCodec.parseDpValue(
            kotlinx.serialization.json.Json.parseToJsonElement("\"00ff000e1000ff\"")
        ))
    }

    @Test
    fun controlJsonMatchesVersionShapes() {
        val dps = mapOf(1 to DpValue.Bool(true))
        assertEquals(
            "{\"devId\":\"dev001\",\"uid\":\"dev001\",\"t\":\"1700000000\",\"dps\":{\"1\":true}}",
            TuyaPayloadCodec.controlJson(TuyaProtocolVersion.V3_1, "dev001", dps, 1_700_000_000L),
        )
        assertEquals(
            "{\"devId\":\"dev001\",\"uid\":\"dev001\",\"t\":\"1700000000\",\"dps\":{\"1\":true}}",
            TuyaPayloadCodec.controlJson(TuyaProtocolVersion.V3_3, "dev001", dps, 1_700_000_000L),
        )
        for (version in listOf(TuyaProtocolVersion.V3_4, TuyaProtocolVersion.V3_5, TuyaProtocolVersion.V3_5_1)) {
            assertEquals(
                "{\"protocol\":5,\"t\":1700000000,\"data\":{\"dps\":{\"1\":true}}}",
                TuyaPayloadCodec.controlJson(version, "dev001", dps, 1_700_000_000L),
            )
        }
    }

    @Test
    fun statusQueryJsonMatchesVersionShapes() {
        val expected =
            "{\"gwId\":\"dev001\",\"devId\":\"dev001\",\"uid\":\"dev001\",\"t\":\"1700000000\"}"
        assertEquals(expected, TuyaPayloadCodec.statusQueryJson(TuyaProtocolVersion.V3_1, "dev001", 1_700_000_000L))
        assertEquals(expected, TuyaPayloadCodec.statusQueryJson(TuyaProtocolVersion.V3_3, "dev001", 1_700_000_000L))
        for (version in listOf(TuyaProtocolVersion.V3_4, TuyaProtocolVersion.V3_5, TuyaProtocolVersion.V3_5_1)) {
            assertEquals("{}", TuyaPayloadCodec.statusQueryJson(version, "dev001", 1_700_000_000L))
        }
    }

    @Test
    fun commandSelectionFollowsVersion() {
        assertEquals(TuyaCommand.DP_QUERY, TuyaCommand.statusQueryCommand(TuyaProtocolVersion.V3_1))
        assertEquals(TuyaCommand.DP_QUERY, TuyaCommand.statusQueryCommand(TuyaProtocolVersion.V3_3))
        assertEquals(TuyaCommand.DP_QUERY_NEW, TuyaCommand.statusQueryCommand(TuyaProtocolVersion.V3_4))
        assertEquals(TuyaCommand.DP_QUERY_NEW, TuyaCommand.statusQueryCommand(TuyaProtocolVersion.V3_5))
        assertEquals(TuyaCommand.CONTROL, TuyaCommand.controlCommand(TuyaProtocolVersion.V3_3))
        assertEquals(TuyaCommand.CONTROL_NEW, TuyaCommand.controlCommand(TuyaProtocolVersion.V3_4))
        assertEquals(TuyaCommand.CONTROL_NEW, TuyaCommand.controlCommand(TuyaProtocolVersion.V3_5_1))
    }
}
