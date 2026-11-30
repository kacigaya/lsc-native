package com.gaya.lscnative.core.export

import com.gaya.lscnative.core.export.VendorAccountCrypto.canonicalString
import com.gaya.lscnative.core.export.VendorAccountCrypto.channelKey
import com.gaya.lscnative.core.export.VendorAccountCrypto.deriveKey
import com.gaya.lscnative.core.export.VendorAccountCrypto.decryptPostData
import com.gaya.lscnative.core.export.VendorAccountCrypto.encryptPostData
import com.gaya.lscnative.core.export.VendorAccountCrypto.rsaEncryptPassword
import com.gaya.lscnative.core.export.VendorAccountCrypto.sign
import com.gaya.lscnative.core.export.VendorAccountCrypto.stableDeviceId
import com.gaya.lscnative.core.export.VendorAccountProfile.APP_ID
import com.gaya.lscnative.core.export.VendorAccountProfile.APP_VERSION
import com.gaya.lscnative.core.export.VendorAccountProfile.CHANNEL
import com.gaya.lscnative.core.export.VendorAccountProfile.COUNTRY_CODE
import com.gaya.lscnative.core.export.VendorAccountProfile.ET
import com.gaya.lscnative.core.export.VendorAccountProfile.LOGIN_OPTIONS
import com.gaya.lscnative.core.export.VendorAccountProfile.SDK_VERSION
import com.gaya.lscnative.core.export.VendorAccountProfile.TTID
import com.gaya.lscnative.core.export.VendorAccountProfile.USER_AGENT
import com.gaya.lscnative.core.model.ImportedDevice
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class VendorAccountException(val code: String?, message: String) : Exception(message)

interface VendorAccountExporter {
    suspend fun exportDevices(username: String, password: String): Result<List<ImportedDevice>>
}

fun interface CloudHttpTransport {
    fun post(form: Map<String, String>): String
}

