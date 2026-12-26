package dev.yuanbao.archwiki.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Preferences, bookmarks, history, search history and a small offline page cache. */
class Store(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("archwiki_md3", Context.MODE_PRIVATE)
    private val cacheDir = File(app.cacheDir, "pages")

    fun settings(): Settings = Settings(
        dynamicColor = prefs.getBoolean("dynamicColor", true),
        paletteStyleIndex = prefs.getInt("paletteStyleIndex", 0),
        seedHex = prefs.getString("seedHex", "#1793D1") ?: "#1793D1",
        darkMode = prefs.getInt("darkMode", 0),
        amoled = prefs.getBoolean("amoled", false),
        contrast = prefs.getFloat("contrast", 0f).toDouble(),
        corner = prefs.getInt("corner", 1),
        fontSize = prefs.getFloat("fontSize", 16f),
        lineHeight = prefs.getFloat("lineHeight", 1.5f),
        fontFamily = prefs.getInt("fontFamily", 0),
        readingWidth = prefs.getInt("readingWidth", 1),
        showTocFab = prefs.getBoolean("showTocFab", true),
        codeLanguageLabel = prefs.getBoolean("codeLanguageLabel", true),
        searchLimit = prefs.getInt("searchLimit", 30),
        preferChinese = prefs.getBoolean("preferChinese", true),
        saveSearchHistory = prefs.getBoolean("saveSearchHistory", true),
        wifiOnly = prefs.getBoolean("wifiOnly", false),
        cacheRecent = prefs.getBoolean("cacheRecent", true),
        startPage = prefs.getInt("startPage", 0),
        tocLanguage = prefs.getInt("tocLanguage", 0),
        showUpdatedTime = prefs.getBoolean("showUpdatedTime", true),
        showQuickLinks = prefs.getBoolean("showQuickLinks", true),
        externalLinkConfirm = prefs.getBoolean("externalLinkConfirm", false),
    )

    fun save(s: Settings) {
        prefs.edit()
            .putBoolean("dynamicColor", s.dynamicColor)
            .putInt("paletteStyleIndex", s.paletteStyleIndex)
            .putString("seedHex", s.seedHex)
            .putInt("darkMode", s.darkMode)
            .putBoolean("amoled", s.amoled)
            .putFloat("contrast", s.contrast.toFloat())
            .putInt("corner", s.corner)
            .putFloat("fontSize", s.fontSize)
            .putFloat("lineHeight", s.lineHeight)
            .putInt("fontFamily", s.fontFamily)
            .putInt("readingWidth", s.readingWidth)
            .putBoolean("showTocFab", s.showTocFab)
            .putBoolean("codeLanguageLabel", s.codeLanguageLabel)
            .putInt("searchLimit", s.searchLimit)
            .putBoolean("preferChinese", s.preferChinese)
            .putBoolean("saveSearchHistory", s.saveSearchHistory)
            .putBoolean("wifiOnly", s.wifiOnly)
            .putBoolean("cacheRecent", s.cacheRecent)
            .putInt("startPage", s.startPage)
            .putInt("tocLanguage", s.tocLanguage)
            .putBoolean("showUpdatedTime", s.showUpdatedTime)
            .putBoolean("showQuickLinks", s.showQuickLinks)
            .putBoolean("externalLinkConfirm", s.externalLinkConfirm)
            .apply()
    }

    private fun readList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { a.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun writeList(key: String, values: List<String>) {
        val a = JSONArray()
        values.forEach { a.put(it) }
        prefs.edit().putString(key, a.toString()).apply()
    }

    fun bookmarks(): List<String> = readList("bookmarks")
    fun history(): List<String> = readList("history")
    fun searchHistory(): List<String> = readList("searchHistory")

    fun toggleBookmark(title: String) {
        val v = bookmarks().toMutableList()
        if (v.contains(title)) v.remove(title) else v.add(0, title)
        writeList("bookmarks", v)
    }

    fun isBookmarked(title: String): Boolean = bookmarks().contains(title)

    fun recordHistory(title: String) {
        val v = history().toMutableList()
        v.remove(title)
        v.add(0, title)
        writeList("history", v.take(50))
    }

    fun recordSearch(query: String) {
        val v = searchHistory().toMutableList()
        v.remove(query)
        v.add(0, query)
        writeList("searchHistory", v.take(20))
    }

    fun clearBookmarks() = writeList("bookmarks", emptyList())
    fun clearHistory() = writeList("history", emptyList())
    fun clearSearchHistory() = writeList("searchHistory", emptyList())

    private fun cacheFile(title: String) =
        File(cacheDir, java.net.URLEncoder.encode(title, "UTF-8") + ".json")

    fun cachePut(page: WikiPage) {
        try {
            cacheDir.mkdirs()
            val sections = JSONArray()
            page.sections.forEach {
                sections.put(JSONObject().put("level", it.level).put("title", it.title).put("anchor", it.anchor))
            }
            val cats = JSONArray()
            page.categories.forEach { cats.put(it) }
            val obj = JSONObject()
                .put("title", page.title)
                .put("markdown", page.markdown)
                .put("updated", page.updated)
                .put("savedAt", System.currentTimeMillis())
                .put("sections", sections)
                .put("categories", cats)
            cacheFile(page.title).writeText(obj.toString())
        } catch (e: Exception) {
            // Cache is best-effort only.
        }
    }

    fun cacheGet(title: String): WikiPage? = try {
        val file = cacheFile(title)
        if (!file.exists()) null else {
            val obj = JSONObject(file.readText())
            val arr = obj.optJSONArray("sections")
            val sections = if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { i ->
                val s = arr.optJSONObject(i) ?: return@mapNotNull null
                WikiSection(s.optInt("level", 1), s.optString("title"), s.optString("anchor"))
            }
            val catArr = obj.optJSONArray("categories")
            val cats = if (catArr == null) emptyList() else
                (0 until catArr.length()).mapNotNull { catArr.optString(it) }
            WikiPage(obj.optString("title", title), obj.optString("markdown"), sections,
                obj.optString("updated"), cats)
        }
    } catch (e: Exception) {
        null
    }

    fun clearCache() {
        cacheDir.listFiles()?.forEach { it.delete() }
    }

    fun cacheSize(): Long = cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
}
