package com.axor.query

import com.axor.AxorCollection

/**
 * Handles the execution of queries, optionally using indexes for optimization.
 */
class QueryExecutor<K : Any, V : Any>(
    private val collection: AxorCollection<K, V>
) {
    fun execute(query: AxorQuery<K, V>): List<V> {
        var results = if (query.indexName != null && query.indexValue != null) {
            collection.find(query.indexName!!, query.indexValue!!)
        } else {
            collection.getAll()
        }

        query.filter?.let { results = results.filter(it) }
        query.sortComparator?.let { results = results.sortedWith(it) }
        query.offset?.let { results = results.drop(it) }
        query.limit?.let { results = results.take(it) }

        return results
    }
}
