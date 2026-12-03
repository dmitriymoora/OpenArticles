package com.example.openarticles.navigation

import androidx.compose.runtime.Composable

internal expect fun browserScreen(): Screen
internal expect fun updateBrowserScreen(screen: Screen, replace: Boolean = false)
internal expect fun browserBack(): Boolean

@Composable
internal expect fun ObserveBrowserNavigation(onScreen: (Screen) -> Unit)
