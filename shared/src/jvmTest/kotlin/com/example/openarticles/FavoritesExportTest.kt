package com.example.openarticles

import com.example.openarticles.domain.Article
import com.example.openarticles.ui.favorites.saveFavoritesFile
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class FavoritesExportTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun exportsSelectedFileAndReportsItsFullPath() = runBlocking {
        val file = folder.newFile("избранное.json").toPath()
        val articles = listOf(Article("id", "Текст & science", "", emptyList(), "", "", emptyList()))
        val saved = saveFavoritesFile(file, Json.encodeToString(articles))
        assertEquals(file.toAbsolutePath().toString(), saved)
        assertEquals(articles, Json.decodeFromString<List<Article>>(Files.readString(file)))
    }
}
