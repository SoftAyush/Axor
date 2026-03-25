package com.axor.util

/**
 * Android implementation (uses JVM).
 */
actual class Lock actual constructor() {
    private val lock = java.util.concurrent.locks.ReentrantLock()
    actual fun lock() = lock.lock()
    actual fun unlock() = lock.unlock()
}
