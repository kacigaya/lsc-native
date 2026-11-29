package com.gaya.lscnative.device

import android.net.wifi.WifiManager

class MulticastLockOwner(private val lockProvider: () -> WifiManager.MulticastLock) {

    private var refCount = 0
    private var heldLock: WifiManager.MulticastLock? = null

    @Synchronized
    fun acquire() {
        if (refCount == 0) {
            val lock = lockProvider()
            lock.acquire()
            heldLock = lock
        }
        refCount++
    }

    @Synchronized
    fun release() {
        if (refCount == 0) return
        refCount--
        if (refCount == 0) {
            heldLock?.release()
            heldLock = null
        }
    }
}
