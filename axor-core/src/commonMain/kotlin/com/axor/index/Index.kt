package com.axor.index

/**
 * Interface for a primary index that maps keys to their position in the log.
 */
interface Index<K : Any> {
    fun put(key: K, position: Long)
    fun get(key: K): Long?
    fun remove(key: K)
    fun clear()
    fun allKeys(): Set<K>
    fun size(): Int
}

/**
 * An in-memory implementation of [Index] using a [MutableMap].
 */
class InMemoryIndex<K : Any> : Index<K> {
    private val keyToPosition = mutableMapOf<K, Long>()

    override fun put(key: K, position: Long) {
        keyToPosition[key] = position
    }

    override fun get(key: K): Long? {
        return keyToPosition[key]
    }

    override fun remove(key: K) {
        keyToPosition.remove(key)
    }

    override fun clear() {
        keyToPosition.clear()
    }

    override fun allKeys(): Set<K> = keyToPosition.keys
    override fun size(): Int = keyToPosition.size
}
