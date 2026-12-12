package com.example.openarticles.data.remote

import com.example.openarticles.domain.Article
import com.example.openarticles.domain.ArticlePage
import com.example.openarticles.domain.ArticleRepository
import com.example.openarticles.domain.ArticleSourceUnavailableException
import com.example.openarticles.domain.Journal
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import io.ktor.http.takeFrom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.IOException

// Репозиторий для получения научных статей и журналов из API DOAJ
class DoajArticleRepository(
    private val client: HttpClient = createHttpClient(),
) : ArticleRepository {

    // Страница поиска: skip — сколько уже загружено; DOAJ принимает page/pageSize и отдаёт total
    override suspend fun getArticlesPage(query: String, skip: Int): ArticlePage {
        val q = query.trim().ifEmpty { DoajConfig.DEFAULT_QUERY }
        val page = (skip / DoajConfig.PAGE_SIZE) + 1
        return searchArticlesPage(q, page = page, pageSize = DoajConfig.PAGE_SIZE)
    }

    // Возвращает одну конкретную статью по её уникальному идентификатору (ID)
    override suspend fun getArticle(id: String): Article? =
        searchArticlesPage("id:$id", page = 1, pageSize = 1).articles.firstOrNull()

    // Находит похожие статьи из того же журнала (по коду ISSN), исключая текущую статью
    override suspend fun getRelated(article: Article): List<Article> {
        val issn = article.issn?.takeIf { it.isNotBlank() } ?: return emptyList()
        return searchArticlesPage("issn:$issn", page = 1, pageSize = DoajConfig.RELATED_LIMIT + 1)
            .articles
            .filter { it.id != article.id }
            .take(DoajConfig.RELATED_LIMIT)
    }

    // Ищет и возвращает информацию о самом журнале по его коду ISSN
    override suspend fun getJournal(issn: String): Journal? {
        val clean = issn.trim()
        if (clean.isEmpty()) return null
        val response = request(searchUrl("journals", "issn:$clean", page = 1, pageSize = 1))
        return withContext(Dispatchers.Default) {
            response.body<DoajJournalSearchResponse>().results.firstOrNull()?.toJournal()
        }
    }

    private suspend fun searchArticlesPage(query: String, page: Int, pageSize: Int): ArticlePage {
        val response = request(searchUrl("articles", query, page = page, pageSize = pageSize))
        return withContext(Dispatchers.Default) {
            val result = response.body<DoajSearchResponse>()
            ArticlePage(articles = result.results.map { it.toArticle() }, total = result.total)
        }
    }

    private suspend fun request(url: String): HttpResponse = try {
        client.get(url)
    } catch (e: ResponseException) {
        val status = e.response.status.value
        if (status !in 500..599 && status != 408 && status != 429) throw e
        throw ArticleSourceUnavailableException(e)
    } catch (e: IOException) {
        throw ArticleSourceUnavailableException(e)
    } catch (e: Error) {
        // Ktor 3.2 wraps a rejected browser Fetch promise in this Error on JS and Wasm.
        if (e.message != "Fail to fetch" || e.cause == null) throw e
        throw ArticleSourceUnavailableException(e)
    }

    private fun searchUrl(collection: String, query: String, page: Int, pageSize: Int): String =
        URLBuilder().takeFrom(DoajConfig.BASE_URL).apply {
            appendPathSegments("search", collection, query)
            parameters.append("pageSize", pageSize.toString())
            parameters.append("page", page.toString())
        }.buildString()
}
