package com.axor.memory

import com.axor.AxorCollection

/**
 * An in-memory implementation of [AxorCollection].
 * Useful for fast temporary data or as a foundation unit for persistence.
 */
class InMemoryCollection<K : Any, V : Any> : AxorCollection<K, V> {
    private val data = mutableMapOf<K, V>()
    private val secondaryIndexes = mutableMapOf<String, Pair<(V) -> Any, com.axor.index.SecondaryIndex<Any, K>>>()
    private val fullTextIndexes = mutableMapOf<String, Pair<(V) -> String, com.axor.search.InvertedIndex<K>>>()

    override fun insert(key: K, value: V) {
        data[key]?.let { oldValue ->
            secondaryIndexes.values.forEach { (extractor, index) ->
                index.remove(extractor(oldValue), key)
            }
            fullTextIndexes.values.forEach { (extractor, index) ->
                index.remove(com.axor.search.Tokenizer.tokenize(extractor(oldValue)), key)
            }
        }
        
        data[key] = value
        
        secondaryIndexes.values.forEach { (extractor, index) ->
            index.put(extractor(value), key)
        }
        fullTextIndexes.values.forEach { (extractor, index) ->
            index.add(com.axor.search.Tokenizer.tokenize(extractor(value)), key)
        }
    }

    override fun get(key: K): V? {
        return data[key]
    }

    override fun update(key: K, value: V) {
        if (!data.containsKey(key)) {
            throw IllegalArgumentException("Key not found for update: $key")
        }
        insert(key, value)
    }

    override fun delete(key: K): Boolean {
        val value = data.remove(key) ?: return false
        secondaryIndexes.values.forEach { (extractor, index) ->
            index.remove(extractor(value), key)
        }
        fullTextIndexes.values.forEach { (extractor, index) ->
            index.remove(com.axor.search.Tokenizer.tokenize(extractor(value)), key)
        }
        return true
    }

    override fun getAll(): List<V> {
        return data.values.toList()
    }

    override fun size(): Int = data.size

    override fun isEmpty(): Boolean = data.isEmpty()

    override fun query(): com.axor.query.AxorQuery<K, V> {
        return com.axor.query.AxorQuery { query ->
            var results = data.values.toList()

            query.filter?.let { results = results.filter(it) }
            query.sortComparator?.let { results = results.sortedWith(it) }
            query.offset?.let { results = results.drop(it) }
            query.limit?.let { results = results.take(it) }

            results
        }
    }

    override fun <S : Any> createIndex(name: String, extractor: (V) -> S) {
        val index = com.axor.index.InMemorySecondaryIndex<S, K>()
        @Suppress("UNCHECKED_CAST")
        secondaryIndexes[name] = (extractor as (V) -> Any) to (index as com.axor.index.SecondaryIndex<Any, K>)
        
        data.forEach { (k, v) ->
            index.put(extractor(v), k)
        }
    }

    override fun <S : Any> find(indexName: String, value: S): List<V> {
        val indexPair = secondaryIndexes[indexName] ?: throw IllegalArgumentException("Index not found: $indexName")
        @Suppress("UNCHECKED_CAST")
        val index = indexPair.second as com.axor.index.SecondaryIndex<S, K>
        return index.get(value).mapNotNull { get(it) }
    }

    override fun createFullTextSearchIndex(name: String, extractor: (V) -> String) {
        val index = com.axor.search.InvertedIndex<K>()
        fullTextIndexes[name] = extractor to index
        
        data.forEach { (k, v) ->
            index.add(com.axor.search.Tokenizer.tokenize(extractor(v)), k)
        }
    }

    override fun search(indexName: String, query: String): List<V> {
        val indexPair = fullTextIndexes[indexName] ?: throw IllegalArgumentException("Full-text index not found: $indexName")
        val index = indexPair.second
        val tokens = com.axor.search.Tokenizer.tokenize(query).toList()
        return index.search(tokens).mapNotNull { get(it) }
    }

    override fun compact() {
        // No-op for in-memory collections
    }

    override fun drop() {
        data.clear()
        secondaryIndexes.clear()
        fullTextIndexes.clear()
    }
}
