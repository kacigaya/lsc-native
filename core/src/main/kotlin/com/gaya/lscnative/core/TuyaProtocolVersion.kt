package com.gaya.lscnative.core

enum class TuyaProtocolVersion(val wireTag: String) {
    V3_1("3.1"),
    V3_3("3.3"),
    V3_4("3.4"),
    V3_5("3.5"),
    V3_5_1("3.5.1");

    companion object {
        fun fromWire(value: String?): TuyaProtocolVersion? =
            entries.firstOrNull { it.wireTag == value }
    }
}
