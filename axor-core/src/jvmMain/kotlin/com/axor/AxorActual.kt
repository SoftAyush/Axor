package com.axor

import com.axor.io.FileSystem
import com.axor.io.JvmFileSystem
import com.axor.persistent.AxorPersistentDatabase

internal actual fun openDatabase(path: String, fileSystem: FileSystem?): AxorDatabase {
    return AxorPersistentDatabase(path, fileSystem ?: JvmFileSystem())
}
