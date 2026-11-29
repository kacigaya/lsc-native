package com.gaya.lscnative.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed class DpValue {
    @Serializable
    @SerialName("bool")
    data class Bool(val value: Boolean) : DpValue()

    @Serializable
    @SerialName("int")
    data class Integer(val value: Long) : DpValue()

    @Serializable
    @SerialName("decimal")
    data class Decimal(val value: Double) : DpValue()

    @Serializable
    @SerialName("text")
    data class Text(val value: String) : DpValue()

    val asBoolean: Boolean? get() = (this as? Bool)?.value

    fun render(): String = when (this) {
        is Bool -> if (value) "on" else "off"
        is Integer -> value.toString()
        is Decimal -> value.toString()
        is Text -> value
    }
}
