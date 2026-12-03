package com.example.openarticles.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

@Composable
internal actual fun rememberStringStore(): StringStore = remember {
    val directory = Path.of(System.getProperty("user.home"), ".open-articles")
    object : StringStore {
        override fun read(key: String): String? {
            val file = directory.resolve(key)
            return if (Files.exists(file)) Files.readString(file) else null
        }

        override fun write(key: String, value: String) {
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
