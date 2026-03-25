package com.axor.util

import java.util.concurrent.locks.ReentrantLock

/**
 * JVM implementation using ReentrantLock.
 */
actual class Lock actual constructor() {
    private val lock = ReentrantLock()
    actual fun lock() = lock.lock()
    actual fun unlock() = lock.unlock()
}
