package com.axor.storage

import com.axor.io.FileHandle

import com.axor.util.Crc32

/**
 * Interface for storing and retrieving raw records from a log.
 */
interface StorageEngine {
    /**
     * Appends a record to the log.
     * @return The position where the record was written.
     */
    fun append(key: ByteArray, value: ByteArray): Long

    /**
     * Clears all data from the storage.
     */
    fun truncate()

    /**
     * Reads a record at a given position.
     */
    fun readRecord(position: Long): Pair<ByteArray, ByteArray>

    /**
     * Reads the lengths of key and value at a position.
     * @return Pair of (keySize, valueSize)
     */
    fun readRecordInfo(position: Long): Pair<Int, Int>

    /**
     * Reads only the key at a given position.
     */
    fun readKey(position: Long, keySize: Int): ByteArray

    fun size(): Long
    fun close()
}

/**
 * An append-only log storage engine.
 * Record Format: [KeyLength: Int] [ValueLength: Int] [Key] [Value] [CRC32: Int]
 */
class LogStorageEngine(private val fileHandle: FileHandle) : StorageEngine {

    override fun append(key: ByteArray, value: ByteArray): Long {
        val keySize = key.size
        val valueSize = value.size
        
        // Header(8) + Key + Value + CRC(4)
        val dataSize = 8 + keySize + valueSize
        val buffer = ByteArray(dataSize + 4)
        
        // Key length
        buffer[0] = (keySize shr 24).toByte()
        buffer[1] = (keySize shr 16).toByte()
        buffer[2] = (keySize shr 8).toByte()
        buffer[3] = keySize.toByte()
        
        // Value length
        buffer[4] = (valueSize shr 24).toByte()
        buffer[5] = (valueSize shr 16).toByte()
        buffer[6] = (valueSize shr 8).toByte()
        buffer[7] = valueSize.toByte()
        
        key.copyInto(buffer, 8)
        value.copyInto(buffer, 8 + keySize)
        
        // Calculate CRC on header + key + value
        val crc = Crc32.calculate(buffer, 0, dataSize)
        
        buffer[dataSize] = (crc shr 24).toByte()
        buffer[dataSize + 1] = (crc shr 16).toByte()
        buffer[dataSize + 2] = (crc shr 8).toByte()
        buffer[dataSize + 3] = crc.toByte()
        
        return fileHandle.append(buffer)
    }

    override fun truncate() {
        fileHandle.truncate()
    }

    override fun readRecord(position: Long): Pair<ByteArray, ByteArray> {
        val header = fileHandle.read(position, 8)
        
        val keySize = ((header[0].toInt() and 0xFF) shl 24) or
                      ((header[1].toInt() and 0xFF) shl 16) or
                      ((header[2].toInt() and 0xFF) shl 8) or
                      (header[3].toInt() and 0xFF)
                      
        val valueSize = ((header[4].toInt() and 0xFF) shl 24) or
                        ((header[5].toInt() and 0xFF) shl 16) or
                        ((header[6].toInt() and 0xFF) shl 8) or
                        (header[7].toInt() and 0xFF)
                        
        val recordSize = 8 + keySize + valueSize
        val fullData = fileHandle.read(position, recordSize + 4)
        
        // Verify CRC
        val expectedCrc = ((fullData[recordSize].toInt() and 0xFF) shl 24) or
                          ((fullData[recordSize + 1].toInt() and 0xFF) shl 16) or
                          ((fullData[recordSize + 2].toInt() and 0xFF) shl 8) or
                          (fullData[recordSize + 3].toInt() and 0xFF)
                          
        val actualCrc = Crc32.calculate(fullData, 0, recordSize)
        if (expectedCrc != actualCrc) {
            throw IllegalStateException("Checksum mismatch at position \$position. Expected \$expectedCrc, got \$actualCrc")
        }
        
        val key = fullData.copyOfRange(8, 8 + keySize)
        val value = fullData.copyOfRange(8 + keySize, recordSize)
        
        return Pair(key, value)
    }

    override fun readRecordInfo(position: Long): Pair<Int, Int> {
        val header = fileHandle.read(position, 8)
        
        val keySize = ((header[0].toInt() and 0xFF) shl 24) or
                      ((header[1].toInt() and 0xFF) shl 16) or
                      ((header[2].toInt() and 0xFF) shl 8) or
                      (header[3].toInt() and 0xFF)
                      
        val valueSize = ((header[4].toInt() and 0xFF) shl 24) or
                        ((header[5].toInt() and 0xFF) shl 16) or
                        ((header[6].toInt() and 0xFF) shl 8) or
                        (header[7].toInt() and 0xFF)
        
        return Pair(keySize, valueSize)
    }

    override fun readKey(position: Long, keySize: Int): ByteArray {
        return fileHandle.read(position + 8, keySize)
    }

    override fun size(): Long = fileHandle.size()

    override fun close() = fileHandle.close()
}
