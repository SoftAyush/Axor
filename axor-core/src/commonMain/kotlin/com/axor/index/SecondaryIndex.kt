package com.axor.index

/**
 * Interface for a non-unique secondary index.
 * Maps a secondary key (S) to a set of primary keys (K).
 */
interface SecondaryIndex<S : Any, K : Any> {
    fun put(secondaryKey: S, primaryKey: K)
    fun remove(secondaryKey: S, primaryKey: K)
    fun get(secondaryKey: S): Set<K>
    fun clear()
    fun size(): Int
}

/**
 * An in-memory implementation of [SecondaryIndex] using a [MutableMap] of [MutableSet].
 */
class InMemorySecondaryIndex<S : Any, K : Any> : SecondaryIndex<S, K> {
    private val index = mutableMapOf<S, MutableSet<K>>()
    private var totalCount = 0

    override fun put(secondaryKey: S, primaryKey: K) {
        if (index.getOrPut(secondaryKey) { mutableSetOf() }.add(primaryKey)) {
            totalCount++
        }
    }

    override fun remove(secondaryKey: S, primaryKey: K) {
        if (index[secondaryKey]?.remove(primaryKey) == true) {
            totalCount--
            if (index[secondaryKey]?.isEmpty() == true) {
                index.remove(secondaryKey)
            }
        }
    }

    override fun get(secondaryKey: S): Set<K> {
        return index[secondaryKey] ?: emptySet()
    }

    override fun clear() {
        index.clear()
        totalCount = 0
    }

    override fun size(): Int = totalCount
}
