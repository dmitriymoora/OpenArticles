package com.example.openarticles.storage

import androidx.compose.runtime.Composable
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

internal interface StringStore {
    suspend fun read(key: String): String?
    suspend fun write(key: String, value: String)
}

@Composable
internal expect fun rememberStringStore(): StringStore

internal suspend inline fun <reified T> StringStore.decode(key: String): T? = try {
    read(key)?.let { Json.decodeFromString<T>(it) }
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null // A missing or unreadable local copy is a cache miss.
}

internal suspend inline fun <reified T> StringStore.encode(key: String, value: T) {
    val json = Json.encodeToString(value)
    try {
        write(key, json)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // Storage may be full or disabled. The current session can still use the data.
    }
}
