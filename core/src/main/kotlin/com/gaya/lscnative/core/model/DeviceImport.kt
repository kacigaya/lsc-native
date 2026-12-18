package com.gaya.lscnative.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
data class ImportedDevice(
    val id: String,
    val localKey: String,
    val name: String? = null,
    val ip: String? = null,
    val productId: String? = null,
    val mac: String? = null,
    val version: String? = null,
)

@Serializable
private data class DeviceImportFile(
    val devices: List<ImportedDevice>,
)

private val importJson = Json { ignoreUnknownKeys = true }

private fun String?.blankToNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

fun parseDeviceImport(text: String): Result<List<ImportedDevice>> = runCatching {
    val file = try {
        importJson.decodeFromString<DeviceImportFile>(text)
    } catch (e: SerializationException) {
        throw IllegalArgumentException("the file is not a valid device list")
    }
    require(file.devices.isNotEmpty()) { "no devices in file" }
    val seenIds = mutableSetOf<String>()
    file.devices.mapIndexed { index, device ->
        val id = device.id.trim()
        require(id.isNotEmpty()) { "device ${index + 1}: id is empty" }
        val localKey = device.localKey.trim()
        require(localKey.isNotEmpty()) { "device ${index + 1}: localKey is empty" }
        require(seenIds.add(id)) { "duplicate device id: $id" }
        ImportedDevice(
            id = id,
            localKey = localKey,
            name = device.name.blankToNull(),
            ip = device.ip.blankToNull(),
            productId = device.productId.blankToNull(),
            mac = device.mac.blankToNull(),
            version = device.version.blankToNull(),
        )
    }
}
