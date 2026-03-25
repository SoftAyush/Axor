package com.axor

import com.axor.query.AxorQuery

/**
 * Represents a typed collection in the Axor database.
 * Supports basic CRUD operations and queries.
 *
 * @param K The type of the primary key.
 * @param V The type of the value (document/record).
 */
interface AxorCollection<K : Any, V : Any> {
    
    /**
     * Inserts a new record into the collection.
     * @param key The primary key.
     * @param value The value to store.
     */
    fun insert(key: K, value: V)

    /**
     * Retrieves a record by its primary key.
     * @param key The primary key.
     * @return The value, or null if not found.
     */
    fun get(key: K): V?

    /**
     * Updates an existing record.
     * @param key The primary key.
     * @param value The new value.
     */
    fun update(key: K, value: V)

    /**
     * Deletes a record by its primary key.
     * @param key The primary key.
     * @return True if the record was deleted, false if it was not found.
     */
    fun delete(key: K): Boolean

    /**
     * Retrieves all records in the collection.
     * @return A list of all values.
     */
    fun getAll(): List<V>

    /**
     * Returns the number of records in the collection.
     */
    fun size(): Int

    /**
     * Returns true if the collection is empty.
     */
    fun isEmpty(): Boolean = size() == 0

    /**
     * Starts a new query on this collection.
     */
    fun query(): AxorQuery<K, V>

    /**
     * Creates a secondary index on a field extracted from the value.
     * @param name The name of the index.
     * @param extractor A function that extracts the indexable value from the record.
     */
    fun <S : Any> createIndex(name: String, extractor: (V) -> S)

    /**
     * Finds records using a secondary index.
     * @param indexName The name of the index to use.
     * @param value The secondary key value to look for.
     * @return A list of records that match the value.
     */
    fun <S : Any> find(indexName: String, value: S): List<V>

    /**
     * Creates a full-text search index on a field extracted from the value.
     * @param name The name of the index.
     * @param extractor A function that extracts the text to index from the record.
     */
    fun createFullTextSearchIndex(name: String, extractor: (V) -> String)

    /**
     * Performs a full-text search across records.
     * @param indexName The name of the full-text index to use.
     * @param query The search query (will be tokenized).
     * @return A list of records that match the search criteria.
     */
    fun search(indexName: String, query: String): List<V>

    /**
     * Compacts the collection's storage to reclaim space.
     * Implementation varies by storage engine.
     */
    fun compact()

    /**
     * Drops the collection and deletes all associated data.
     */
    fun drop()
}
