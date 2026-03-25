package com.axor.util

/**
 * Simple CRC32 implementation for data integrity.
 */
object Crc32 {
    private val table = IntArray(256) {
        var c = it
        for (k in 0..7) {
            c = if (c and 1 != 0) 0xEDB88320.toInt() xor (c ushr 1) else c ushr 1
        }
        c
    }

    fun calculate(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size): Int {
        var crc = -1
        for (i in offset until offset + length) {
            crc = table[(crc xor bytes[i].toInt()) and 0xFF] xor (crc ushr 8)
        }
        return crc xor -1
    }
}
