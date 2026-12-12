package com.example.openarticles.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.openarticles.domain.Article
import com.example.openarticles.ui.components.ArticleCard
import openarticles.shared.generated.resources.Res
import openarticles.shared.generated.resources.action_clear
import openarticles.shared.generated.resources.action_retry
import openarticles.shared.generated.resources.nothing_found
import openarticles.shared.generated.resources.offline_catalog
import openarticles.shared.generated.resources.next_page_error
import openarticles.shared.generated.resources.search_hint
import org.jetbrains.compose.resources.stringResource

@Composable
fun ArticleListScreen(
    state: ArticleListState,
    listState: LazyGridState,
    onIntent: (ArticleListIntent) -> Unit,
    onArticleClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 1160.dp).fillMaxSize()) {
            SearchField(
                query = state.query,
                onQueryChange = { onIntent(ArticleListIntent.QueryChanged(it)) },
                onClear = { onIntent(ArticleListIntent.QueryCleared) },
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
            )
            when (val content = state.content) {
                ArticleListContent.Loading -> CenterBox { CircularProgressIndicator() }
                is ArticleListContent.Loaded -> {
                    if (content.fromCache) {
                        TextButton(
                            onClick = { onIntent(ArticleListIntent.Retry) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Text(stringResource(Res.string.offline_catalog))
                            Text(
                                stringResource(Res.string.action_retry),
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                    if (content.articles.isEmpty()) {
                        CenterBox { Text(stringResource(Res.string.nothing_found)) }
                    } else {
                        ArticleList(
                            articles = content.articles,
                            listState = listState,
                            hasMore = content.hasMore,
                            isLoadingMore = content.isLoadingMore,
                            loadMoreFailed = content.loadMoreFailed,
                            onLoadMore = { onIntent(ArticleListIntent.LoadMore) },
                            onArticleClick = onArticleClick,
                        )
                    }
                }
                is ArticleListContent.Error -> CenterBox {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Text(
                            text = content.message,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Button(onClick = { onIntent(ArticleListIntent.Retry) }) {
                            Text(stringResource(Res.string.action_retry))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(stringResource(Res.string.search_hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(Res.string.action_clear))
                }
            }
        },
    )
}

@Composable
private fun ArticleList(
    articles: List<Article>,
    listState: LazyGridState,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    loadMoreFailed: Boolean,
    onLoadMore: () -> Unit,
    onArticleClick: (String) -> Unit,
) {
    val shouldLoadMore by remember(listState, articles.size, hasMore, isLoadingMore, loadMoreFailed) {
        derivedStateOf {
            if (!hasMore || isLoadingMore || loadMoreFailed || articles.isEmpty()) return@derivedStateOf false
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            lastVisible >= articles.lastIndex - LOAD_MORE_THRESHOLD
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 340.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(articles, key = { it.id }) { article ->
            ArticleCard(article = article, onClick = onArticleClick)
        }
        if (loadMoreFailed) {
            item(key = "retry-more", span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(Res.string.next_page_error))
                    Button(onClick = onLoadMore) {
                        Text(stringResource(Res.string.action_retry))
                    }
                }
            }
        }
        if (isLoadingMore) {
            item(key = "loading-more", span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun CenterBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        content()
    }
}

private const val LOAD_MORE_THRESHOLD = 3
