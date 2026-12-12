package com.example.openarticles.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

@Composable
internal actual fun rememberStringStore(): StringStore = remember {
    val directory = Path.of(System.getProperty("user.home"), ".open-articles")
    object : StringStore {
        private val writes = Mutex()

        override suspend fun read(key: String): String? = withContext(Dispatchers.IO) {
            val file = directory.resolve(key)
            if (Files.exists(file)) Files.readString(file) else null
        }

        override suspend fun write(key: String, value: String) = writes.withLock {
            withContext(Dispatchers.IO) { writeFile(key, value) }
        }

        private fun writeFile(key: String, value: String) {
            Files.createDirectories(directory)
            val temporary = Files.createTempFile(directory, "store-", ".tmp")
            try {
                Files.writeString(temporary, value)
                Files.move(temporary, directory.resolve(key), StandardCopyOption.REPLACE_EXISTING)
            } finally {
                Files.deleteIfExists(temporary)
            }
        }
    }
}
