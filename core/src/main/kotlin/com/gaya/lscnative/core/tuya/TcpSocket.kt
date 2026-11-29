package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.net.LanIpv4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import java.net.InetSocketAddress
import java.net.Socket

interface TcpSocket {
    suspend fun connect(timeoutMillis: Int)

    suspend fun write(bytes: ByteArray)

    suspend fun read(into: ByteArray): Int

    fun close()
}

fun interface TcpSocketFactory {
    fun open(ip: String, port: Int): TcpSocket
}

class RealTcpSocket(private val ip: String, private val port: Int) : TcpSocket {
    private val socket = Socket()

    init {
        require(LanIpv4.isLanLiteral(ip)) { "refusing connection to non-LAN address: $ip" }
        socket.tcpNoDelay = true
    }

    override suspend fun connect(timeoutMillis: Int) {
        runInterruptible(Dispatchers.IO) {
            socket.connect(InetSocketAddress(ip, port), timeoutMillis)
        }
    }

    override suspend fun write(bytes: ByteArray) {
        runInterruptible(Dispatchers.IO) {
            socket.getOutputStream().apply {
                write(bytes)
                flush()
            }
        }
    }

    override suspend fun read(into: ByteArray): Int =
        runInterruptible(Dispatchers.IO) { socket.getInputStream().read(into) }

    override fun close() {
        socket.close()
    }
}
