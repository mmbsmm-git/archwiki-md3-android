package dev.yuanbao.archwiki.data

import android.content.Context
import org.json.JSONArray

/** Tiny on-device store for bookmarks and recently opened pages. */
class Store(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("archwiki_md3", Context.MODE_PRIVATE)

    private fun read(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { array.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun write(key: String, values: List<String>) {
        val array = JSONArray()
        values.forEach { array.put(it) }
        prefs.edit().putString(key, array.toString()).apply()
    }

    fun bookmarks(): List<String> = read("bookmarks")
    fun history(): List<String> = read("history")

    fun toggleBookmark(title: String) {
        val current = bookmarks().toMutableList()
        if (current.contains(title)) current.remove(title) else current.add(0, title)
        write("bookmarks", current)
    }

    fun recordHistory(title: String) {
        val current = history().toMutableList()
        current.remove(title)
        current.add(0, title)
        write("history", current.take(30))
    }
}
