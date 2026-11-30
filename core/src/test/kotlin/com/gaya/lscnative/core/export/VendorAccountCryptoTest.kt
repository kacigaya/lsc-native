package com.gaya.lscnative.core.export

import com.gaya.lscnative.core.tuya.TuyaCrypto.hexDecode
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import javax.crypto.Cipher
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class VendorAccountCryptoTest {

    @Test
    fun `signs a canonical request like the cloud-verified implementation`() {
        val canonical = "a=thing.m.user.username.token.get||appVersion=2.0.7||chKey=8ab6879a||" +
            "clientId=ufhnhpkh9np8t3rs9qda||" +
            "deviceId=fead06fbf6cc65462a77201acbd95eadcb4057e91cb6||et=3||lang=en||os=Android||" +
            "postData=e60e59de5b0aa9eb9f1c73c6af017e32||" +
            "requestId=11111111-2222-3333-4444-555555555555||time=1796029460||" +
            "ttid=sdk_international@ufhnhpkh9np8t3rs9qda||v=2.0"

        assertEquals(
            "2cf9d4339fe09b8977ae13b599ecae88c912c5a4a3dc1d5f192c41c1b6b900df",
            VendorAccountCrypto.sign(canonical),
        )
    }

    @Test
    fun `channel key matches the cloud-verified implementation`() {
        assertEquals("8ab6879a", VendorAccountCrypto.channelKey())
    }

    @Test
    fun `derives request keys with and without an encryption code`() {
        val requestId = "11111111-2222-3333-4444-555555555555"
        assertArrayEquals(
            hexDecode("65383863353334633730666133626138"),
            VendorAccountCrypto.deriveKey(requestId, null),
        )
        assertArrayEquals(
            hexDecode("33383431616661663839663730343433"),
            VendorAccountCrypto.deriveKey(requestId, "AB12cd34"),
        )
    }

    @Test
    fun `builds the canonical string over signed keys only`() {
        val form = mapOf(
            "a" to "thing.m.user.username.token.get",
            "v" to "2.0",
            "clientId" to "ufhnhpkh9np8t3rs9qda",
            "os" to "Android",
            "appVersion" to "2.0.7",
            "channel" to "oem",
            "osSystem" to "14",
            "sdkVersion" to "7.7.0",
            "deviceCoreVersion" to "7.7.0",
            "platform" to "Pixel 7",
            "timeZoneId" to "UTC",
            "cp" to "gzip",
            "nd" to "1",
            "lang" to "en",
            "ttid" to "sdk_international@ufhnhpkh9np8t3rs9qda",
            "et" to "3",
            "chKey" to "8ab6879a",
            "deviceId" to "fead06fbf6cc65462a77201acbd95eadcb4057e91cb6",
            "time" to "1796029460",
            "requestId" to "11111111-2222-3333-4444-555555555555",
            "postData" to "AAECAwQFBgcICQoL59N0qg/AA7zngNK6D1pgAl7iwnqPo2J0QZW+FEZ3gEvphgr4N79Ow4nEiw4xlBjFSdKmC4yQricH92/ndsHkGOM93a1d3jPhrE/LcYYIk8JJ",
        )

        assertEquals(
            "a=thing.m.user.username.token.get||appVersion=2.0.7||chKey=8ab6879a||" +
                "clientId=ufhnhpkh9np8t3rs9qda||" +
                "deviceId=fead06fbf6cc65462a77201acbd95eadcb4057e91cb6||et=3||lang=en||os=Android||" +
                "postData=e60e59de5b0aa9eb9f1c73c6af017e32||" +
                "requestId=11111111-2222-3333-4444-555555555555||time=1796029460||" +
                "ttid=sdk_international@ufhnhpkh9np8t3rs9qda||v=2.0",
            VendorAccountCrypto.canonicalString(form),
        )
    }

    @Test
    fun `swaps md5 halves the way the protocol requires`() {
        assertEquals("5d41402abc4b2a76b9719d911017c592", VendorAccountCrypto.md5Hex("hello"))
        assertEquals(
            "bc4b2a765d41402a1017c592b9719d91",
            VendorAccountCrypto.swapMd5("hello"),
        )
    }

    @Test
    fun `stable device id matches the cloud-verified implementation`() {
        assertEquals(
            "fead06fbf6cc65462a77201acbd95eadcb4057e91cb6",
            VendorAccountCrypto.stableDeviceId("probe@example.com"),
        )
    }

    @Test
    fun `encrypts post data to the golden bytes`() {
        val key = VendorAccountCrypto.deriveKey("11111111-2222-3333-4444-555555555555", null)
        val payload = buildJsonObject {
            put("countryCode", "31")
            put("username", "probe@example.com")
            put("isUid", false)
        }

        val encoded = VendorAccountCrypto.encryptPostData(key, payload, ByteArray(12) { it.toByte() })

        assertEquals(
            "AAECAwQFBgcICQoL59N0qg/AA7zngNK6D1pgAl7iwnqPo2J0QZW+FEZ3gEvphgr4N79Ow4nEiw4xlBjFSdKmC4yQricH92/ndsHkGOM93a1d3jPhrE/LcYYIk8JJ",
            encoded,
        )
        assertEquals(
            "probe@example.com",
            VendorAccountCrypto.decryptPostData(key, encoded)["username"]!!.toString().trim('"'),
        )
    }

    @Test
    fun `rsa password encryption wraps the md5 digest with the token key`() {
        val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(1024) }.genKeyPair()
        val publicKey = keyPair.public as RSAPublicKey

        val encrypted = VendorAccountCrypto.rsaEncryptPassword(
            password = "s3cret",
            publicKeyDecimal = publicKey.modulus.toString(),
            exponentDecimal = publicKey.publicExponent.toString(),
        )

        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.DECRYPT_MODE, keyPair.private as RSAPrivateKey)
        assertEquals(
            VendorAccountCrypto.md5Hex("s3cret"),
            String(cipher.doFinal(hexDecode(encrypted))),
        )
        assertEquals(128, hexDecode(encrypted).size)
    }
}
