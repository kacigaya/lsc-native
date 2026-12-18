package com.gaya.lscnative.core.net

object LanIpv4 {
    fun isLanLiteral(candidate: String): Boolean {
        val octets = parseOctets(candidate) ?: return false
        val first = octets[0]
        val second = octets[1]
        return (first == 10) ||
            (first == 172 && second in 16..31) ||
            (first == 192 && second == 168) ||
            (first == 169 && second == 254) ||
            (first == 127)
    }

    fun parseOctets(candidate: String): IntArray? {
        val parts = candidate.split('.')
        if (parts.size != 4) return null
        val octets = IntArray(4)
        for ((index, part) in parts.withIndex()) {
            if (part.isEmpty() || part.length > 3 || part.any { it !in '0'..'9' }) return null
            if (part.length > 1 && part[0] == '0') return null
            val value = part.toIntOrNull() ?: return null
            if (value !in 0..255) return null
            octets[index] = value
        }
        return octets
    }
}
