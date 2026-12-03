package com.example.openarticles.storage

import androidx.compose.runtime.Composable
import kotlinx.serialization.json.Json

internal interface StringStore {
    fun read(key: String): String?
    fun write(key: String, value: String)
}

@Composable
internal expect fun rememberStringStore(): StringStore

internal inline fun <reified T> StringStore.decode(key: String): T? =
    runCatching { read(key)?.let { Json.decodeFromString<T>(it) } }.getOrNull()

internal inline fun <reified T> StringStore.encode(key: String, value: T) {
    runCatching { write(key, Json.encodeToString(value)) }
}
