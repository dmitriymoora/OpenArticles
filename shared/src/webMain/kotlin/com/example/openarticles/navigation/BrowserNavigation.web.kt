package com.example.openarticles.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.browser.window
import org.w3c.dom.events.Event

internal actual fun browserScreen(): Screen {
    val hash = window.location.hash
    val article = hash.removePrefix("#/article/")
    val journal = hash.removePrefix("#/journal/")
    return when {
        hash == "#/favorites" -> Screen.Favorites
        article != hash && article.matches(Regex("[a-zA-Z0-9-]+")) -> Screen.ArticleDetail(article)
        journal != hash && journal.matches(Regex("[a-zA-Z0-9-]+")) -> Screen.JournalDetail(journal)
        else -> Screen.ArticleList
    }
}

internal actual fun updateBrowserScreen(screen: Screen, replace: Boolean) {
    val hash = when (screen) {
        Screen.ArticleList -> "#/"
        Screen.Favorites -> "#/favorites"
        is Screen.ArticleDetail -> "#/article/${screen.id}"
        is Screen.JournalDetail -> "#/journal/${screen.issn}"
    }
    if (window.location.hash == hash) return
    if (replace) window.history.replaceState(null, "", hash)
    else window.history.pushState(null, "", hash)
}

internal actual fun browserBack(): Boolean {
    window.history.back()
    return true
}

@Composable
internal actual fun ObserveBrowserNavigation(onScreen: (Screen) -> Unit) {
    val callback = rememberUpdatedState(onScreen)
    DisposableEffect(Unit) {
        val listener: (Event) -> Unit = { callback.value(browserScreen()) }
        window.addEventListener("popstate", listener)
        onDispose { window.removeEventListener("popstate", listener) }
    }
}
