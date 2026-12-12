package com.example.openarticles.ui.favorites

import io.ktor.http.encodeURLParameter
import kotlinx.browser.document
import org.w3c.dom.HTMLAnchorElement

internal actual val exportFavorites: (suspend (String) -> String?)? = { json ->
    val link = document.createElement("a") as HTMLAnchorElement
    link.href = "data:application/json;charset=utf-8," + json.encodeURLParameter()
    link.download = "open-articles-favorites.json"
    document.body?.appendChild(link)
    try {
        link.click()
    } finally {
        link.remove()
    }
    null
}
