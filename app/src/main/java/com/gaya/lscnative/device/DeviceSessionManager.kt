package com.gaya.lscnative.device

import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.core.tuya.LanDeviceConnection
import com.gaya.lscnative.data.DeviceStore
import com.gaya.lscnative.data.KeyVault
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DeviceSessionManager(
    private val connectionFactory: (StoredDevice, String) -> LanDeviceConnection,
    private val keyVault: KeyVault,
    private val deviceStore: DeviceStore,
    private val scope: CoroutineScope,
) {
    private val knownDevices = MutableStateFlow<Map<String, StoredDevice>>(emptyMap())
    private val devicesLoaded = CompletableDeferred<Unit>()
    private val sessions = ConcurrentHashMap<String, DeviceSession>()

    init {
        scope.launch {
            deviceStore.devices().collect { devices ->
                knownDevices.value = devices.associateBy { device -> device.id }
                devicesLoaded.complete(Unit)
            }
        }
    }

    fun status(deviceId: String): Flow<DeviceStatus> = sessionFor(deviceId).status.asStateFlow()

    suspend fun send(deviceId: String, dpId: Int, value: DpValue): Result<Unit> {
        val outcome = useConnection(deviceId) { connection -> connection.setDp(dpId, value) }
        outcome.onSuccess { dps -> publishExchange(deviceId, dps) }
        return outcome.map { }
    }

    suspend fun query(deviceId: String): Result<Map<Int, DpValue>> {
        val outcome = useConnection(deviceId) { connection -> connection.queryDps() }
        outcome.onSuccess { dps -> publishExchange(deviceId, dps) }
        return outcome
    }

    fun invalidate(deviceId: String) {
        sessions.remove(deviceId)?.shutdown()
    }

    fun closeAll() {
        sessions.keys.toList().forEach(::invalidate)
    }

    private fun sessionFor(deviceId: String): DeviceSession =
        sessions.computeIfAbsent(deviceId) { deviceId -> DeviceSession(deviceId).also(DeviceSession::beginWatching) }

    private suspend fun <T> useConnection(
        deviceId: String,
        operation: suspend (LanDeviceConnection) -> Result<T>,
    ): Result<T> {
        devicesLoaded.await()
        val live = sessions[deviceId]?.connection
        if (live != null) {
            val outcome = operation(live)
            if (outcome.isSuccess) return outcome
        }
        return openTemporarily(deviceId, operation)
    }

    private suspend fun <T> openTemporarily(
        deviceId: String,
        operation: suspend (LanDeviceConnection) -> Result<T>,
    ): Result<T> {
        val device = knownDevices.value[deviceId]
            ?: return Result.failure(IllegalStateException("device not stored: $deviceId"))
        if (device.localKeyEncrypted.isEmpty()) {
            return Result.failure(IllegalStateException("device key unavailable: $deviceId"))
        }
        val plainKey = try {
            keyVault.open(device.localKeyEncrypted)
        } catch (throwable: Throwable) {
            return Result.failure(throwable)
        }
        val connection = connectionFactory(device, plainKey)
        return try {
            connection.open().getOrThrow()
            operation(connection)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (throwable: Throwable) {
            Result.failure(throwable)
        } finally {
            runCatching { connection.close() }
        }
    }

    private fun publishExchange(deviceId: String, dps: Map<Int, DpValue>) {
        val session = sessions[deviceId]
        val merged = session?.status?.value?.dps?.plus(dps) ?: dps
        session?.publish(DeviceStatus(deviceId, online = true, dps = merged, updatedAtMillis = System.currentTimeMillis()))
        persistCachedDps(deviceId, merged)
    }

    private fun publishOnline(session: DeviceSession, dps: Map<Int, DpValue>) {
        session.publish(DeviceStatus(session.deviceId, online = true, dps = dps, updatedAtMillis = System.currentTimeMillis()))
        persistCachedDps(session.deviceId, dps)
    }

    private fun persistCachedDps(deviceId: String, dps: Map<Int, DpValue>) {
        if (knownDevices.value[deviceId]?.cachedDps == dps) return
        scope.launch {
            deviceStore.mutateDevices { stored ->
                stored.map { device -> if (device.id == deviceId) device.copy(cachedDps = dps) else device }
            }
        }
    }

    private suspend fun maintain(session: DeviceSession) {
        devicesLoaded.await()
        var backoffMillis = INITIAL_BACKOFF_MILLIS
        while (currentCoroutineContext().isActive) {
            val device = knownDevices.value[session.deviceId]
            if (device == null || device.localKeyEncrypted.isEmpty()) {
                session.publish(offlineStatus(session, session.status.value.dps))
                return
            }
            val plainKey = try {
                keyVault.open(device.localKeyEncrypted)
            } catch (throwable: Throwable) {
                backoffMillis = awaitRetry(session, backoffMillis, device.cachedDps)
                continue
            }
            val connection = connectionFactory(device, plainKey)
            val initialDps = try {
                connection.open().getOrThrow()
                connection.queryDps().getOrThrow()
            } catch (throwable: Throwable) {
                runCatching { connection.close() }
                backoffMillis = awaitRetry(session, backoffMillis, device.cachedDps)
                continue
            }
            backoffMillis = INITIAL_BACKOFF_MILLIS
            session.attach(connection)
            publishOnline(session, device.cachedDps + initialDps)
            try {
                supervise(session, connection)
            } finally {
                session.detach(connection)
                session.publish(offlineStatus(session, session.status.value.dps))
            }
            backoffMillis = awaitRetry(session, backoffMillis, session.status.value.dps)
        }
    }

    private suspend fun awaitRetry(session: DeviceSession, backoffMillis: Long, cachedDps: Map<Int, DpValue>): Long {
        session.publish(offlineStatus(session, cachedDps))
        delay(backoffMillis)
        return (backoffMillis * 2).coerceAtMost(MAX_BACKOFF_MILLIS)
    }

    private fun offlineStatus(session: DeviceSession, dps: Map<Int, DpValue>): DeviceStatus =
        DeviceStatus(session.deviceId, online = false, dps = dps, updatedAtMillis = System.currentTimeMillis())

    private suspend fun supervise(session: DeviceSession, connection: LanDeviceConnection) = coroutineScope {
        launch {
            connection.incomingDps().collect { dps ->
                publishOnline(session, session.status.value.dps + dps)
            }
        }
        launch {
            while (true) {
                delay(HEARTBEAT_INTERVAL_MILLIS)
                val fresh = connection.queryDps().getOrThrow()
                publishOnline(session, fresh)
            }
        }
    }

    private inner class DeviceSession(val deviceId: String) {
        val status = MutableStateFlow(initialStatus())

        @Volatile
        private var activeConnection: LanDeviceConnection? = null

        private var watcherJob: Job? = null
        private var monitorJob: Job? = null

        val connection: LanDeviceConnection? get() = activeConnection

        fun beginWatching() {
            watcherJob = scope.launch {
                status.subscriptionCount.collect { count ->
                    if (count > 0) startMonitor() else stopMonitor()
                }
            }
        }

        fun attach(connection: LanDeviceConnection) {
            activeConnection = connection
        }

        fun detach(connection: LanDeviceConnection) {
            if (activeConnection === connection) {
                activeConnection = null
                runCatching { connection.close() }
            }
        }

        fun publish(update: DeviceStatus) {
            status.value = update
        }

        fun shutdown() {
            watcherJob?.cancel()
            watcherJob = null
            stopMonitor()
        }

        private fun startMonitor() {
            if (monitorJob?.isActive == true) return
            monitorJob = scope.launch { maintain(this@DeviceSession) }
        }

        private fun stopMonitor() {
            monitorJob?.cancel()
            monitorJob = null
            activeConnection?.let { connection -> runCatching { connection.close() } }
            activeConnection = null
        }

        private fun initialStatus(): DeviceStatus {
            val cached = knownDevices.value[deviceId]?.cachedDps ?: emptyMap()
            return DeviceStatus(deviceId, online = false, dps = cached, updatedAtMillis = 0L)
        }
    }

    companion object {
        private const val INITIAL_BACKOFF_MILLIS = 1_000L
        private const val MAX_BACKOFF_MILLIS = 30_000L
        private const val HEARTBEAT_INTERVAL_MILLIS = 30_000L
    }
}
