package com.example.openarticles.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.window

@Composable
internal actual fun rememberStringStore(): StringStore = remember {
    object : StringStore {
        override suspend fun read(key: String): String? = window.localStorage.getItem("open-articles:" + key)
        override suspend fun write(key: String, value: String) {
            window.localStorage.setItem("open-articles:" + key, value)
        }
    }
}
