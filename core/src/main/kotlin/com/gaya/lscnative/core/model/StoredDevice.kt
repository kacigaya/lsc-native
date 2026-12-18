package com.gaya.lscnative.core.model

import com.gaya.lscnative.core.TuyaProtocolVersion
import kotlinx.serialization.Serializable

enum class DeviceCategory { PLUG, LIGHT, STRIP, SENSOR, CAMERA, OTHER }

@Serializable
data class StoredDevice(
    val id: String,
    val name: String,
    val ip: String,
    val localKeyEncrypted: String = "",
    val productId: String? = null,
    val mac: String? = null,
    val protocolVersion: TuyaProtocolVersion = TuyaProtocolVersion.V3_3,
    val category: DeviceCategory = DeviceCategory.OTHER,
    val cachedDps: Map<Int, DpValue> = emptyMap(),
    val addressVerified: Boolean = true,
)
