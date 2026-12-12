package com.example.openarticles.ui.favorites

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

internal actual val exportFavorites: (suspend (String) -> String?)? = { json ->
    val dialog = FileDialog(null as Frame?, "", FileDialog.SAVE)
    val destination = try {
        dialog.file = "open-articles-favorites.json"
        dialog.isVisible = true
        dialog.file?.let { Path.of(dialog.directory, it) }
    } finally {
        dialog.dispose()
    }
    destination?.let { saveFavoritesFile(it, json) }
}

internal suspend fun saveFavoritesFile(destination: Path, json: String): String = withContext(Dispatchers.IO) {
    val path = destination.toAbsolutePath()
    val temp = Files.createTempFile(path.parent, ".open-articles-", ".tmp")
    try {
        Files.writeString(temp, json)
        try {
            Files.move(temp, path, ATOMIC_MOVE, REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temp, path, REPLACE_EXISTING)
        }
        path.toString()
    } finally {
        Files.deleteIfExists(temp)
    }
}
