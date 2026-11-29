package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.TuyaProtocolVersion

object TuyaCommand {
    const val CONTROL: Int = 7
    const val STATUS: Int = 8
    const val HEART_BEAT: Int = 9
    const val DP_QUERY: Int = 10
    const val CONTROL_NEW: Int = 13
    const val DP_QUERY_NEW: Int = 16
    const val UPDATEDPS: Int = 18
    const val LAN_EXT_STREAM: Int = 32
    const val AP_CONFIG_SEND_SECURITY_INFO: Int = 36
    const val APP_SEND_BROADCAST: Int = 37

    const val TCP_PORT: Int = 6668

    fun statusQueryCommand(version: TuyaProtocolVersion): Int =
        when (version) {
            TuyaProtocolVersion.V3_1, TuyaProtocolVersion.V3_3 -> DP_QUERY
            else -> DP_QUERY_NEW
        }

    fun controlCommand(version: TuyaProtocolVersion): Int =
        when (version) {
            TuyaProtocolVersion.V3_1, TuyaProtocolVersion.V3_3 -> CONTROL
            else -> CONTROL_NEW
        }
}
