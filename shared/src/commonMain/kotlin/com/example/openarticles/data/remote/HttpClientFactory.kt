package com.example.openarticles.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

internal expect fun platformHttpEngine(): HttpClientEngineFactory<*>

internal fun createHttpClient(): HttpClient = HttpClient(platformHttpEngine()) {
    expectSuccess = true
    install(HttpTimeout) {
        requestTimeoutMillis = 12_000
    }
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                isLenient = true
                explicitNulls = false
            },
        )
    }
}
