package com.gaya.lscnative.ui.mocks

import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DeviceCategory
import com.gaya.lscnative.core.model.DeviceStatus
import com.gaya.lscnative.core.model.DpValue
import com.gaya.lscnative.core.model.Schedule
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.core.model.SceneAction
import com.gaya.lscnative.core.model.StoredDevice
import com.gaya.lscnative.core.model.WeekDay

internal val MockCeilingLight = StoredDevice(
    id = "mock-ceiling-light",
    name = "Ceiling light",
    ip = "192.168.1.42",
    productId = "vtnmn9ha",
    mac = "F0:08:F1:C2:33:6A",
    protocolVersion = TuyaProtocolVersion.V3_3,
    category = DeviceCategory.LIGHT,
    cachedDps = mapOf(
        20 to DpValue.Bool(true),
        22 to DpValue.Integer(820),
    ),
)

internal val MockDeskLamp = StoredDevice(
    id = "mock-desk-lamp",
    name = "Desk lamp",
    ip = "192.168.1.47",
    productId = "keycjclq",
    mac = "D8:F7:63:0A:51:BC",
    protocolVersion = TuyaProtocolVersion.V3_3,
    category = DeviceCategory.LIGHT,
    cachedDps = mapOf(
        20 to DpValue.Bool(false),
        22 to DpValue.Integer(260),
    ),
)

internal val MockTvStrip = StoredDevice(
    id = "mock-tv-strip",
    name = "TV strip",
    ip = "192.168.1.63",
    productId = "qqkufdsk",
    mac = "AC:1F:74:9E:02:D1",
    protocolVersion = TuyaProtocolVersion.V3_4,
    category = DeviceCategory.STRIP,
    cachedDps = mapOf(
        20 to DpValue.Bool(true),
        22 to DpValue.Integer(500),
    ),
)

internal val MockSmartPlug = StoredDevice(
    id = "mock-smart-plug",
    name = "Coffee maker",
    ip = "192.168.1.55",
    productId = "ockksvsn",
    mac = "54:E2:3F:11:88:C4",
    protocolVersion = TuyaProtocolVersion.V3_3,
    category = DeviceCategory.PLUG,
    cachedDps = mapOf(
        20 to DpValue.Bool(true),
    ),
)

internal val MockFrontDoorCamera = StoredDevice(
    id = "mock-front-door-camera",
    name = "Front door",
    ip = "192.168.1.81",
    productId = "bpmnxsyz",
    mac = "7C:F2:31:AA:09:5D",
    protocolVersion = TuyaProtocolVersion.V3_5,
    category = DeviceCategory.CAMERA,
)

internal val MockClimateSensor = StoredDevice(
    id = "mock-climate-sensor",
    name = "Climate sensor",
    ip = "192.168.1.70",
    productId = "wbrzkjmn",
    mac = "C8:1F:2E:44:B1:70",
    protocolVersion = TuyaProtocolVersion.V3_3,
    category = DeviceCategory.SENSOR,
)

internal val MockDevices = listOf(
    MockCeilingLight,
    MockTvStrip,
    MockDeskLamp,
    MockSmartPlug,
    MockFrontDoorCamera,
    MockClimateSensor,
)

internal val MockStatuses = mapOf(
    "mock-ceiling-light" to DeviceStatus(
        deviceId = "mock-ceiling-light",
        online = true,
        dps = mapOf(20 to DpValue.Bool(true), 22 to DpValue.Integer(820)),
    ),
    "mock-desk-lamp" to DeviceStatus(
        deviceId = "mock-desk-lamp",
        online = true,
        dps = mapOf(20 to DpValue.Bool(false), 22 to DpValue.Integer(260)),
    ),
    "mock-tv-strip" to DeviceStatus(
        deviceId = "mock-tv-strip",
        online = false,
        dps = emptyMap(),
    ),
    "mock-smart-plug" to DeviceStatus(
        deviceId = "mock-smart-plug",
        online = true,
        dps = mapOf(20 to DpValue.Bool(true)),
    ),
    "mock-front-door-camera" to DeviceStatus(
        deviceId = "mock-front-door-camera",
        online = true,
        dps = emptyMap(),
    ),
    "mock-climate-sensor" to DeviceStatus(
        deviceId = "mock-climate-sensor",
        online = true,
        dps = emptyMap(),
    ),
)

internal data class MockRoom(val name: String, val devices: List<StoredDevice>)

internal val MockRooms = listOf(
    MockRoom(
        name = "Living room",
        devices = listOf(MockCeilingLight, MockTvStrip, MockClimateSensor),
    ),
    MockRoom(name = "Bedroom", devices = listOf(MockDeskLamp)),
    MockRoom(name = "Kitchen", devices = listOf(MockSmartPlug)),
    MockRoom(name = "Hallway", devices = listOf(MockFrontDoorCamera)),
)

internal val MockScenes = listOf(
    Scene(
        id = "mock-morning",
        name = "Good morning",
        actions = listOf(
            SceneAction("mock-ceiling-light", 20, DpValue.Bool(true)),
            SceneAction("mock-ceiling-light", 22, DpValue.Integer(900)),
        ),
        schedule = Schedule(
            minuteOfDay = 7 * 60,
            days = setOf(WeekDay.MON, WeekDay.TUE, WeekDay.WED, WeekDay.THU, WeekDay.FRI),
        ),
    ),
    Scene(
        id = "mock-movie",
        name = "Movie night",
        actions = listOf(
            SceneAction("mock-tv-strip", 20, DpValue.Bool(true)),
            SceneAction("mock-desk-lamp", 20, DpValue.Bool(false)),
            SceneAction("mock-ceiling-light", 22, DpValue.Integer(150)),
        ),
    ),
    Scene(
        id = "mock-away",
        name = "Away",
        actions = listOf(
            SceneAction("mock-ceiling-light", 20, DpValue.Bool(false)),
            SceneAction("mock-smart-plug", 20, DpValue.Bool(false)),
        ),
        schedule = Schedule(minuteOfDay = 22 * 60 + 30, days = emptySet()),
    ),
)

internal val MockTemperatureHistory = listOf(
    19.2f,
    19.4f,
    19.8f,
    20.3f,
    20.9f,
    21.4f,
    21.8f,
    22.1f,
    22.5f,
    22.4f,
    22.2f,
    22.5f,
)
