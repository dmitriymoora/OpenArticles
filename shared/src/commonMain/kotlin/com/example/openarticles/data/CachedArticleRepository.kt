package com.example.openarticles.data

import com.example.openarticles.domain.Article
import com.example.openarticles.domain.ArticlePage
import com.example.openarticles.domain.ArticleRepository
import com.example.openarticles.domain.ArticleSourceUnavailableException
import com.example.openarticles.domain.Journal
import com.example.openarticles.storage.StringStore
import com.example.openarticles.storage.decode
import com.example.openarticles.storage.encode
import kotlinx.serialization.Serializable

internal const val FAVORITES_KEY = "favorites"

internal class CachedArticleRepository(
    private val source: ArticleRepository,
    private val store: StringStore,
) : ArticleRepository {
    override suspend fun getArticlesPage(query: String, skip: Int): ArticlePage {
        if (skip != 0) return source.getArticlesPage(query, skip)
        val cacheKey = if (query.isBlank()) "catalog" else "search"
        val normalizedQuery = query.trim()
        val page = try {
            source.getArticlesPage(query, skip)
        } catch (e: ArticleSourceUnavailableException) {
            val cache = store.decode<CachedPage>(cacheKey)
            if (cache?.query != normalizedQuery) throw e
            return cache.page.copy(fromCache = true)
        }
        store.encode(cacheKey, CachedPage(normalizedQuery, page))
        return page
    }

    override suspend fun getArticle(id: String): Article? = try {
        source.getArticle(id)
    } catch (e: ArticleSourceUnavailableException) {
        localArticle(id) ?: throw e
    }

    override suspend fun getRelated(article: Article): List<Article> =
        try {
            source.getRelated(article)
        } catch (_: ArticleSourceUnavailableException) {
            emptyList()
        }

    override suspend fun getJournal(issn: String): Journal? = source.getJournal(issn)

    private suspend fun localArticle(id: String): Article? =
        store.decode<List<Article>>(FAVORITES_KEY)?.firstOrNull { it.id == id }
            ?: store.decode<CachedPage>("catalog")?.page?.articles?.firstOrNull { it.id == id }
            ?: store.decode<CachedPage>("search")?.page?.articles?.firstOrNull { it.id == id }

    @Serializable
    private data class CachedPage(val query: String, val page: ArticlePage)
}
