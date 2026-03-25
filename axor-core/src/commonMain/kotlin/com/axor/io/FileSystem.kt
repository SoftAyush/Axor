package com.axor.io

/**
 * Platform-agnostic file system abstraction.
 */
interface FileSystem {
    fun exists(path: String): Boolean
    fun delete(path: String): Boolean
    fun open(path: String): FileHandle
}

/**
 * Interface for platform-specific file handling.
 */
interface FileHandle {
    fun close()
    fun write(position: Long, bytes: ByteArray)
    fun read(position: Long, size: Int): ByteArray
    fun size(): Long
    fun truncate()
    fun append(bytes: ByteArray): Long {
        val currentSize = size()
        write(currentSize, bytes)
        return currentSize
    }
}
