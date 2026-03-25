package com.axor.persistent

import com.axor.AxorCollection
import com.axor.AxorDatabase
import com.axor.index.InMemoryIndex
import com.axor.io.FileSystem
import com.axor.serialization.AxorSerializer
import com.axor.serialization.JsonSerializer
import com.axor.storage.LogStorageEngine
import com.axor.storage.StorageEngine
import com.axor.util.Lock
import com.axor.util.withLock

import kotlin.reflect.KClass

/**
 * A persistent implementation of [AxorDatabase].
 * Manages collections as separate files in a directory.
 */
class AxorPersistentDatabase(
    private val path: String,
    private val fileSystem: FileSystem,
    private val serializer: AxorSerializer = JsonSerializer()
) : AxorDatabase {
    
    private val openStorageEngines = mutableMapOf<String, StorageEngine>()
    private val openCollections = mutableMapOf<String, AxorPersistentCollection<*, *>>()
    private val writeLock = Lock()
    private var currentTransaction: com.axor.transaction.AxorTransactionManager? = null

    @Suppress("UNCHECKED_CAST")
    override fun <K : Any, V : Any> collection(name: String): AxorCollection<K, V> {
        throw UnsupportedOperationException("Use collectionWithTypes instead for persistent collections")
    }

    override fun deleteCollection(name: String): Boolean {
        return writeLock.withLock {
            openCollections.remove(name)
            openStorageEngines.remove(name)?.close()
            
            val fileName = "$path/$name.axor"
            fileSystem.delete(fileName)
        }
    }

    /**
     * Typed collection accessor for persistent storage.
     */
    override fun <K : Any, V : Any> collectionWithTypes(
        name: String, 
        keyClass: KClass<K>, 
        valueClass: KClass<V>
    ): AxorCollection<K, V> {
        return writeLock.withLock {
            val storage = openStorageEngines.getOrPut(name) {
                val fileName = "$path/$name.axor"
                LogStorageEngine(fileSystem.open(fileName))
            }
            
            (openCollections.getOrPut(name) {
                AxorPersistentCollection(name, this, keyClass, valueClass, storage, serializer, InMemoryIndex())
            } as AxorPersistentCollection<K, V>)
        }
    }

    override fun <T> transaction(block: (com.axor.transaction.Transaction) -> T): T {
        return writeLock.withLock {
            if (currentTransaction != null) throw IllegalStateException("Nested transactions not supported")
            val manager = com.axor.transaction.AxorTransactionManager()
            currentTransaction = manager
            
            try {
                manager.setCallbacks(
                    onCommit = {
                        // Apply staged changes to storage and indexes
                        manager.getStagedInsertsForAll().forEach { (collName, stagedInserts) ->
                            val collection = openCollections[collName] as? AxorPersistentCollection<Any, Any>
                            if (collection != null) {
                                stagedInserts.forEach { (k, v) ->
                                    // Invalidate old entry if it exists
                                    collection.get(k)?.let { oldValue ->
                                        collection.removeFromIndexes(k, oldValue)
                                    }
                                    
                                    // Commit to disk/primary index
                                    collection.commitInsert(k, v)
                                    
                                    // Update secondary indexes and cache
                                    collection.addToIndexes(k, v)
                                    collection.getCache().put(k, v)
                                }
                            }
                        }
                    },
                    onRollback = {}
                )
                val result = block(manager)
                manager.commit()
                result
            } catch (e: Exception) {
                manager.rollback()
                throw e
            } finally {
                currentTransaction = null
            }
        }
    }

    /**
     * Internal accessor for collections to check for active transaction.
     */
    internal fun getCurrentTransaction() = currentTransaction

    /**
     * Internal accessor for the database write lock.
     */
    internal fun getWriteLock() = writeLock

    override fun close() {
        openStorageEngines.values.forEach { it.close() }
        openStorageEngines.clear()
    }
}
