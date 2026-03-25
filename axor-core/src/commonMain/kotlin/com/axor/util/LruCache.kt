package com.axor.util

/**
 * A simple Least-Recently-Used (LRU) cache.
 */
class LruCache<K : Any, V : Any>(private val maxSize: Int) {
    private val cache = mutableMapOf<K, V>()
    private val lastUsed = mutableListOf<K>()

    fun get(key: K): V? {
        val value = cache[key]
        if (value != null) {
            moveToFront(key)
        }
        return value
    }

    fun put(key: K, value: V) {
        if (cache.containsKey(key)) {
            moveToFront(key)
        } else {
            if (cache.size >= maxSize) {
                val oldest = lastUsed.removeAt(lastUsed.size - 1)
                cache.remove(oldest)
            }
            lastUsed.add(0, key)
        }
        cache[key] = value
    }

    fun remove(key: K) {
        cache.remove(key)
        lastUsed.remove(key)
    }

    fun clear() {
        cache.clear()
        lastUsed.clear()
    }

    private fun moveToFront(key: K) {
        lastUsed.remove(key)
        lastUsed.add(0, key)
    }
}
