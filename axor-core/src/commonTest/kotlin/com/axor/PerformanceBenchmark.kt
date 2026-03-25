package com.axor

import com.axor.memory.InMemoryDatabase
import com.axor.persistent.AxorPersistentDatabase
import com.axor.io.JvmFileSystem
import kotlinx.serialization.Serializable
import java.io.File
import kotlin.system.measureTimeMillis
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

class PerformanceBenchmark {

    private val testDir = "build/perf-test-db"

    @Serializable
    data class LogEntry(val id: Int, val message: String, val timestamp: Long)

    @BeforeTest
    fun setup() {
        val dir = File(testDir)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        dir.mkdirs()
    }

    @Test
    fun benchmarkStartupAndReads() {
        val fs = JvmFileSystem()
        val count = 10_000
        
        // 1. Write data
        val writeTime = measureTimeMillis {
            val db = AxorPersistentDatabase(testDir, fs)
            val logs = db.collectionWithTypes("logs", Int::class, LogEntry::class)
            for (i in 1..count) {
                logs.insert(i, LogEntry(i, "Message $i", i.toLong()))
            }
            db.close()
        }
        println("Write $count records: $writeTime ms")

        // 2. Benchmark Startup (replay log)
        val startupTime = measureTimeMillis {
            val db = AxorPersistentDatabase(testDir, fs)
            val logs = db.collectionWithTypes("logs", Int::class, LogEntry::class)
            assertEquals(count, logs.size())
            db.close()
        }
        println("Startup (replay log) for $count records: $startupTime ms")

        // 3. Benchmark Read (Cached vs Uncached)
        val db = AxorPersistentDatabase(testDir, fs)
        val logs = db.collectionWithTypes("logs", Int::class, LogEntry::class)
        
        // First read (uncached)
        val uncachedTime = measureTimeMillis {
            for (i in 1..100) {
                logs.get(i)
            }
        }
        println("Read 100 records (uncached): $uncachedTime ms")

        // Second read (cached)
        val cachedTime = measureTimeMillis {
            for (i in 1..100) {
                logs.get(i)
            }
        }
        println("Read 100 records (cached): $cachedTime ms")
        
        assertTrue(cachedTime <= uncachedTime, "Cached reads should be faster or equal to uncached")
        
        db.close()
    }

    private fun assertEquals(expected: Any, actual: Any) {
        if (expected != actual) throw AssertionError("Expected $expected but got $actual")
    }
}
