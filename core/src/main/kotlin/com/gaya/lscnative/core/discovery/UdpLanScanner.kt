package com.gaya.lscnative.core.discovery

import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.core.net.LanIpv4
import com.gaya.lscnative.core.tuya.Frame35
import com.gaya.lscnative.core.tuya.TuyaCommand
import com.gaya.lscnative.core.tuya.TuyaCrypto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class UdpLanScanner(
    securityKeyHex: String = DEFAULT_SECURITY_KEY_HEX,
    private val scanWindowMillis: Long = 15_000L,
    private val secondBroadcastDelayMillis: Long = 3_000L,
    private val socketFactory: UdpSocketFactory = UdpSocketFactory { port -> RealUdpSocket(port) },
    private val localAddress: () -> String? = ::defaultLocalIpv4,
    private val subnetBroadcastAddress: () -> String? = ::defaultSubnetBroadcastIpv4,
) : LanScanner {

    private val securityKey: ByteArray = TuyaCrypto.hexDecode(securityKeyHex)

    init {
        require(securityKey.size == 16) { "security key must decode to 16 bytes" }
    }

    private val candidateKeys: List<ByteArray> = sequence {
        yield(deviceAnnouncementKey())
        yield(securityKey)
        yield(ByteArray(KEY_LENGTH))
    }
        .distinctBy { it.contentHashCode() }
        .toList()

    override fun scan(): Flow<DiscoveredDevice> = channelFlow {
        val seen = ConcurrentHashMap.newKeySet<String>()
        val broadcastSequence = AtomicLong(1)
        val sockets = ArrayList<UdpSocket>()
        try {
            val probe = openProbeSocket()
            sockets += probe
            val listeners = LISTEN_PORTS.mapNotNull(::listenOrNull)
            sockets += listeners
            if (listeners.isEmpty()) throw IOException("cannot listen on UDP ports ${LISTEN_PORTS.joinToString()}")
            for (target in sockets) {
                launch { listenLoop(target, seen) }
            }
            sendDiscoveryBroadcast(probe, GLOBAL_BROADCAST, broadcastSequence)
            launch {
                delay(secondBroadcastDelayMillis)
                sendDiscoveryBroadcast(probe, subnetBroadcastAddress() ?: GLOBAL_BROADCAST, broadcastSequence)
            }
            launch {
                delay(secondBroadcastDelayMillis * 2)
                sendDiscoveryBroadcast(probe, GLOBAL_BROADCAST, broadcastSequence)
            }
            delay(scanWindowMillis)
        } finally {
            sockets.forEach { runCatching(it::close) }
        }
    }

    private fun openProbeSocket(): UdpSocket =
        try {
            socketFactory.open(PROBE_SOURCE_PORT)
        } catch (e: Exception) {
            socketFactory.open(0)
        }

    private fun listenOrNull(port: Int): UdpSocket? =
        try {
            socketFactory.open(port)
        } catch (e: Exception) {
            null
        }

    private suspend fun ProducerScope<DiscoveredDevice>.listenLoop(socket: UdpSocket, seen: MutableSet<String>) {
        while (true) {
            val datagram = try {
                socket.receive()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return
            }
            val device = parseDiscoveryDatagram(datagram.data, candidateKeys) ?: continue
            if (TuyaProtocolVersion.fromWire(device.version) == TuyaProtocolVersion.V3_1) continue
            if (seen.add("${device.gwId}|${device.ip}|${device.version}")) send(device)
        }
    }

    private suspend fun sendDiscoveryBroadcast(socket: UdpSocket, host: String, sequence: AtomicLong) {
        val json = buildJsonObject {
            put("ip", localAddress() ?: "")
            put("from", "app")
        }.toString()
        val frame = Frame35.encode(
            seq = sequence.getAndIncrement().toInt(),
            cmd = TuyaCommand.APP_SEND_BROADCAST,
            plaintext = json.toByteArray(Charsets.UTF_8),
            key = securityKey,
        )
        try {
            socket.send(frame, host, DISCOVERY_PORT)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
    }

    companion object {
        const val DEFAULT_SECURITY_KEY_HEX = "c6f23aef1cafb170b8d812d7509c8e6d"
        const val DISCOVERY_PORT = 7000
        const val PROBE_SOURCE_PORT = 6000
        const val GLOBAL_BROADCAST = "255.255.255.255"
        const val KEY_LENGTH = 16
        val LISTEN_PORTS = listOf(6666, 6667, 7000)
    }
}

private val AP_CONFIG_COMMANDS = setOf(17, 21)

internal fun deviceAnnouncementKey(): ByteArray {
    val digest = java.security.MessageDigest.getInstance("MD5")
    return digest.digest("yGAdlopoPVldABfn".toByteArray(Charsets.US_ASCII))
}

internal fun parseDiscoveryDatagram(data: ByteArray, candidateKeys: List<ByteArray>): DiscoveredDevice? {
    if (data.size >= 4 && TuyaCrypto.readU32(data, 0).toInt() == Frame35.PREFIX) {
        for (key in candidateKeys) {
            val decoded = runCatching { Frame35.decode(data, key = key) }.getOrNull() ?: continue
            if (decoded.cmd in AP_CONFIG_COMMANDS) return null
            parseDiscoveryJson(String(decoded.plaintext, Charsets.UTF_8))?.let { return it }
        }
        return null
    }
    parseDiscoveryJson(String(data, Charsets.UTF_8))?.let { return it }
    for (key in candidateKeys) {
        val decrypted = runCatching { TuyaCrypto.ecbDecrypt(key, data) }.getOrNull() ?: continue
        parseDiscoveryJson(String(decrypted, Charsets.UTF_8))?.let { return it }
    }
    return null
}

internal fun parseDiscoveryJson(text: String): DiscoveredDevice? {
    val root = runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return null
    val ip = root.stringField("ip") ?: return null
    if (!LanIpv4.isLanLiteral(ip)) return null
    val gwId = root.stringField("gwId") ?: return null
    return DiscoveredDevice(
        ip = ip,
        gwId = gwId,
        productId = root.stringField("productKey"),
        version = root.stringField("version"),
        active = activeField(root["active"]),
        mac = root.stringField("mac"),
    )
}

private fun JsonObject.stringField(key: String): String? {
    val element = this[key] ?: return null
    if (element !is JsonPrimitive || !element.isString) return null
    return element.content
}

private fun activeField(element: JsonElement?): Boolean? =
    when (element) {
        null, is JsonNull -> null
        is JsonPrimitive -> when {
            element.isString -> null
            element.content == "true" -> true
            element.content == "false" -> false
            else -> element.content.toIntOrNull()?.let { it != 0 }
        }
        else -> null
    }

internal fun defaultLocalIpv4(): String? = siteLocalInterfaceAddresses().firstOrNull()?.address?.hostAddress

internal fun defaultSubnetBroadcastIpv4(): String? =
    siteLocalInterfaceAddresses().firstOrNull()?.broadcast?.hostAddress

private fun siteLocalInterfaceAddresses(): List<java.net.InterfaceAddress> =
    runCatching {
        NetworkInterface.getNetworkInterfaces().asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.interfaceAddresses.asSequence() }
            .filter { it.address is Inet4Address && it.address.isSiteLocalAddress }
            .toList()
    }.getOrDefault(emptyList())
