package com.example.openarticles

import com.example.openarticles.data.CachedArticleRepository
import com.example.openarticles.data.FAVORITES_KEY
import com.example.openarticles.domain.Article
import com.example.openarticles.domain.ArticlePage
import com.example.openarticles.domain.ArticleRepository
import com.example.openarticles.domain.Journal
import com.example.openarticles.storage.StringStore
import com.example.openarticles.storage.encode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CachedArticleRepositoryTest {
    private val article = Article("id", "Article", "", emptyList(), "Journal", "", emptyList())

    @Test
    fun catalogAndFavoritesAreAvailableAfterRepositoryRestart(): Unit = runBlocking {
        val store = MemoryStore()
        val remote = Source()
        assertFalse(CachedArticleRepository(remote, store).getArticlesPage("").fromCache)
        store.encode(FAVORITES_KEY, listOf(article.copy(id = "favorite")))
        remote.failure = IllegalStateException("offline")

        val restarted = CachedArticleRepository(remote, store)
        val catalog = restarted.getArticlesPage("")
        assertTrue(catalog.fromCache)
        assertEquals(listOf(article), catalog.articles)
        assertEquals(article, restarted.getArticle("id"))
        assertEquals("favorite", restarted.getArticle("favorite")?.id)
        assertFailsWith<IllegalStateException> { restarted.getArticlesPage("other query") }
        assertFailsWith<IllegalStateException> { restarted.getArticlesPage("", skip = 20) }
    }

    @Test
    fun invalidCacheIsIgnoredAndCancellationIsPropagated(): Unit = runBlocking {
        val store = MemoryStore()
        val remote = Source()
        val repository = CachedArticleRepository(remote, store)
        store.write("catalog", "invalid json")
        remote.failure = IllegalStateException("offline")
        assertFailsWith<IllegalStateException> { repository.getArticlesPage("") }
        remote.failure = null
        repository.getArticlesPage("")
        remote.failure = CancellationException("cancelled")
        assertFailsWith<CancellationException> { repository.getArticlesPage("") }
    }

    private inner class Source : ArticleRepository {
        var failure: Exception? = null

        override suspend fun getArticlesPage(query: String, skip: Int): ArticlePage {
            failure?.let { throw it }
            return ArticlePage(listOf(article), total = 25)
        }

        override suspend fun getArticle(id: String): Article? {
            failure?.let { throw it }
            return article.takeIf { it.id == id }
        }

        override suspend fun getRelated(article: Article): List<Article> = emptyList()

        override suspend fun getJournal(issn: String): Journal? = null
    }

    private class MemoryStore : StringStore {
        private val entries = mutableMapOf<String, String>()
        override fun read(key: String): String? = entries[key]
        override fun write(key: String, value: String) {
            entries[key] = value
        }
    }
}
