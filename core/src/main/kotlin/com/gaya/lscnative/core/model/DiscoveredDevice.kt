package com.gaya.lscnative.core.model

import kotlinx.serialization.Serializable

@Serializable
data class DiscoveredDevice(
    val ip: String,
    val gwId: String,
    val productId: String? = null,
    val version: String? = null,
    val active: Boolean? = null,
    val mac: String? = null,
)
