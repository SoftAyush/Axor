package com.axor.util

/**
 * A simple platform-agnostic lock.
 */
expect class Lock() {
    fun lock()
    fun unlock()
}

inline fun <T> Lock.withLock(block: () -> T): T {
    lock()
    try {
        return block()
    } finally {
        unlock()
    }
}
