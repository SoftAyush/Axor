# Axor 🛡️
**The Elegant, Local-First Embedded Database for Kotlin Multiplatform.**

Axor is a high-performance, schema-less embedded database engine designed specifically for **Android**, **iOS**, and **Desktop** (JVM). It combines the simplicity of a key-value store with the power of advanced indexing and full-text search.

[![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)](https://github.com/axor-db/axor)
[![Platform](https://img.shields.io/badge/platform-Android%20%7C%20iOS%20%7C%20Desktop-green.svg)](https://kotlinlang.org/docs/multiplatform.html)

---

## ✨ Features

- 📂 **Log-Structured Persistence**: Append-only storage with automatic compaction.
- 🚀 **Lightning Fast**: In-memory indexing and LRU caching for sub-millisecond reads.
- 🔍 **Advanced Indexing**: Support for secondary, composite, and full-text search indexes.
- 🛡️ **Atomic Transactions**: Single-writer ACID compliance with commit/rollback support.
- 🔐 **Data Integrity**: CRC32 checksum validation for every record.
- 📱 **True KMP**: Shared logic across Mobile and Desktop platforms.

---

## 🚀 Quick Start

### 1. Initialize the Database

```kotlin
val fs = JvmFileSystem() // or AndroidFileSystem()
val db = Axor.open("path/to/my_db", fs)
```

### 2. Define your Data
Axor works with any `@Serializable` Kotlin class.

```kotlin
@Serializable
data class User(val id: String, val name: String, val email: String)
```

### 3. Basic CRUD

```kotlin
val users = db.collectionWithTypes("users", String::class, User::class)

// Create
users.insert("u1", User("u1", "Alice", "alice@axor.io"))

// Read
val alice = users.get("u1")

// Update
users.update("u1", User("u1", "Alice Wonderland", "alice@axor.io"))

// Delete
users.delete("u1")
```

---

## 🔍 Searching & Indexing

### Secondary Indexes
Speed up lookups by non-primary fields.

```kotlin
users.createIndex("by_email") { it.email }

// Instant lookup
val user = users.find("by_email", "alice@axor.io").firstOrNull()
```

### Full-Text Search
Easily find records matching keywords.

```kotlin
users.createFullTextSearchIndex("name_search") { it.name }

// Powerful keyword search
val results = users.search("name_search", "Alice")
```

---

## 🛡️ Transactions

Ensure data consistency across multiple operations.

```kotlin
db.transaction { tx ->
    users.insert("u2", User("u2", "Bob", "bob@axor.io"))
    // tx.rollback() // If something goes wrong
}
```

---

## 🛠️ Advanced Operations

### Compaction
Keep your database slim by removing old versions of records.

```kotlin
users.compact()
```

### Cleanup
Properly close or delete a collection.

```kotlin
users.drop() // Deletes the physical file
db.close()
```

---

## 🏗️ Architecture

Axor uses an append-only log format `[Header][Key][Value][CRC]`. This ensures high write throughput and crash resilience. All indexes are maintained in memory and rebuilt during startup by replaying the log, ensuring that your queries are always O(1) or O(log N).

## 🤝 License
Axor is released under the MIT License.
