package com.axor

import com.axor.io.FileSystem

/**
 * The main entry point for the Axor database engine.
 */
object Axor {
    /**
     * Opens a persistent database at the specified path.
     */
    fun open(path: String, fileSystem: FileSystem? = null): AxorDatabase = openDatabase(path, fileSystem)

    /**
     * Creates a new in-memory database.
     */
    fun inMemory(): AxorDatabase = com.axor.memory.InMemoryDatabase()
}

internal expect fun openDatabase(path: String, fileSystem: FileSystem?): AxorDatabase
