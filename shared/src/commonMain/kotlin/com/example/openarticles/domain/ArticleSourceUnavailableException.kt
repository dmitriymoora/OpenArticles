package com.example.openarticles.domain

internal class ArticleSourceUnavailableException(cause: Throwable) : Exception(cause.message, cause)
