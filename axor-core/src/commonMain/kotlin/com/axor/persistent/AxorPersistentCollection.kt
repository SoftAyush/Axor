package com.axor.persistent

import com.axor.AxorCollection
import com.axor.index.Index
import com.axor.serialization.AxorSerializer
import com.axor.storage.StorageEngine
import kotlin.reflect.KClass
import com.axor.util.withLock
import com.axor.util.Lock

/**
 * A persistent implementation of [AxorCollection].
 * Writes every operation to an append-only log.
 * Uses an [Index] for fast O(1) lookups.
 */
class AxorPersistentCollection<K : Any, V : Any> internal constructor(
    private val name: String,
    private val database: AxorPersistentDatabase,
    private val keyClass: KClass<K>,
    private val valueClass: KClass<V>,
    private val storage: StorageEngine,
    private val serializer: AxorSerializer,
    private val index: Index<K>,
    private val secondaryIndexes: MutableMap<String, Pair<(V) -> Any, com.axor.index.SecondaryIndex<Any, K>>> = mutableMapOf(),
    private val fullTextIndexes: MutableMap<String, Pair<(V) -> String, com.axor.search.InvertedIndex<K>>> = mutableMapOf(),
    private val cache: com.axor.util.LruCache<K, V> = com.axor.util.LruCache(1000)
) : AxorCollection<K, V> {
    
    init {
        replayLog()
    }

    private fun replayLog() {
        index.clear()
        secondaryIndexes.values.forEach { it.second.clear() }
        fullTextIndexes.values.forEach { it.second.clear() }
        cache.clear()
        
        var currentPosition = 0L
        val totalSize = storage.size()
        
        while (currentPosition < totalSize) {
            val (recordedKeyBytes, recordedValueBytes) = storage.readRecord(currentPosition)
            
            val key = serializer.deserialize(recordedKeyBytes, keyClass)
            
            // Primary index
            index.put(key, currentPosition)
            
            // Other indexes need the value
            if (secondaryIndexes.isNotEmpty() || fullTextIndexes.isNotEmpty()) {
                val value = serializer.deserialize(recordedValueBytes, valueClass)
                
                // Secondary indexes
                secondaryIndexes.values.forEach { (extractor, sIndex) ->
                    sIndex.put(extractor(value), key)
                }
                
                // Full-text indexes
                fullTextIndexes.values.forEach { (extractor, ftIndex) ->
                    ftIndex.add(com.axor.search.Tokenizer.tokenize(extractor(value)), key)
                }
            }
            
            // Advance: Header(8) + KeyLens + ValueLens + CRC(4)
            currentPosition += 8 + recordedKeyBytes.size + recordedValueBytes.size + 4
        }
    }

    override fun insert(key: K, value: V) {
        val tx = database.getCurrentTransaction()
        if (tx != null) {
            tx.stageInsert(name, key, value)
        } else {
            database.getWriteLock().withLock {
                // Invalidate cache if updating
                cache.remove(key)
                
                // If updating, remove old value from indexes
                get(key)?.let { oldValue ->
                    removeFromIndexes(key, oldValue)
                }
                
                commitInsert(key, value)
                
                // Add to indexes and cache
                addToIndexes(key, value)
                cache.put(key, value)
            }
        }
    }

    internal fun removeFromIndexes(key: K, oldValue: V) {
        secondaryIndexes.values.forEach { (extractor, sIndex) ->
            sIndex.remove(extractor(oldValue), key)
        }
        fullTextIndexes.values.forEach { (extractor, ftIndex) ->
            ftIndex.remove(com.axor.search.Tokenizer.tokenize(extractor(oldValue)), key)
        }
    }

    internal fun addToIndexes(key: K, value: V) {
        secondaryIndexes.values.forEach { (extractor, sIndex) ->
            sIndex.put(extractor(value), key)
        }
        fullTextIndexes.values.forEach { (extractor, ftIndex) ->
            ftIndex.add(com.axor.search.Tokenizer.tokenize(extractor(value)), key)
        }
    }

    internal fun getCache() = cache

    internal fun commitInsert(key: K, value: V) {
        val keyBytes = serializer.serialize(key, keyClass)
        val valueBytes = serializer.serialize(value, valueClass)
        val position = storage.append(keyBytes, valueBytes)
        index.put(key, position)
    }


    @Suppress("UNCHECKED_CAST")
    override fun get(key: K): V? {
        val tx = database.getCurrentTransaction()
        if (tx != null) {
            val stagedDeletes = tx.getStagedDeletes(name)
            if (key in stagedDeletes) return null
            
            val stagedInserts = tx.getStagedInserts(name)
            if (key in stagedInserts) return stagedInserts[key] as V
        }
        
        // Check cache first
        cache.get(key)?.let { return it }
        
        val position = index.get(key) ?: return null
        val (_, valueBytes) = storage.readRecord(position)
        val value = serializer.deserialize(valueBytes, valueClass)
        
        // Put in cache
        cache.put(key, value)
        
        return value
    }

    override fun update(key: K, value: V) {
        if (get(key) == null) {
            throw IllegalArgumentException("Key not found for update: $key")
        }
        insert(key, value)
    }

    override fun delete(key: K): Boolean {
        val tx = database.getCurrentTransaction()
        if (tx != null) {
            tx.stageDelete(name, key)
            return true
        } else {
            return database.getWriteLock().withLock {
                val oldValue = get(key)
                index.remove(key)
                cache.remove(key)
                
                if (oldValue != null) {
                    secondaryIndexes.values.forEach { (extractor, sIndex) ->
                        sIndex.remove(extractor(oldValue), key)
                    }
                    fullTextIndexes.values.forEach { (extractor, ftIndex) ->
                        ftIndex.remove(com.axor.search.Tokenizer.tokenize(extractor(oldValue)), key)
                    }
                }
                true
            }
        }
    }

    override fun getAll(): List<V> {
        return index.allKeys().mapNotNull { get(it) }
    }

    override fun size(): Int = index.size()

    override fun query(): com.axor.query.AxorQuery<K, V> {
        return com.axor.query.AxorQuery { query ->
            var results = getAll()

            query.filter?.let { results = results.filter(it) }
            query.sortComparator?.let { results = results.sortedWith(it) }
            query.offset?.let { results = results.drop(it) }
            query.limit?.let { results = results.take(it) }

            results
        }
    }

    override fun <S : Any> createIndex(name: String, extractor: (V) -> S) {
        database.getWriteLock().withLock {
            @Suppress("UNCHECKED_CAST")
            val sIndex = com.axor.index.InMemorySecondaryIndex<S, K>() as com.axor.index.SecondaryIndex<Any, K>
            secondaryIndexes[name] = (extractor as (V) -> Any) to sIndex
            
            // Rebuild this index from existing data
            index.allKeys().forEach { k ->
                get(k)?.let { v ->
                    sIndex.put(extractor(v), k)
                }
            }
        }
    }

    override fun <S : Any> find(indexName: String, value: S): List<V> {
        val indexPair = secondaryIndexes[indexName] ?: throw IllegalArgumentException("Index not found: $indexName")
        @Suppress("UNCHECKED_CAST")
        val sIndex = indexPair.second as com.axor.index.SecondaryIndex<S, K>
        return sIndex.get(value).mapNotNull { get(it) }
    }

    override fun createFullTextSearchIndex(name: String, extractor: (V) -> String) {
        database.getWriteLock().withLock {
            val ftIndex = com.axor.search.InvertedIndex<K>()
            fullTextIndexes[name] = extractor to ftIndex
            
            // Rebuild fromExisting data
            index.allKeys().forEach { k ->
                get(k)?.let { v ->
                    ftIndex.add(com.axor.search.Tokenizer.tokenize(extractor(v)), k)
                }
            }
        }
    }

    override fun search(indexName: String, query: String): List<V> {
        val indexPair = fullTextIndexes[indexName] ?: throw IllegalArgumentException("Full-text index not found: $indexName")
        val ftIndex = indexPair.second
        val tokens = com.axor.search.Tokenizer.tokenize(query).toList()
        return ftIndex.search(tokens).mapNotNull { get(it) }
    }

    /**
     * Compacts the log by rewriting it with only the latest version of each record.
     */
    override fun compact() {
        database.getWriteLock().withLock {
            val currentData = index.allKeys().mapNotNull { key ->
                get(key)?.let { key to it }
            }

            storage.truncate()
            index.clear()
            secondaryIndexes.values.forEach { it.second.clear() }
            fullTextIndexes.values.forEach { it.second.clear() }
            cache.clear()
            
            currentData.forEach { (key, value) ->
                commitInsert(key, value)
                addToIndexes(key, value)
                cache.put(key, value)
            }
        }
    }

    override fun drop() {
        database.getWriteLock().withLock {
            storage.close()
            database.deleteCollection(name)
            index.clear()
            secondaryIndexes.clear()
            fullTextIndexes.clear()
            cache.clear()
        }
    }
}
