package com.axor.transaction

/**
 * Interface for a database transaction.
 */
interface Transaction {
    /**
     * Commits all changes made in this transaction.
     */
    fun commit()

    /**
     * Reverts all changes made in this transaction.
     */
    fun rollback()
}
