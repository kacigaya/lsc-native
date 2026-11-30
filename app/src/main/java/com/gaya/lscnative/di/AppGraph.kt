package com.gaya.lscnative.di

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import com.gaya.lscnative.automation.SceneAlarmScheduler
import com.gaya.lscnative.automation.SceneRunner
import com.gaya.lscnative.core.discovery.LanScanner
import com.gaya.lscnative.core.discovery.UdpLanScanner
import com.gaya.lscnative.core.export.VendorAccountClient
import com.gaya.lscnative.core.export.VendorAccountExporter
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.core.tuya.LanDeviceConnection
import com.gaya.lscnative.core.tuya.TuyaLanDeviceConnection
import com.gaya.lscnative.data.DeviceRepositoryImpl
import com.gaya.lscnative.data.DeviceStore
import com.gaya.lscnative.data.KeyVault
import com.gaya.lscnative.data.SceneRepositoryImpl
import com.gaya.lscnative.data.SceneStore
import com.gaya.lscnative.data.SettingsRepositoryImpl
import com.gaya.lscnative.data.SettingsStore
import com.gaya.lscnative.data.deviceDataStore
import com.gaya.lscnative.data.settingsDataStore
import com.gaya.lscnative.device.DeviceSessionManager
import com.gaya.lscnative.device.MulticastLockOwner
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppGraph private constructor(context: Context) {
    private val appContext = context.applicationContext

    private val uncaughtHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "background task failed", throwable)
    }

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + uncaughtHandler)

    var scannerProvider: () -> LanScanner = { UdpLanScanner() }

    private val connectionFactory: (StoredDevice, String) -> LanDeviceConnection =
        { device, localKey ->
            TuyaLanDeviceConnection(
                ip = device.ip,
                devId = device.id,
                localKey = localKey,
                version = device.protocolVersion,
            )
        }

    val keyVault by lazy { KeyVault() }
    val deviceStore by lazy { DeviceStore(appContext.deviceDataStore) }
    val sceneStore by lazy { SceneStore(appContext.deviceDataStore) }
    val settingsStore by lazy { SettingsStore(appContext.settingsDataStore) }
    val multicastLockOwner by lazy {
        MulticastLockOwner {
            val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            wifiManager.createMulticastLock(MULTICAST_LOCK_TAG)
        }
    }
    val deviceSessionManager by lazy {
        DeviceSessionManager(
            connectionFactory = connectionFactory,
            keyVault = keyVault,
            deviceStore = deviceStore,
            scope = appScope,
        )
    }
    val deviceRepository by lazy {
        DeviceRepositoryImpl(
            deviceStore = deviceStore,
            keyVault = keyVault,
            sessionManager = deviceSessionManager,
            connectionFactory = connectionFactory,
            scannerProvider = { scannerProvider() },
            multicastLock = multicastLockOwner,
        )
    }
    val vendorAccountExporter by lazy { VendorAccountClient() }
    val sceneRunner by lazy { SceneRunner(deviceRepository) }
    val sceneAlarmScheduler by lazy { SceneAlarmScheduler(appContext) }
    val sceneRepository by lazy { SceneRepositoryImpl(sceneStore, sceneRunner, sceneAlarmScheduler) }
    val settingsRepository by lazy { SettingsRepositoryImpl(settingsStore) }

    companion object {
        private const val TAG = "AppGraph"
        private const val MULTICAST_LOCK_TAG = "lsc_native_scan"

        @Volatile
        private var instance: AppGraph? = null

        fun get(context: Context): AppGraph =
            instance ?: synchronized(this) {
                instance ?: AppGraph(context).also { graph -> instance = graph }
            }
    }
}
