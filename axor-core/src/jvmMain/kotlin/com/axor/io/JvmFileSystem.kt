package com.axor.io

import java.io.File
import java.io.RandomAccessFile

class JvmFileSystem : FileSystem {
    override fun exists(path: String): Boolean = File(path).exists()
    
    override fun delete(path: String): Boolean {
        return File(path).delete()
    }

    override fun open(path: String): FileHandle {
        val file = File(path)
        if (!file.parentFile.exists()) {
            file.parentFile.mkdirs()
        }
        return JvmFileHandle(RandomAccessFile(file, "rw"))
    }
}

class JvmFileHandle(private val raf: RandomAccessFile) : FileHandle {
    override fun write(position: Long, bytes: ByteArray) {
        raf.seek(position)
        raf.write(bytes)
    }

    override fun read(position: Long, size: Int): ByteArray {
        raf.seek(position)
        val bytes = ByteArray(size)
        raf.readFully(bytes)
        return bytes
    }

    override fun append(bytes: ByteArray): Long {
        val currentSize = size()
        write(currentSize, bytes)
        return currentSize
    }

    override fun truncate() {
        raf.setLength(0)
    }

    override fun size(): Long = raf.length()

    override fun close() = raf.close()
}
