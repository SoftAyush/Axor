package com.axor.query

/**
 * A fluent query builder for Axor collections.
 */
class AxorQuery<K : Any, V : Any>(
    private val execute: (AxorQuery<K, V>) -> List<V>
) {
    internal var filter: ((V) -> Boolean)? = null
    internal var limit: Int? = null
    internal var offset: Int? = null
    internal var sortComparator: Comparator<V>? = null
    
    internal var indexName: String? = null
    internal var indexValue: Any? = null

    /**
     * Filters records based on a predicate.
     */
    fun where(predicate: (V) -> Boolean): AxorQuery<K, V> {
        this.filter = predicate
        return this
    }

    /**
     * Optimizes search by using a secondary index.
     * @param name The name of the index to use.
     * @param value The value to look for.
     */
    fun whereIndex(name: String, value: Any): AxorQuery<K, V> {
        this.indexName = name
        this.indexValue = value
        return this
    }

    /**
     * Limits the number of results.
     */
    fun limit(count: Int): AxorQuery<K, V> {
        this.limit = count
        return this
    }

    /**
     * Skips the first [count] results.
     */
    fun offset(count: Int): AxorQuery<K, V> {
        this.offset = count
        return this
    }

    /**
     * Sorts the results using a [Comparator].
     */
    fun sortBy(comparator: Comparator<V>): AxorQuery<K, V> {
        this.sortComparator = comparator
        return this
    }

    /**
     * Executes the query and returns the results.
     */
    fun execute(): List<V> = execute(this)
}
