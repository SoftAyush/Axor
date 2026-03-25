package com.axor

import com.axor.io.JvmFileSystem
import com.axor.persistent.AxorPersistentDatabase
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import java.io.File
import kotlin.test.*

class ConcurrencyTest {

    private val testDir = "build/concurrency-test-db"

    @Serializable
    data class Counter(val id: String, val count: Int)

    @BeforeTest
    fun setup() {
        val dir = File(testDir)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        dir.mkdirs()
    }

    @Test
    fun testConcurrentInserts() = runBlocking {
        val fs = JvmFileSystem()
        val db = AxorPersistentDatabase(testDir, fs)
        val coll = db.collectionWithTypes("counters", String::class, Counter::class)

        val jobs = List(100) { i ->
            launch(Dispatchers.Default) {
                coll.insert("key-$i", Counter("key-$i", i))
            }
        }
        jobs.joinAll()

        assertEquals(100, coll.size())
        for (i in 0 until 100) {
            assertNotNull(coll.get("key-$i"))
        }
        db.close()
    }

    @Test
    fun testCleanupAfterDrop() {
        val fs = JvmFileSystem()
        val db = AxorPersistentDatabase(testDir, fs)
        val coll = db.collectionWithTypes("temp_coll", String::class, Counter::class)
        coll.insert("k1", Counter("k1", 1))
        
        val dbFile = File(testDir, "temp_coll.axor")
        assertTrue(dbFile.exists(), "DB file should exist before drop")
        
        coll.drop()
        
        assertFalse(dbFile.exists(), "DB file should be deleted after drop")
        db.close()
    }
}
