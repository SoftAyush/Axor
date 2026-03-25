package com.axor

import com.axor.io.JvmFileSystem
import com.axor.persistent.AxorPersistentDatabase
import kotlinx.serialization.Serializable
import java.io.File
import java.io.RandomAccessFile
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RecoveryAndCorruptionTest {

    private val testDir = "build/recovery-test-db"

    @Serializable
    data class Product(val id: String, val price: Double)

    @BeforeTest
    fun setup() {
        val dir = File(testDir)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        dir.mkdirs()
    }

    @Test
    fun testIndexRecovery() {
        val fs = JvmFileSystem()
        
        // Phase 1: Write data
        run {
            val db = AxorPersistentDatabase(testDir, fs)
            val products = db.collectionWithTypes("products", String::class, Product::class)
            products.insert("p1", Product("p1", 10.0))
            products.insert("p2", Product("p2", 20.0))
            db.close()
        }
        
        // Phase 2: Open again and verify O(1) retrieval (via index recovery)
        run {
            val db = AxorPersistentDatabase(testDir, fs)
            val products = db.collectionWithTypes("products", String::class, Product::class)
            
            assertEquals(10.0, products.get("p1")?.price)
            assertEquals(20.0, products.get("p2")?.price)
            
            db.close()
        }
    }

    @Test
    fun testChecksumCorruption() {
        val fs = JvmFileSystem()
        val dbFile = File(testDir, "products.axor")
        
        // Phase 1: Write a valid record
        run {
            val db = AxorPersistentDatabase(testDir, fs)
            val products = db.collectionWithTypes("products", String::class, Product::class)
            products.insert("p1", Product("p1", 10.0))
            db.close()
        }
        
        // Phase 2: Corrupt the file manually
        assertTrue(dbFile.exists(), "DB file should exist")
        assertTrue(dbFile.length() > 10, "DB file should have content")
        run {
            val raf = RandomAccessFile(dbFile, "rw")
            raf.seek(10) // Byte in the data area
            val original = raf.read()
            raf.seek(10)
            raf.write(original xor 0xFF)
            raf.close()
        }
        
        // Phase 3: Attempt to read and expect Checksum failure
        run {
            val db = AxorPersistentDatabase(testDir, fs)
            // Replay happens on init of collection
            val exception = assertFailsWith<IllegalStateException> {
                db.collectionWithTypes("products", String::class, Product::class)
            }
            assertTrue(exception.message!!.contains("Checksum mismatch"), "Should mention checksum mismatch")
            db.close()
        }
    }
}
