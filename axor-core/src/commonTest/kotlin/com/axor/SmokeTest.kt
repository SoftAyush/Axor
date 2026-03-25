package com.axor

import com.axor.io.JvmFileSystem
import com.axor.persistent.AxorPersistentDatabase
import kotlinx.serialization.Serializable
import java.io.File
import kotlin.test.*

class SmokeTest {

    private val testDir = "build/smoke-test-db"

    @Serializable
    data class Book(val id: Int, val title: String, val author: String, val price: Double)

    @BeforeTest
    fun setup() {
        val dir = File(testDir)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        dir.mkdirs()
    }

    @Test
    fun testEndToEndV1() {
        // 1. Initial Setup & CRUD
        val db = Axor.open(testDir)
        val books = db.collectionWithTypes("books", Int::class, Book::class)
        
        books.insert(1, Book(1, "Kotlin in Action", "Dmitry Jemerov", 45.0))
        books.insert(2, Book(2, "Atomic Kotlin", "Svetlana Isakova", 50.0))
        books.insert(3, Book(3, "Multiplatform Dev", "John Doe", 35.0))
        
        assertEquals(3, books.size())
        assertEquals("Kotlin in Action", books.get(1)?.title)

        // 2. Secondary Index
        books.createIndex("by_author") { b: Book -> b.author }
        val atomicBooks = books.find("by_author", "Svetlana Isakova")
        assertEquals(1, atomicBooks.size)
        assertEquals("Atomic Kotlin", atomicBooks.first().title)

        // 3. Full-Text Search
        books.createFullTextSearchIndex("search_index") { b: Book -> b.title + " " + b.author }
        val actionResults = books.search("search_index", "Action")
        assertEquals(1, actionResults.size)
        assertEquals("Kotlin in Action", actionResults.first().title)

        // 4. Transactions
        db.transaction { tx ->
            books.insert(4, Book(4, "New Secret", "Secret Author", 99.0))
            books.update(1, Book(1, "Kotlin in Action 2nd Ed", "Dmitry Jemerov", 55.0))
        }
        assertEquals("Kotlin in Action 2nd Ed", books.get(1)?.title)
        assertEquals(4, books.size())

        // 5. Compaction
        books.compact()
        assertEquals(4, books.size())

        // 6. Persistence & Reload
        db.close()
        
        val db2 = Axor.open(testDir)
        val books2 = db2.collectionWithTypes("books", Int::class, Book::class)
        assertEquals(4, books2.size())
        assertEquals("Kotlin in Action 2nd Ed", books2.get(1)?.title)
        
        // 7. Resource Cleanup
        books2.drop()
        assertNull(books2.get(1))
        db2.close()
    }
}
