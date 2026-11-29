package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DpValue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

object TuyaPayloadCodec {

    fun dpsJson(dps: Map<Int, DpValue>): JsonObject = buildJsonObject {
        for ((id, value) in dps.toSortedMap()) {
            put(id.toString(), dpValueJson(value))
        }
    }

    fun dpValueJson(value: DpValue): JsonPrimitive = when (value) {
        is DpValue.Bool -> JsonPrimitive(value.value)
        is DpValue.Integer -> JsonPrimitive(value.value)
        is DpValue.Decimal -> JsonPrimitive(value.value)
        is DpValue.Text -> JsonPrimitive(value.value)
    }

    fun parseDpValue(element: JsonElement): DpValue? {
        if (element is JsonNull || element !is JsonPrimitive) return null
        return when {
            element.isString -> DpValue.Text(element.content)
            element.content == "true" -> DpValue.Bool(true)
            element.content == "false" -> DpValue.Bool(false)
            element.content.contains('.') -> element.content.toDoubleOrNull()?.let { DpValue.Decimal(it) }
            else -> element.content.toLongOrNull()?.let { DpValue.Integer(it) }
                ?: element.content.toDoubleOrNull()?.let { DpValue.Decimal(it) }
        }
    }

    fun parseDps(json: String): Map<Int, DpValue>? {
        val root = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull() ?: return null
        return parseDps(root)
    }

    fun parseDps(root: JsonObject): Map<Int, DpValue>? {
        val dps = dpsObject(root) ?: return null
        val result = LinkedHashMap<Int, DpValue>()
        for ((key, element) in dps) {
            val id = key.toIntOrNull() ?: continue
            val value = parseDpValue(element) ?: continue
            result[id] = value
        }
        return result
    }

    fun statusQueryJson(version: TuyaProtocolVersion, devId: String, unixSeconds: Long): String =
        when (version) {
            TuyaProtocolVersion.V3_1, TuyaProtocolVersion.V3_3 -> buildJsonObject {
                put("gwId", devId)
                put("devId", devId)
                put("uid", devId)
                put("t", unixSeconds.toString())
            }.toString()
            else -> "{}"
        }

    fun controlJson(version: TuyaProtocolVersion, devId: String, dps: Map<Int, DpValue>, unixSeconds: Long): String =
        when (version) {
            TuyaProtocolVersion.V3_1, TuyaProtocolVersion.V3_3 -> buildJsonObject {
                put("devId", devId)
                put("uid", devId)
                put("t", unixSeconds.toString())
                put("dps", dpsJson(dps))
            }.toString()
            else -> buildJsonObject {
                put("protocol", 5)
                put("t", unixSeconds)
                put("data", buildJsonObject { put("dps", dpsJson(dps)) })
            }.toString()
        }

    private fun dpsObject(root: JsonObject): JsonObject? =
        root["dps"] as? JsonObject ?: (root["data"] as? JsonObject)?.get("dps") as? JsonObject
}
