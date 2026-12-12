package com.example.openarticles

import com.example.openarticles.data.MockArticleRepository
import com.example.openarticles.domain.Article
import com.example.openarticles.domain.ArticlePage
import com.example.openarticles.domain.ArticleRepository
import com.example.openarticles.domain.ArticleSourceUnavailableException
import com.example.openarticles.ui.list.ArticleListContent
import com.example.openarticles.ui.list.ArticleListIntent
import com.example.openarticles.ui.list.ArticleListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ArticleListPaginationTest {
    private val dispatcher = StandardTestDispatcher()
    private val article = Article("first", "First", "", emptyList(), "", "", emptyList())
    private var failure: Exception? = ArticleSourceUnavailableException(IOException("offline"))
    private val attempts = mutableListOf<Pair<Int, Long>>()
    private val repository = object : ArticleRepository by MockArticleRepository() {
        override suspend fun getArticlesPage(query: String, skip: Int): ArticlePage {
            if (skip == 0) return ArticlePage(listOf(article.copy(title = query)), total = 2)
            attempts += skip to dispatcher.scheduler.currentTime
            failure?.let { throw it }
            return ArticlePage(listOf(article.copy(id = "next")), total = 2)
        }
    }

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun retriesSamePageThreeTimesThenAllowsManualRetry() = runTest(dispatcher) {
        val model = ArticleListViewModel(repository)
        runCurrent()
        model.onIntent(ArticleListIntent.LoadMore)
        advanceUntilIdle()
        assertEquals(listOf(0L, 1000L, 3000L, 7000L).map { 1 to it }, attempts)
        val failed = model.state.value.content as ArticleListContent.Loaded
        assertTrue(failed.loadMoreFailed)
        assertEquals(listOf("first"), failed.articles.map { it.id })

        failure = null
        model.onIntent(ArticleListIntent.LoadMore)
        advanceUntilIdle()
        val loaded = model.state.value.content as ArticleListContent.Loaded
        assertEquals(listOf("first", "next"), loaded.articles.map { it.id })
        assertFalse(loaded.loadMoreFailed)
    }

    @Test
    fun stopsRetryingAsSoonAsRequestSucceeds() = runTest(dispatcher) {
        val model = ArticleListViewModel(repository)
        runCurrent()
        model.onIntent(ArticleListIntent.LoadMore)
        runCurrent()
        failure = null
        advanceUntilIdle()
        assertEquals(listOf(1 to 0L, 1 to 1000L), attempts)
        assertEquals(2, (model.state.value.content as ArticleListContent.Loaded).articles.size)
    }

    @Test
    fun changingQueryCancelsPendingRetry() = runTest(dispatcher) {
        val model = ArticleListViewModel(repository)
        runCurrent()
        model.onIntent(ArticleListIntent.LoadMore)
        runCurrent()
        model.onIntent(ArticleListIntent.QueryChanged("new"))
        advanceUntilIdle()
        assertEquals(listOf(1 to 0L), attempts)
        assertEquals("new", (model.state.value.content as ArticleListContent.Loaded).articles.single().title)
    }

    @Test
    fun permanentFailureDoesNotRetry() = runTest(dispatcher) {
        failure = IllegalArgumentException("Invalid article")
        val model = ArticleListViewModel(repository)
        runCurrent()
        model.onIntent(ArticleListIntent.LoadMore)
        advanceUntilIdle()
        assertEquals(listOf(1 to 0L), attempts)
        assertTrue((model.state.value.content as ArticleListContent.Loaded).loadMoreFailed)
    }
}
