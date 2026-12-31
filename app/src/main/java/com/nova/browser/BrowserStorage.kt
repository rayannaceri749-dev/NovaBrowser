package com.nova.browser

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class BrowserEntry(
    val title: String,
    val url: String,
    val time: Long = System.currentTimeMillis()
)

internal object BrowserStorage {
    private const val PREFS = "nova_browser_storage"
    private const val HISTORY = "history_v1"
    private const val BOOKMARKS = "bookmarks_v1"

    fun history(context: Context): List<BrowserEntry> = read(context, HISTORY)
    fun bookmarks(context: Context): List<BrowserEntry> = read(context, BOOKMARKS)

    fun addHistory(context: Context, title: String, url: String) {
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("data:")) return
        val entries = history(context).filterNot { it.url == url }.toMutableList()
        entries.add(0, BrowserEntry(title.ifBlank { url }, url))
        write(context, HISTORY, entries.take(200))
    }

    fun addBookmark(context: Context, title: String, url: String) {
        if (url.isBlank()) return
        val entries = bookmarks(context).filterNot { it.url == url }.toMutableList()
        entries.add(0, BrowserEntry(title.ifBlank { url }, url))
        write(context, BOOKMARKS, entries)
    }

    fun removeBookmark(context: Context, url: String) {
        write(context, BOOKMARKS, bookmarks(context).filterNot { it.url == url })
    }

    fun clearHistory(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(HISTORY).apply()
    }

    private fun read(context: Context, key: String): List<BrowserEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        BrowserEntry(
                            title = item.optString("title"),
                            url = item.optString("url"),
                            time = item.optLong("time", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun write(context: Context, key: String, entries: List<BrowserEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("title", entry.title)
                    .put("url", entry.url)
                    .put("time", entry.time)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(key, array.toString()).apply()
    }
}
