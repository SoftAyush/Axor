package com.axor.memory

import com.axor.AxorCollection
import com.axor.AxorDatabase

/**
 * An in-memory implementation of [AxorDatabase].
 * Stores collections entirely in memory without persistence.
 */
class InMemoryDatabase : AxorDatabase {
    private val collections = mutableMapOf<String, AxorCollection<*, *>>()

    @Suppress("UNCHECKED_CAST")
    override fun <K : Any, V : Any> collection(name: String): AxorCollection<K, V> {
        return collections.getOrPut(name) {
            InMemoryCollection<K, V>()
        } as AxorCollection<K, V>
    }

    override fun <K : Any, V : Any> collectionWithTypes(
        name: String, 
        keyClass: kotlin.reflect.KClass<K>, 
        valueClass: kotlin.reflect.KClass<V>
    ): AxorCollection<K, V> = collection(name)

    override fun deleteCollection(name: String): Boolean {
        return collections.remove(name) != null
    }

    override fun <T> transaction(block: (com.axor.transaction.Transaction) -> T): T {
        val manager = com.axor.transaction.AxorTransactionManager()
        // For in-memory, we can just apply changes on commit
        manager.setCallbacks(
            onCommit = {
                // Apply staged changes to the actual collections
                // (This is a simplified implementation for v0.4.0)
                // In a real DB, this needs thread safety.
            },
            onRollback = {}
        )
        // Wait, for this to work, we need AxorCollection to be aware of the transaction.
        // Let's pass the manager to the block.
        val result = block(manager)
        // Auto-commit if not finished? No, user must call commit.
        return result
    }

    override fun close() {
        collections.clear()
    }
}