class VendorAccountClient(
    private val transport: CloudHttpTransport = HttpUrlConnectionTransport(),
    private val clockMillis: () -> Long = System::currentTimeMillis,
    private val requestIdProvider: () -> String = { UUID.randomUUID().toString() },
    private val nonceProvider: () -> ByteArray = { ByteArray(12).also { bytes -> java.security.SecureRandom().nextBytes(bytes) } },
    private val timeZoneId: () -> String = { TimeZone.getDefault().id ?: "UTC" },
) : VendorAccountExporter {

    private var sid: String? = null
    private var ecode: String? = null
    private var deviceId: String = ""

    override suspend fun exportDevices(
        username: String,
        password: String,
    ): Result<List<ImportedDevice>> = try {
        withContext(Dispatchers.IO) {
            deviceId = stableDeviceId(username)
            login(username.trim(), password)
            Result.success(fetchDevices())
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (throwable: Throwable) {
        Result.failure(throwable)
    }

    private suspend fun login(username: String, password: String) {
        val token = call(
            action = "thing.m.user.username.token.get",
            version = "2.0",
            payload = buildJsonObject {
                put("countryCode", COUNTRY_CODE)
                put("username", username)
                put("isUid", false)
            },
        )
        val publicKey = token.stringOrNull("publicKey")
            ?: throw VendorAccountException(null, "login token has no public key")
        val exponent = token.stringOrNull("exponent")
            ?: throw VendorAccountException(null, "login token has no exponent")
        val tokenValue = token.stringOrNull("token")
            ?: throw VendorAccountException(null, "login token has no token")
        val login = call(
            action = "thing.m.user.email.password.login",
            version = "3.0",
            payload = buildJsonObject {
                put("countryCode", COUNTRY_CODE)
                put("email", username)
                put("passwd", rsaEncryptPassword(password, publicKey, exponent))
                put("options", LOGIN_OPTIONS)
                put("token", tokenValue)
                put("ifencrypt", 1)
            },
        )
        sid = login.stringOrNull("sid") ?: throw VendorAccountException(null, "login returned no session")
        ecode = login.stringOrNull("ecode")
            ?: throw VendorAccountException(null, "login returned no encryption code")
    }

    private suspend fun fetchDevices(): List<ImportedDevice> {
        val devices = try {
            groupWalk()
        } catch (throwable: Throwable) {
            if (throwable is CancellationException) throw throwable
            locationWalk()
        }
        if (devices.isEmpty()) {
            throw VendorAccountException(null, "account has no devices with local keys")
        }
        return devices
    }

    private suspend fun groupWalk(): List<ImportedDevice> {
        val homes = call("m.life.home.space.list", "1.0", buildJsonObject { })
        val gids = collectValues(homes, "gid", "groupId", "homeId")
        if (gids.isEmpty()) throw VendorAccountException(null, "account has no homes")
        val devices = mutableListOf<ImportedDevice>()
        for (gid in gids) {
            val response = call(
                "m.life.my.group.device.list",
                "2.2",
                buildJsonObject { put("gid", gid) },
            )
            devices += collectDevices(response, deviceIdKeys = listOf("devId", "deviceId"))
        }
        return devices.distinctBy { device -> device.id }
    }

    private suspend fun locationWalk(): List<ImportedDevice> {
        val homes = call("m.life.home.space.list", "1.0", buildJsonObject { })
        val gids = collectValues(homes, "gid", "groupId", "homeId")
        val devices = mutableListOf<ImportedDevice>()
        for (gid in gids) {
            val response = call(
                "m.life.location.get",
                "3.4",
                buildJsonObject { put("gid", gid) },
            )
            devices += collectDevices(
                response,
                deviceIdKeys = listOf("devId", "deviceId"),
                productIdKeys = listOf("productId"),
            )
        }
        return devices.distinctBy { device -> device.id }
    }

    private suspend fun call(action: String, version: String, payload: JsonObject): JsonObject {
        val requestId = requestIdProvider()
        val key = deriveKey(requestId, ecode)
        val form = linkedMapOf(
            "a" to action,
            "v" to version,
            "clientId" to APP_ID,
            "os" to "Android",
            "appVersion" to APP_VERSION,
            "channel" to CHANNEL,
            "osSystem" to "14",
            "sdkVersion" to SDK_VERSION,
            "deviceCoreVersion" to SDK_VERSION,
            "platform" to "Pixel 7",
            "timeZoneId" to timeZoneId(),
            "cp" to "gzip",
            "nd" to "1",
            "lang" to "en",
            "ttid" to TTID,
            "et" to ET,
            "chKey" to channelKey(),
            "deviceId" to deviceId,
            "time" to (clockMillis() / 1000).toString(),
            "requestId" to requestId,
            "postData" to encryptPostData(key, payload, nonceProvider()),
        )
        sid?.let { session -> form["sid"] = session }
        form["sign"] = sign(canonicalString(form))
        return parseEnvelope(transport.post(form), key)
    }

    private fun parseEnvelope(body: String, key: ByteArray): JsonObject {
        val envelope = runCatching { Json.parseToJsonElement(body).jsonObject }
            .getOrElse { throw VendorAccountException(null, "cloud returned invalid JSON") }
        val result = (envelope["result"] as? JsonPrimitive)?.content
            ?: throw VendorAccountException(
                envelope.stringOrNull("errorCode") ?: envelope.stringOrNull("code"),
                envelope.stringOrNull("errorMsg") ?: envelope.stringOrNull("msg") ?: "request rejected",
            )
        val inner = decryptPostData(key, result)
        val nested = inner["result"]
        val data = if (nested is JsonObject) nested else inner
        if ((data["success"] as? JsonPrimitive)?.booleanOrNull == false) {
            throw VendorAccountException(
                data.stringOrNull("errorCode") ?: data.stringOrNull("code"),
                data.stringOrNull("errorMsg") ?: data.stringOrNull("msg") ?: "request rejected",
            )
        }
        return data
    }

    private fun collectValues(element: Any?, vararg keys: String): List<String> {
        val found = mutableListOf<String>()
        fun walk(value: Any?) {
            when (value) {
                is JsonObject -> {
                    for (key in keys) {
                        val candidate = value[key]
                        if (candidate != null && candidate !is JsonNull) {
                            found += candidate.jsonPrimitive.content
                        }
                    }
                    for (child in value.values) walk(child)
                }
                is List<*> -> value.forEach { child -> walk(child) }
            }
        }
        walk(element)
        return found.map { value -> value.trim() }.filter { value -> value.isNotEmpty() }.distinct()
    }

    private fun collectDevices(
        element: Any?,
        deviceIdKeys: List<String>,
        productIdKeys: List<String> = emptyList(),
    ): List<ImportedDevice> {
        val devices = mutableListOf<ImportedDevice>()
        fun walk(value: Any?) {
            when (value) {
                is JsonObject -> {
                    val id = deviceIdKeys.firstNotNullOfOrNull { key -> value.stringOrNull(key) }
                    val localKey = value.stringOrNull("localKey") ?: value.stringOrNull("local_key")
                    if (id != null && localKey != null) {
                        devices += ImportedDevice(
                            id = id,
                            localKey = localKey,
                            name = value.stringOrNull("name"),
                            productId = productIdKeys.firstNotNullOfOrNull { key -> value.stringOrNull(key) },
                        )
                    }
                    for (child in value.values) walk(child)
                }
                is List<*> -> value.forEach { child -> walk(child) }
            }
        }
        walk(element)
        return devices
    }

    private fun JsonObject.stringOrNull(key: String): String? {
        val value = this[key] ?: return null
        if (value is JsonNull) return null
        return runCatching { value.jsonPrimitive.content }.getOrNull()?.takeIf { it.isNotEmpty() }
    }
}
