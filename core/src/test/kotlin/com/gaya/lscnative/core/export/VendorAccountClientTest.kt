package com.gaya.lscnative.core.export

import com.gaya.lscnative.core.model.ImportedDevice
import com.gaya.lscnative.core.tuya.TuyaCrypto.hexDecode
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import javax.crypto.Cipher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VendorAccountClientTest {

    private val requestId = "11111111-2222-3333-4444-555555555555"
    private val tokenKey = VendorAccountCrypto.deriveKey(requestId, null)
    private val sessionKey = VendorAccountCrypto.deriveKey(requestId, "EC1")
    private val rsaKeyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(1024) }.genKeyPair()

    private class ScriptedTransport(
        private val respond: (action: String, form: Map<String, String>) -> String,
    ) : CloudHttpTransport {
        val forms = mutableListOf<Map<String, String>>()
        val actions = mutableListOf<String>()

        override fun post(form: Map<String, String>): String {
            forms += form
            val action = form.getValue("a")
            actions += action
            return respond(action, form)
        }
    }

    private fun encryptedResult(key: ByteArray, payloadJson: String): String {
        val payload = Json.parseToJsonElement(payloadJson).jsonObject
        val encoded = VendorAccountCrypto.encryptPostData(
            key,
            payload,
            ByteArray(12) { (100 + it).toByte() },
        )
        return buildJsonObject { put("result", encoded) }.toString()
    }

    private fun errorEnvelope(code: String, message: String): String =
        buildJsonObject {
            put("errorCode", code)
            put("errorMsg", message)
        }.toString()

    private fun client(transport: CloudHttpTransport) = VendorAccountClient(
        transport = transport,
        clockMillis = { 1_796_029_460_000L },
        requestIdProvider = { requestId },
        nonceProvider = { ByteArray(12) { it.toByte() } },
        timeZoneId = { "UTC" },
    )

    private fun happyResponses(action: String): String = when (action) {
        "thing.m.user.username.token.get" -> encryptedResult(
            tokenKey,
            """
                {"publicKey": "${(rsaKeyPair.public as RSAPublicKey).modulus}", "exponent": "65537", "token": "tok123"}
            """.trimIndent(),
        )
        "thing.m.user.email.password.login" -> encryptedResult(
            tokenKey,
            """{"sid": "SID", "ecode": "EC1", "uid": "U1"}""",
        )
        "m.life.home.space.list" -> encryptedResult(sessionKey, """{"homes": [{"gid": "888"}]}""")
        "m.life.my.group.device.list" -> encryptedResult(
            sessionKey,
            """{"devs": [
                {"devId": "dev1", "localKey": "key1", "name": "Light"},
                {"devId": "dev2", "localKey": "key2"}
            ]}""",
        )
        else -> errorEnvelope("UNKNOWN", "unexpected action $action")
    }

    @Test
    fun `logs in, walks homes, and returns devices`() = runTest {
        val transport = ScriptedTransport { action, _ -> happyResponses(action) }

        val devices = client(transport).exportDevices("probe@example.com", "s3cret").getOrThrow()

        assertEquals(
            listOf(
                ImportedDevice(id = "dev1", localKey = "key1", name = "Light"),
                ImportedDevice(id = "dev2", localKey = "key2"),
            ),
            devices,
        )
        assertEquals(
            listOf(
                "thing.m.user.username.token.get",
                "thing.m.user.email.password.login",
                "m.life.home.space.list",
                "m.life.my.group.device.list",
            ),
            transport.actions,
        )
    }

    @Test
    fun `token request matches the cloud-verified golden request`() = runTest {
        val transport = ScriptedTransport { action, _ -> happyResponses(action) }

        client(transport).exportDevices("probe@example.com", "s3cret").getOrThrow()

        val form = transport.forms.first()
        assertEquals("thing.m.user.username.token.get", form.getValue("a"))
        assertEquals("2.0", form.getValue("v"))
        assertEquals("fead06fbf6cc65462a77201acbd95eadcb4057e91cb6", form.getValue("deviceId"))
        assertEquals("1796029460", form.getValue("time"))
        assertEquals(
            "AAECAwQFBgcICQoL59N0qg/AA7zngNK6D1pgAl7iwnqPo2J0QZW+FEZ3gEvphgr4N79Ow4nEiw4xlBjFSdKmC4yQricH92/ndsHkGOM93a1d3jPhrE/LcYYIk8JJ",
            form.getValue("postData"),
        )
        assertEquals(
            "2cf9d4339fe09b8977ae13b599ecae88c912c5a4a3dc1d5f192c41c1b6b900df",
            form.getValue("sign"),
        )
        assertTrue(!form.containsKey("sid"))
    }

    @Test
    fun `login request encrypts the password digest with the token key`() = runTest {
        val transport = ScriptedTransport { action, _ -> happyResponses(action) }

        client(transport).exportDevices("probe@example.com", "s3cret").getOrThrow()

        val loginForm = transport.forms[1]
        assertEquals("thing.m.user.email.password.login", loginForm.getValue("a"))
        assertEquals("3.0", loginForm.getValue("v"))
        assertTrue(!loginForm.containsKey("sid"))
        val payload = VendorAccountCrypto.decryptPostData(tokenKey, loginForm.getValue("postData"))
        assertEquals("probe@example.com", payload["email"]?.jsonPrimitive?.content)
        assertEquals("tok123", payload["token"]?.jsonPrimitive?.content)
        assertEquals("""{"group":1,"mfaCode":""}""", payload["options"]?.jsonPrimitive?.content)
        val passwd = payload["passwd"]?.jsonPrimitive?.content ?: ""
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.DECRYPT_MODE, rsaKeyPair.private as RSAPrivateKey)
        val digest = String(cipher.doFinal(hexDecode(passwd)))
        assertEquals(VendorAccountCrypto.md5Hex("s3cret"), digest)
    }

    @Test
    fun `authorized requests carry the session and use the session key`() = runTest {
        val transport = ScriptedTransport { action, _ -> happyResponses(action) }

        client(transport).exportDevices("probe@example.com", "s3cret").getOrThrow()

        val homesForm = transport.forms[2]
        assertEquals("SID", homesForm.getValue("sid"))
        val payload = VendorAccountCrypto.decryptPostData(sessionKey, homesForm.getValue("postData"))
        assertEquals("m.life.home.space.list", homesForm.getValue("a"))
        assertTrue(payload.isEmpty())
        val devicesForm = transport.forms[3]
        assertEquals("SID", devicesForm.getValue("sid"))
        val devicePayload = VendorAccountCrypto.decryptPostData(sessionKey, devicesForm.getValue("postData"))
        assertEquals("888", devicePayload["gid"].toString().trim('"'))
    }

    @Test
    fun `cloud rejections surface the vendor error`() = runTest {
        val transport = ScriptedTransport { _, _ ->
            errorEnvelope("SIGN_INVALID", "signature check failed")
        }

        val result = client(transport).exportDevices("probe@example.com", "s3cret")

        val error = result.exceptionOrNull() as VendorAccountException
        assertEquals("SIGN_INVALID", error.code)
        assertEquals("signature check failed", error.message)
    }

    @Test
    fun `a null result keeps the vendor error`() = runTest {
        val transport = ScriptedTransport { _, _ ->
            """{"success": false, "errorCode": "USER_PWD_ERROR", "errorMsg": "wrong credentials", "result": null}"""
        }

        val result = client(transport).exportDevices("probe@example.com", "s3cret")

        val error = result.exceptionOrNull() as VendorAccountException
        assertEquals("USER_PWD_ERROR", error.code)
        assertEquals("wrong credentials", error.message)
    }

    @Test
    fun `a second export starts a new session`() = runTest {
        val transport = ScriptedTransport { action, _ -> happyResponses(action) }
        val client = client(transport)

        client.exportDevices("probe@example.com", "s3cret").getOrThrow()
        client.exportDevices("probe@example.com", "s3cret").getOrThrow()

        val secondToken = transport.forms[4]
        assertEquals("thing.m.user.username.token.get", secondToken.getValue("a"))
        assertTrue(!secondToken.containsKey("sid"))
        assertEquals(transport.forms[0].getValue("postData"), secondToken.getValue("postData"))
    }

    @Test
    fun `non-text home ids are skipped`() = runTest {
        val transport = ScriptedTransport { action, _ ->
            if (action == "m.life.home.space.list") {
                encryptedResult(sessionKey, """{"homes": [{"homeId": {"value": 1}, "gid": "888"}]}""")
            } else {
                happyResponses(action)
            }
        }

        val devices = client(transport).exportDevices("probe@example.com", "s3cret").getOrThrow()

        assertEquals(2, devices.size)
    }

    @Test
    fun `login failures surface the vendor message`() = runTest {
        val transport = ScriptedTransport { action, _ ->
            if (action == "thing.m.user.email.password.login") {
                encryptedResult(
                    tokenKey,
                    """{"success": false, "errorCode": "USER_PWD_ERROR", "errorMsg": "wrong credentials"}""",
                )
            } else {
                happyResponses(action)
            }
        }

        val result = client(transport).exportDevices("probe@example.com", "s3cret")

        val error = result.exceptionOrNull() as VendorAccountException
        assertEquals("USER_PWD_ERROR", error.code)
        assertEquals("wrong credentials", error.message)
    }

    @Test
    fun `falls back to the location walk when the group list is rejected`() = runTest {
        val transport = ScriptedTransport { action, _ ->
            when (action) {
                "m.life.my.group.device.list" -> errorEnvelope("ACTION_UNSUPPORTED", "no group list")
                "m.life.location.get" -> encryptedResult(
                    sessionKey,
                    """{"deviceRespBeen": [
                        {"devId": "dev1", "localKey": "key1", "name": "Lamp", "productId": "pid"}
                    ]}""",
                )
                else -> happyResponses(action)
            }
        }

        val devices = client(transport).exportDevices("probe@example.com", "s3cret").getOrThrow()

        assertEquals(
            listOf(ImportedDevice(id = "dev1", localKey = "key1", name = "Lamp", productId = "pid")),
            devices,
        )
        assertTrue(transport.actions.contains("m.life.location.get"))
    }

    @Test
    fun `an account without exportable devices fails clearly`() = runTest {
        val transport = ScriptedTransport { action, _ ->
            if (action == "m.life.my.group.device.list" || action == "m.life.location.get") {
                encryptedResult(sessionKey, """{"devs": []}""")
            } else {
                happyResponses(action)
            }
        }

        val result = client(transport).exportDevices("probe@example.com", "s3cret")

        assertEquals("account has no devices with local keys", result.exceptionOrNull()?.message)
    }
}
