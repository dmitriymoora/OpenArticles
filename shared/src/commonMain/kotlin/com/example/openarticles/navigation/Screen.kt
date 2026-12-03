package com.example.openarticles.navigation

sealed interface Screen {
    data object ArticleList : Screen
    data object Favorites : Screen

    data class ArticleDetail(val id: String) : Screen

    data class JournalDetail(val issn: String) : Screen
}
