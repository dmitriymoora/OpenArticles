package com.example.openarticles

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.example.openarticles.data.CachedArticleRepository
import com.example.openarticles.data.FAVORITES_KEY
import com.example.openarticles.data.remote.DoajArticleRepository
import com.example.openarticles.domain.Article
import com.example.openarticles.domain.ArticleRepository
import com.example.openarticles.locale.AppLocaleProvider
import com.example.openarticles.navigation.ObserveBrowserNavigation
import com.example.openarticles.navigation.Screen
import com.example.openarticles.navigation.browserBack
import com.example.openarticles.navigation.browserScreen
import com.example.openarticles.navigation.updateBrowserScreen
import com.example.openarticles.storage.decode
import com.example.openarticles.storage.encode
import com.example.openarticles.storage.rememberStringStore
import com.example.openarticles.theme.AppTheme
import com.example.openarticles.ui.components.AppTopBar
import com.example.openarticles.ui.detail.ArticleDetailScreen
import com.example.openarticles.ui.detail.ArticleDetailState
import com.example.openarticles.ui.detail.ArticleDetailViewModel
import com.example.openarticles.ui.journal.JournalDetailScreen
import com.example.openarticles.ui.journal.JournalDetailViewModel
import com.example.openarticles.ui.favorites.FavoritesScreen
import com.example.openarticles.ui.list.ArticleListScreen
import com.example.openarticles.ui.list.ArticleListViewModel
import openarticles.shared.generated.resources.Res
import openarticles.shared.generated.resources.favorite_add
import openarticles.shared.generated.resources.favorite_remove
import openarticles.shared.generated.resources.select_article
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun paneMetadata(screen: Screen, backStack: List<Screen>): Map<String, Any> {
    if (screen == Screen.ArticleList || screen == Screen.Favorites) {
        return ListDetailSceneStrategy.listPane(sceneKey = screen.toString()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.select_article))
            }
        }
    }
    val detailIndex = backStack.indexOfLast { it === screen }
    val fromFavorites = backStack.indexOf(Screen.Favorites) in 0 until detailIndex
    val list = if (fromFavorites) Screen.Favorites else Screen.ArticleList
    return ListDetailSceneStrategy.detailPane(sceneKey = list.toString())
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun App() {
    val store = rememberStringStore()
    val repository: ArticleRepository = remember(store) { CachedArticleRepository(DoajArticleRepository(), store) }
    val scope = rememberCoroutineScope()
    var isDark by remember(store) { mutableStateOf(false) }
    var language by remember(store) { mutableStateOf("ru") }
    var favorites by remember(store) { mutableStateOf(emptyList<Article>()) }
    var preferencesLoaded by remember(store) { mutableStateOf(false) }
    LaunchedEffect(store) {
        isDark = store.decode<Boolean>("dark-theme") ?: false
        language = store.decode<String>("language") ?: "ru"
        favorites = store.decode<List<Article>>(FAVORITES_KEY).orEmpty()
        preferencesLoaded = true
    }
    if (!preferencesLoaded) return
    val initialScreen = remember { browserScreen() }
    var hasSyntheticRoot by remember { mutableStateOf(initialScreen != Screen.ArticleList) }
    val backStack = remember {
        mutableStateListOf<Screen>(Screen.ArticleList).apply {
            if (initialScreen != Screen.ArticleList) add(initialScreen)
        }
    }
    val listState = rememberLazyGridState()

    fun open(screen: Screen) {
        if (backStack.lastOrNull() == screen) return
        backStack.add(screen)
        updateBrowserScreen(screen)
    }

    ObserveBrowserNavigation { screen ->
        val existing = backStack.lastIndexOf(screen)
        if (existing < 0) {
            backStack.add(screen)
        } else {
            while (backStack.lastIndex > existing) backStack.removeAt(backStack.lastIndex)
        }
        if (screen == Screen.ArticleList) hasSyntheticRoot = false
    }

    val goBack: () -> Unit = {
        if (backStack.size > 1) {
            val syntheticBack = hasSyntheticRoot && backStack.size == 2
            if (syntheticBack || !browserBack()) {
                backStack.removeAt(backStack.lastIndex)
                hasSyntheticRoot = false
                updateBrowserScreen(backStack.last(), replace = true)
            }
        }
    }

    AppLocaleProvider(language) {
        AppTheme(darkTheme = isDark) {
            Scaffold(
                topBar = {
                    AppTopBar(
                        isDark = isDark,
                        onToggleTheme = {
                            isDark = !isDark
                            scope.launch { store.encode("dark-theme", isDark) }
                        },
                        onToggleLanguage = {
                            language = if (language == "ru") "en" else "ru"
                            scope.launch { store.encode("language", language) }
                        },
                        showFavorites = Screen.Favorites !in backStack,
                        onFavorites = { if (Screen.Favorites !in backStack) open(Screen.Favorites) },
                        onBack = if (backStack.size > 1) goBack else null,
                    )
                },
            ) { padding ->
                // Padding на экранах, не на NavDisplay — иначе slide обрезается наполовину
                NavDisplay(
                    backStack = backStack,
                    sceneStrategies = listOf(rememberListDetailSceneStrategy<Screen>()),
                    modifier = Modifier.fillMaxSize(),
                    onBack = goBack,
                    transitionSpec = {
                        (slideInHorizontally { it } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 4 } + fadeOut())
                    },
                    popTransitionSpec = {
                        (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it } + fadeOut())
                    },
                    predictivePopTransitionSpec = {
                        (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it } + fadeOut())
                    },
                    entryProvider = { screen ->
                        val metadata = paneMetadata(screen, backStack)
                        when (screen) {
                            Screen.ArticleList -> NavEntry(screen, metadata = metadata) {
                                val viewModel = viewModel { ArticleListViewModel(repository) }
                                val state by viewModel.state.collectAsState()
                                Box(Modifier.fillMaxSize().padding(padding)) {
                                    ArticleListScreen(
                                        state = state,
                                        listState = listState,
                                        onIntent = viewModel::onIntent,
                                        onArticleClick = { open(Screen.ArticleDetail(it)) },
                                    )
                                }
                            }

                            Screen.Favorites -> NavEntry(screen, metadata = metadata) {
                                FavoritesScreen(
                                    articles = favorites,
                                    onArticleClick = { open(Screen.ArticleDetail(it)) },
                                    modifier = Modifier.fillMaxSize().padding(padding),
                                )
                            }

                            is Screen.ArticleDetail -> NavEntry(screen, metadata = metadata) {
                                val viewModel = viewModel(key = "detail-${screen.id}") {
                                    ArticleDetailViewModel(screen.id, repository)
                                }
                                val state by viewModel.state.collectAsState()
                                val uriHandler = LocalUriHandler.current
                                Column(Modifier.fillMaxSize().padding(padding)) {
                                    val article = (state as? ArticleDetailState.Loaded)?.article
                                    if (article != null) {
                                        val saved = favorites.any { it.id == article.id }
                                        TextButton(onClick = {
                                            favorites = if (saved) {
                                                favorites.filterNot { it.id == article.id }
                                            } else {
                                                favorites + article
                                            }
                                            scope.launch { store.encode(FAVORITES_KEY, favorites) }
                                        }) {
                                            Text(stringResource(if (saved) Res.string.favorite_remove else Res.string.favorite_add))
                                        }
                                    }
                                    ArticleDetailScreen(
                                        state = state,
                                        onRelatedClick = { open(Screen.ArticleDetail(it)) },
                                        onOpenUrl = { uriHandler.openUri(it) },
                                        onJournalClick = { open(Screen.JournalDetail(it)) },
                                        onRetry = viewModel::load,
                                    )
                                }
                            }

                            is Screen.JournalDetail -> NavEntry(screen, metadata = metadata) {
                                val viewModel = viewModel(key = "journal-${screen.issn}") {
                                    JournalDetailViewModel(screen.issn, repository)
                                }
                                val state by viewModel.state.collectAsState()
                                Box(Modifier.fillMaxSize().padding(padding)) {
                                    JournalDetailScreen(
                                        state = state,
                                        onArticleClick = { open(Screen.ArticleDetail(it)) },
                                        onRetry = viewModel::retry,
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}
