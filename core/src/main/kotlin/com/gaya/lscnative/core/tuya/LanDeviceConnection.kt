package com.gaya.lscnative.core.tuya

import com.gaya.lscnative.core.model.DpValue
import kotlinx.coroutines.flow.Flow

interface LanDeviceConnection : AutoCloseable {
    suspend fun open(): Result<Unit>

    suspend fun queryDps(): Result<Map<Int, DpValue>>

    suspend fun setDp(dpId: Int, value: DpValue): Result<Map<Int, DpValue>>

    fun incomingDps(): Flow<Map<Int, DpValue>>
}
