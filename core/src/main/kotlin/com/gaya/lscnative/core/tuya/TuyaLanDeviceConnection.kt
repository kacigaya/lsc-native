package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DpValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import java.io.EOFException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

class TuyaLanDeviceConnection(
    private val ip: String,
    private val devId: String,
    private val localKey: String,
    private val version: TuyaProtocolVersion,
    private val socketFactory: TcpSocketFactory = TcpSocketFactory { sockIp, port -> RealTcpSocket(sockIp, port) },
    private val scope: CoroutineScope? = null,
    private val connectTimeoutMillis: Int = 5_000,
    private val responseTimeoutMillis: Long = 5_000L,
    private val heartbeatIntervalMillis: Long = 10_000L,
) : LanDeviceConnection {

    private val ownScope = scope ?: CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val incoming = Channel<Map<Int, DpValue>>(Channel.UNLIMITED)
    private val writeMutex = Mutex()
    private val openMutex = Mutex()
    private val pending = AtomicReference<PendingRequest?>(null)
    private val sequence = AtomicLong(if (TuyaFrameCodec.isVersion35(version)) 1L else 0L)
    private val closed = AtomicBoolean(false)
    private var socket: TcpSocket? = null
    private var readerJob: Job? = null
    private var heartbeatJob: Job? = null

    @Volatile
    private var beatAcknowledged = true

    override suspend fun open(): Result<Unit> {
        try {
            openInternal()
            return Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            val cause = TuyaProtocolException("device response timed out", e)
            failConnection(cause)
            return Result.failure(cause)
        } catch (e: CancellationException) {
            failConnection(e)
            throw e
        } catch (t: Throwable) {
            failConnection(t)
            return Result.failure(t)
        }
    }

    override suspend fun queryDps(): Result<Map<Int, DpValue>> {
        val message = try {
            requireOpen()
            exchange(
                TuyaCommand.statusQueryCommand(version),
                TuyaPayloadCodec.statusQueryJson(version, devId, unixSeconds()),
            )
        } catch (e: TimeoutCancellationException) {
            return Result.failure(TuyaProtocolException("status query timed out", e))
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            return Result.failure(t)
        }
        if (message.retCode != 0L) {
            return Result.failure(TuyaProtocolException("device returned error code ${message.retCode}"))
        }
        val dps = TuyaPayloadCodec.parseDps(String(message.payload, Charsets.UTF_8))
            ?: return Result.failure(TuyaProtocolException("status response carried no dps"))
        return Result.success(dps)
    }

    override suspend fun setDp(dpId: Int, value: DpValue): Result<Map<Int, DpValue>> {
        val message = try {
            requireOpen()
            exchange(
                TuyaCommand.controlCommand(version),
                TuyaPayloadCodec.controlJson(version, devId, mapOf(dpId to value), unixSeconds()),
            )
        } catch (e: TimeoutCancellationException) {
            return Result.failure(TuyaProtocolException("control request timed out", e))
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            return Result.failure(t)
        }
        if (message.retCode != 0L) {
            return Result.failure(TuyaProtocolException("device returned error code ${message.retCode}"))
        }
        val dps = TuyaPayloadCodec.parseDps(String(message.payload, Charsets.UTF_8))
        return Result.success(if (dps.isNullOrEmpty()) mapOf(dpId to value) else dps)
    }

    override fun incomingDps(): Flow<Map<Int, DpValue>> = incoming.receiveAsFlow()

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        heartbeatJob?.cancel()
        readerJob?.cancel()
        if (scope == null) ownScope.cancel()
        socket?.let { runCatching(it::close) }
        pending.getAndSet(null)?.waiter?.completeExceptionally(TuyaProtocolException("connection closed"))
        incoming.close()
    }

    private suspend fun openInternal() {
        openMutex.withLock {
            if (closed.get()) throw TuyaProtocolException("connection is closed")
            if (socket != null) return
            val sock = socketFactory.open(ip, TuyaCommand.TCP_PORT)
            socket = sock
            sock.connect(connectTimeoutMillis)
            readerJob = ownScope.launch { readLoop(sock) }
            val response = exchange(
                TuyaCommand.statusQueryCommand(version),
                TuyaPayloadCodec.statusQueryJson(version, devId, unixSeconds()),
            )
            if (response.retCode != 0L) throw TuyaProtocolException("device returned error code ${response.retCode}")
            val dps = TuyaPayloadCodec.parseDps(String(response.payload, Charsets.UTF_8))
                ?.takeIf { it.isNotEmpty() }
                ?: throw TuyaProtocolException("device returned no dps")
            incoming.send(dps)
            beatAcknowledged = true
            writeFrame(TuyaCommand.HEART_BEAT, null)
            heartbeatJob = ownScope.launch { heartbeatLoop() }
        }
    }

    private suspend fun exchange(cmd: Int, json: String?): TuyaFrame {
        val request = PendingRequest(cmd, CompletableDeferred())
        if (!pending.compareAndSet(null, request)) throw TuyaProtocolException("request already in flight")
        try {
            writeFrame(cmd, json)
            return withTimeout(responseTimeoutMillis) { request.waiter.await() }
        } catch (t: Throwable) {
            pending.compareAndSet(request, null)
            if (t is TimeoutCancellationException) failConnection(TuyaProtocolException("device response timed out", t))
            throw t
        }
    }

    private suspend fun writeFrame(cmd: Int, json: String?) {
        val sock = socket ?: throw TuyaProtocolException("connection is not open")
        withTimeout(responseTimeoutMillis) {
            writeMutex.withLock {
                val seq = sequence.getAndIncrement().toInt()
                val frame = TuyaFrameCodec.encodeRequest(version, seq, cmd, json, localKey)
                sock.write(frame)
            }
        }
    }

    private suspend fun readLoop(sock: TcpSocket) {
        val extractor = FrameExtractor(version)
        val buffer = ByteArray(4096)
        try {
            while (true) {
                val read = sock.read(buffer)
                if (read < 0) throw EOFException("device closed the connection")
                if (read == 0) continue
                for (frame in extractor.feed(buffer, read)) handleFrame(frame)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            failConnection(t)
        }
    }

    private suspend fun handleFrame(bytes: ByteArray) {
        val message = try {
            TuyaFrameCodec.decode(version, bytes, localKey)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
        beatAcknowledged = true
        val request = pending.get()
        if (request != null && request.cmd == message.cmd && pending.compareAndSet(request, null)) {
            request.waiter.complete(message)
            return
        }
        if (message.cmd == TuyaCommand.HEART_BEAT) return
        TuyaPayloadCodec.parseDps(String(message.payload, Charsets.UTF_8))?.let { incoming.send(it) }
    }

    private suspend fun heartbeatLoop() {
        try {
            while (true) {
                delay(heartbeatIntervalMillis)
                if (!beatAcknowledged) {
                    failConnection(TuyaProtocolException("heartbeat response missing"))
                    return
                }
                beatAcknowledged = false
                writeFrame(TuyaCommand.HEART_BEAT, null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            failConnection(t)
        }
    }

    private fun failConnection(cause: Throwable) {
        if (!closed.compareAndSet(false, true)) return
        heartbeatJob?.cancel()
        readerJob?.cancel()
        if (scope == null) ownScope.cancel()
        socket?.let { runCatching(it::close) }
        pending.getAndSet(null)?.waiter?.completeExceptionally(cause)
        incoming.close(cause)
    }

    private fun requireOpen() {
        if (closed.get() || socket == null) throw TuyaProtocolException("connection is not open")
    }

    private fun unixSeconds(): Long = System.currentTimeMillis() / 1000L

    private class PendingRequest(val cmd: Int, val waiter: CompletableDeferred<TuyaFrame>)
}
