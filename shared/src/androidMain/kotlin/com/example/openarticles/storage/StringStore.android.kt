package com.example.openarticles.storage

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberStringStore(): StringStore {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        val preferences = context.getSharedPreferences("open-articles", Context.MODE_PRIVATE)
        object : StringStore {
            override suspend fun read(key: String): String? = preferences.getString(key, null)
            override suspend fun write(key: String, value: String) {
                preferences.edit().putString(key, value).apply()
            }
        }
    }
}
