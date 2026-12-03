package com.example.openarticles.data

import com.example.openarticles.domain.Article
import com.example.openarticles.domain.ArticlePage
import com.example.openarticles.domain.ArticleRepository
import com.example.openarticles.storage.StringStore
import com.example.openarticles.storage.decode
import com.example.openarticles.storage.encode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

internal const val FAVORITES_KEY = "favorites"

internal class CachedArticleRepository(
    private val source: ArticleRepository,
    private val store: StringStore,
) : ArticleRepository by source {
    override suspend fun getArticlesPage(query: String, skip: Int): ArticlePage =
        withContext(Dispatchers.Default) {
            val cacheKey = if (query.isBlank()) "catalog" else "search"
            val normalizedQuery = query.trim()
            try {
                val page = source.getArticlesPage(query, skip)
                if (skip == 0) store.encode(cacheKey, CachedPage(normalizedQuery, page))
                page
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val cache = store.decode<CachedPage>(cacheKey)
                if (skip != 0 || cache?.query != normalizedQuery) throw e
                cache.page.copy(fromCache = true)
            }
        }

    override suspend fun getArticle(id: String): Article? = withContext(Dispatchers.Default) {
        try {
            source.getArticle(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            localArticle(id) ?: throw e
        }
    }

    override suspend fun getRelated(article: Article): List<Article> =
        try {
            source.getRelated(article)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

    private fun localArticle(id: String): Article? =
        store.decode<List<Article>>(FAVORITES_KEY)?.firstOrNull { it.id == id }
            ?: store.decode<CachedPage>("catalog")?.page?.articles?.firstOrNull { it.id == id }
            ?: store.decode<CachedPage>("search")?.page?.articles?.firstOrNull { it.id == id }

    @Serializable
    private data class CachedPage(val query: String, val page: ArticlePage)
}
