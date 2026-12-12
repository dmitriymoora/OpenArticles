package com.example.openarticles.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

@Composable
internal actual fun rememberStringStore(): StringStore = remember {
    val preferences = NSUserDefaults.standardUserDefaults
    object : StringStore {
        override suspend fun read(key: String): String? = preferences.stringForKey(key)
        override suspend fun write(key: String, value: String) {
            preferences.setObject(value, forKey = key)
        }
    }
}
