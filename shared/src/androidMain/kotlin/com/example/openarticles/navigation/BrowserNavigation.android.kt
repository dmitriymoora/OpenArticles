package com.example.openarticles.navigation

import androidx.compose.runtime.Composable

internal actual fun browserScreen(): Screen = Screen.ArticleList
internal actual fun updateBrowserScreen(screen: Screen, replace: Boolean) = Unit
internal actual fun browserBack(): Boolean = false

@Composable
internal actual fun ObserveBrowserNavigation(onScreen: (Screen) -> Unit) = Unit
