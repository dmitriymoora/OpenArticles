package com.example.openarticles.navigation

import androidx.compose.runtime.Composable

internal expect fun browserScreen(): Screen
internal expect fun updateBrowserScreen(screen: Screen, replace: Boolean = false)
internal expect fun browserBack(): Boolean

/** При переходе назад или вперёд в браузере передаёт экран из URL в стек Navigation 3. */
@Composable
internal expect fun ObserveBrowserNavigation(onScreen: (Screen) -> Unit)
