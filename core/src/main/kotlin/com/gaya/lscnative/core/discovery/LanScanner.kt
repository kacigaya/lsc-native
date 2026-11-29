package com.gaya.lscnative.core.discovery

import com.gaya.lscnative.core.model.DiscoveredDevice
import kotlinx.coroutines.flow.Flow

interface LanScanner {
    fun scan(): Flow<DiscoveredDevice>
}
