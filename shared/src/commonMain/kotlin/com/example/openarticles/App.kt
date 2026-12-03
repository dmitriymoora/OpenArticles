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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import org.jetbrains.compose.resources.stringResource

@Composable
fun App() {
    val store = rememberStringStore()
    val repository: ArticleRepository = remember(store) { CachedArticleRepository(DoajArticleRepository(), store) }
    var isDark by remember(store) { mutableStateOf(store.decode<Boolean>("dark-theme") ?: false) }
    var language by remember(store) { mutableStateOf(store.decode<String>("language") ?: "ru") }
    var favorites by remember(store) { mutableStateOf(store.decode<List<Article>>(FAVORITES_KEY).orEmpty()) }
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
                            store.encode("dark-theme", isDark)
                        },
                        onToggleLanguage = {
                            language = if (language == "ru") "en" else "ru"
                            store.encode("language", language)
                        },
                        onFavorites = if (Screen.Favorites in backStack) null else {
                            { open(Screen.Favorites) }
                        },
                        onBack = if (backStack.size > 1) goBack else null,
                    )
                },
            ) { padding ->
                // Padding на экранах, не на NavDisplay — иначе slide обрезается наполовину
                NavDisplay(
                    backStack = backStack,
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
                        when (screen) {
                            Screen.ArticleList -> NavEntry(screen) {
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

                            Screen.Favorites -> NavEntry(screen) {
                                FavoritesScreen(
                                    articles = favorites,
                                    onArticleClick = { open(Screen.ArticleDetail(it)) },
                                    modifier = Modifier.fillMaxSize().padding(padding),
                                )
                            }

                            is Screen.ArticleDetail -> NavEntry(screen) {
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
                                            store.encode(FAVORITES_KEY, favorites)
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

                            is Screen.JournalDetail -> NavEntry(screen) {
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
