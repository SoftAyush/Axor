package com.axor.transaction

import com.axor.AxorCollection

/**
 * Manages staging of changes during a transaction.
 */
class AxorTransactionManager : Transaction {
    private val stagedInserts = mutableMapOf<String, MutableMap<Any, Any>>()
    private val stagedDeletes = mutableMapOf<String, MutableSet<Any>>()
    private var isFinished = false

    fun <K : Any, V : Any> stageInsert(collectionName: String, key: K, value: V) {
        if (isFinished) throw IllegalStateException("Transaction already finished")
        stagedInserts.getOrPut(collectionName) { mutableMapOf() }[key] = value
        stagedDeletes.getOrPut(collectionName) { mutableSetOf() }.remove(key)
    }

    fun <K : Any> stageDelete(collectionName: String, key: K) {
        if (isFinished) throw IllegalStateException("Transaction already finished")
        stagedDeletes.getOrPut(collectionName) { mutableSetOf() }.add(key)
        stagedInserts[collectionName]?.remove(key)
    }

    // These will be called by the Database implementation to apply changes
    fun getStagedInserts(name: String) = stagedInserts[name] ?: emptyMap<Any, Any>()
    fun getStagedInsertsForAll() = stagedInserts
    fun getStagedDeletes(name: String) = stagedDeletes[name] ?: emptySet<Any>()

    private var onCommit: (() -> Unit)? = null
    private var onRollback: (() -> Unit)? = null

    fun setCallbacks(onCommit: () -> Unit, onRollback: () -> Unit) {
        this.onCommit = onCommit
        this.onRollback = onRollback
    }

    override fun commit() {
        if (isFinished) return
        isFinished = true
        onCommit?.invoke()
    }

    override fun rollback() {
        if (isFinished) return
        isFinished = true
        onRollback?.invoke()
        stagedInserts.clear()
        stagedDeletes.clear()
    }
}
