package com.axor.search

/**
 * An inverted index that maps tokens to primary keys.
 */
class InvertedIndex<K : Any> {
    private val index = mutableMapOf<String, MutableSet<K>>()

    fun add(tokens: Set<String>, key: K) {
        tokens.forEach { token ->
            index.getOrPut(token) { mutableSetOf() }.add(key)
        }
    }

    fun remove(tokens: Set<String>, key: K) {
        tokens.forEach { token ->
            val keys = index[token]
            if (keys != null) {
                keys.remove(key)
                if (keys.isEmpty()) {
                    index.remove(token)
                }
            }
        }
    }

    fun search(tokens: List<String>): Set<K> {
        if (tokens.isEmpty()) return emptySet()
        
        // Simple AND search: intersect keys for all tokens
        var result: Set<K>? = null
        
        tokens.forEach { token ->
            val keys = index[token] ?: return emptySet() // If one token isn't found, AND query fails
            result = if (result == null) keys.toSet() else result!!.intersect(keys)
        }
        
        return result ?: emptySet()
    }

    fun clear() {
        index.clear()
    }
}
