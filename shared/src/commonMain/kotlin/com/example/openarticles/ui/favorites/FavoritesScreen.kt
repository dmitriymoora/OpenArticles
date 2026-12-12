package com.example.openarticles.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.openarticles.domain.Article
import com.example.openarticles.ui.components.ArticleCard
import openarticles.shared.generated.resources.Res
import openarticles.shared.generated.resources.favorites
import openarticles.shared.generated.resources.favorites_empty
import openarticles.shared.generated.resources.export_favorites
import openarticles.shared.generated.resources.export_saved
import openarticles.shared.generated.resources.export_error
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FavoritesScreen(
    articles: List<Article>,
    onArticleClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            text = stringResource(Res.string.favorites),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(16.dp),
        )
        val exporter = exportFavorites
        if (exporter != null && articles.isNotEmpty()) {
            val scope = rememberCoroutineScope()
            var exporting by remember { mutableStateOf(false) }
            var savedPath by remember { mutableStateOf<String?>(null) }
            var failed by remember { mutableStateOf(false) }
            Button(
                enabled = !exporting,
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = {
                    exporting = true
                    savedPath = null
                    failed = false
                    scope.launch {
                        try {
                            savedPath = exporter(Json.encodeToString(articles))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            failed = true
                        } finally {
                            exporting = false
                        }
                    }
                },
            ) { Text(stringResource(Res.string.export_favorites)) }
            savedPath?.let { Text(stringResource(Res.string.export_saved, it), Modifier.padding(16.dp)) }
            if (failed) Text(stringResource(Res.string.export_error), Modifier.padding(16.dp))
        }
        if (articles.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.favorites_empty))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 340.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(articles, key = { it.id }) { article ->
                    ArticleCard(article, onArticleClick)
                }
            }
        }
    }
}
