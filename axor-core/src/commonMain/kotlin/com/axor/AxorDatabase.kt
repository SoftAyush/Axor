package com.axor

import kotlin.reflect.KClass

/**
 * Entry point for the Axor database engine.
 * Manages access to typed collections.
 */
interface AxorDatabase {
    /**
     * Gets or creates a collection with the given name.
     * @param name The unique name of the collection.
     * @return The collection instance.
     */
    fun <K : Any, V : Any> collection(name: String): AxorCollection<K, V>

    /**
     * Retrieves or creates a collection with explicit type information.
     * Essential for persistent storage and serialization.
     */
    fun <K : Any, V : Any> collectionWithTypes(
        name: String, 
        keyClass: KClass<K>, 
        valueClass: KClass<V>
    ): AxorCollection<K, V>

    /**
     * Deletes a collection and its associated data.
     */
    fun deleteCollection(name: String): Boolean

    /**
     * Executes a block within a transaction.
     */
    fun <T> transaction(block: (com.axor.transaction.Transaction) -> T): T

    /**
     * Closes the database and releases any resources.
     */
    fun close()
}
