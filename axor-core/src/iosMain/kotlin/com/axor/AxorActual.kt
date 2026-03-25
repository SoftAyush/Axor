package com.axor

internal actual fun openDatabase(path: String): AxorDatabase {
    throw UnsupportedOperationException("iOS persistent storage not fully implemented yet in v0.5.0 foundation")
}
