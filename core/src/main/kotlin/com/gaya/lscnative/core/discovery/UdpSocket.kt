package com.gaya.lscnative.core.discovery

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress

class UdpDatagram(val data: ByteArray, val host: String?, val port: Int)

interface UdpSocket {
    suspend fun receive(): UdpDatagram

    suspend fun send(data: ByteArray, host: String, port: Int)

    fun close()
}

fun interface UdpSocketFactory {
    fun open(bindPort: Int): UdpSocket
}

class RealUdpSocket(bindPort: Int) : UdpSocket {
    private val socket = DatagramSocket(null)

    init {
        try {
            socket.reuseAddress = true
            socket.bind(InetSocketAddress(bindPort))
            socket.broadcast = true
        } catch (t: Throwable) {
            socket.close()
            throw t
        }
    }

    override suspend fun receive(): UdpDatagram = runInterruptible(Dispatchers.IO) {
        val buffer = ByteArray(2048)
        val packet = DatagramPacket(buffer, buffer.size)
        socket.receive(packet)
        UdpDatagram(
            data = buffer.copyOf(packet.length),
            host = packet.address?.hostAddress,
            port = packet.port,
        )
    }

    override suspend fun send(data: ByteArray, host: String, port: Int) {
        runInterruptible(Dispatchers.IO) {
            val address = InetAddress.getByName(host)
            socket.send(DatagramPacket(data, data.size, address, port))
        }
    }

    override fun close() {
        socket.close()
    }
}
