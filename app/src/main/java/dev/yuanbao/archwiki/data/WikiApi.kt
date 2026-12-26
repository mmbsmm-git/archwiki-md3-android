package dev.yuanbao.archwiki.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup
import java.util.concurrent.TimeUnit

data class SearchResult(
    val title: String,
    val snippet: String,
    val timestamp: String,
) {
    val isChinese: Boolean get() = title.contains("_(简体中文)") || title.contains("_(正體中文)")
}

data class WikiSection(val level: Int, val title: String, val anchor: String)

data class WikiPage(
    val title: String,
    val markdown: String,
    val sections: List<WikiSection>,
    val updated: String = "",
    val categories: List<String> = emptyList(),
)

class WikiApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    private val base = "https://wiki.archlinux.org/api.php"

    private fun url(block: HttpUrl.Builder.() -> Unit): HttpUrl =
        base.toHttpUrl().newBuilder().apply(block).build()

    private fun get(url: HttpUrl): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ArchWiki-MD3/0.2 (native Compose client; +https://github.com)")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}: ${body.take(200)}")
            return body
        }
    }

    /** MediaWiki full-text search; Chinese keywords are sent as-is (mixed CN/EN search). */
    suspend fun search(query: String, limit: Int, preferChinese: Boolean): List<SearchResult> =
        withContext(Dispatchers.IO) {
            val root = JSONObject(get(url {
                addQueryParameter("action", "query")
                addQueryParameter("list", "search")
                addQueryParameter("srsearch", query)
                addQueryParameter("srnamespace", "0")
                addQueryParameter("srlimit", limit.toString())
                addQueryParameter("srprop", "snippet|timestamp")
                addQueryParameter("format", "json")
                addQueryParameter("formatversion", "2")
            }))
            val results = root.optJSONObject("query")?.optJSONArray("search") ?: return@withContext emptyList()
            val list = (0 until results.length()).map { i ->
                val item = results.getJSONObject(i)
                SearchResult(
                    title = item.optString("title"),
                    snippet = Jsoup.parseBodyFragment(item.optString("snippet")).text(),
                    timestamp = item.optString("timestamp").take(10),
                )
            }
            if (preferChinese) list.sortedByDescending { it.isChinese } else list
        }

    /** Search-as-you-type titles via the opensearch API. */
    suspend fun suggest(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val text = get(url {
            addQueryParameter("action", "opensearch")
            addQueryParameter("search", query)
            addQueryParameter("limit", "8")
            addQueryParameter("format", "json")
            addQueryParameter("formatversion", "2")
        })
        val titles = try {
            val arr = org.json.JSONArray(text)
            if (arr.length() < 2) return@withContext emptyList()
            arr.getJSONArray(1)
        } catch (e: Exception) {
            val obj = JSONObject(text)
            obj.optJSONArray("1") ?: return@withContext emptyList()
        }
        (0 until titles.length()).map { titles.getString(it) }
    }

    /** A random article title. */
    suspend fun randomTitle(): String = withContext(Dispatchers.IO) {
        val root = JSONObject(get(url {
            addQueryParameter("action", "query")
            addQueryParameter("list", "random")
            addQueryParameter("rnnamespace", "0")
            addQueryParameter("rnlimit", "1")
            addQueryParameter("format", "json")
            addQueryParameter("formatversion", "2")
        }))
        root.getJSONObject("query").getJSONArray("random").getJSONObject(0).getString("title")
    }

    /** Always fetches live content, so articles follow the current ArchWiki pages. */
    suspend fun page(title: String, codeLanguageLabel: Boolean = true): WikiPage = withContext(Dispatchers.IO) {
        val root = JSONObject(get(url {
            addQueryParameter("action", "parse")
            addQueryParameter("page", title)
            addQueryParameter("prop", "text|sections|displaytitle")
            addQueryParameter("format", "json")
            addQueryParameter("formatversion", "2")
        }))
        val error = root.optJSONObject("error")
        if (error != null) throw IllegalStateException(error.optString("info", "API 错误"))
        val parse = root.optJSONObject("parse") ?: throw IllegalStateException("API 返回异常")
        val sectionsArray = parse.optJSONArray("sections")
        val sections = if (sectionsArray == null) emptyList() else
            (0 until sectionsArray.length()).mapNotNull { i ->
                val s = sectionsArray.optJSONObject(i) ?: return@mapNotNull null
                WikiSection(
                    level = s.optString("level").toIntOrNull() ?: 1,
                    title = Jsoup.parseBodyFragment(s.optString("line")).text(),
                    anchor = s.optString("anchor"),
                )
            }
        val realTitle = parse.optString("title", title)
        WikiPage(
            title = realTitle,
            markdown = HtmlToMarkdown.convert(parse.optString("text"), codeLanguageLabel),
            sections = sections,
            updated = lastModified(realTitle),
            categories = categoriesOf(realTitle),
        )
    }

    /** Parse the official "Table of contents" page into an indented, clickable tree. */
    suspend fun tableOfContents(pageTitle: String): List<TocEntry> = withContext(Dispatchers.IO) {
        val root = JSONObject(get(url {
            addQueryParameter("action", "parse")
            addQueryParameter("page", pageTitle)
            addQueryParameter("prop", "text")
            addQueryParameter("format", "json")
            addQueryParameter("formatversion", "2")
        }))
        val error = root.optJSONObject("error")
        if (error != null) throw IllegalStateException(error.optString("info", "目录页不存在"))
        val html = root.optJSONObject("parse")?.optString("text").orEmpty()
        val doc = Jsoup.parseBodyFragment(html, SITE)
        doc.select("script,style,.mw-editsection,.mw-toc,.toc,#toc,sup.reference").remove()
        val content = doc.selectFirst(".mw-parser-output") ?: doc.body()
        val entries = mutableListOf<TocEntry>()
        val countRegex = Regex("\\(\\s*(\\d+)\\s*\\)$")
        content.select("li").forEach { li ->
            val a = li.selectFirst("a[href]") ?: return@forEach
            val title = pageTitleFromHref(a.attr("href")) ?: return@forEach
            if (title.contains(":")) {
                // Skip interwiki / special links that aren't Category: entries.
                if (!title.startsWith("Category:")) return@forEach
            }
            val prefix = li.ownText().trim()
            val raw = (prefix + a.text().trim()).trim()
            if (raw.isEmpty() || raw.length > 90) return@forEach
            val count = countRegex.find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val label = countRegex.replace(raw, "").trim()
            val depth = (li.parents().count { it.tagName() == "ul" || it.tagName() == "ol" } - 1)
                .coerceIn(0, 4)
            entries.add(TocEntry(label, count, depth, title, title.startsWith("Category:")))
        }
        entries.distinctBy { it.target }
    }

    /** Members of a Category: page — subcategories and articles. */
    suspend fun categoryMembers(category: String): BrowseData = withContext(Dispatchers.IO) {
        val cmTitle = if (category.startsWith("Category:")) category else "Category:$category"
        val root = JSONObject(get(url {
            addQueryParameter("action", "query")
            addQueryParameter("list", "categorymembers")
            addQueryParameter("cmtitle", cmTitle)
            addQueryParameter("cmtype", "page|subcat")
            addQueryParameter("cmprop", "title|type")
            addQueryParameter("cmlimit", "500")
            addQueryParameter("format", "json")
            addQueryParameter("formatversion", "2")
        }))
        val arr = root.optJSONObject("query")?.optJSONArray("categorymembers")
            ?: return@withContext BrowseData(isRoot = false)
        val subs = mutableListOf<CategoryEntry>()
        val pages = mutableListOf<CategoryEntry>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val title = item.optString("title")
            if (title.isBlank()) continue
            val isCat = item.optString("type") == "subcat" || item.optInt("ns") == 14 ||
                title.startsWith("Category:")
            val entry = CategoryEntry(
                title = title.removePrefix("Category:").replace('_', ' '),
                isCategory = isCat,
            )
            if (isCat) subs += entry else pages += entry
        }
        BrowseData(subCategories = subs, pages = pages, isRoot = false)
    }

    /** Categories an article belongs to, without the "Category:" prefix. */
    private fun categoriesOf(title: String): List<String> = try {
        val root = JSONObject(get(url {
            addQueryParameter("action", "query")
            addQueryParameter("prop", "categories")
            addQueryParameter("titles", title)
            addQueryParameter("cllimit", "50")
            addQueryParameter("format", "json")
            addQueryParameter("formatversion", "2")
        }))
        val page = root.optJSONObject("query")?.optJSONArray("pages")?.optJSONObject(0)
        val arr = page?.optJSONArray("categories")
        if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.optString("title")?.removePrefix("Category:")
        }.filter { it.isNotBlank() }
    } catch (e: Exception) {
        emptyList()
    }

    private fun pageTitleFromHref(href: String): String? {
        val raw = when {
            href.startsWith("/title/") -> href.removePrefix("/title/")
            href.contains("/title/") -> href.substringAfter("/title/")
            else -> return null
        }.substringBefore('#').substringBefore('?')
        if (raw.isBlank() || raw.startsWith("Special:") || raw.startsWith("File:")) return null
        return try {
            java.net.URLDecoder.decode(raw, "UTF-8").replace(' ', '_')
        } catch (e: Exception) {
            raw
        }
    }

    private fun lastModified(title: String): String = try {
        val root = JSONObject(get(url {
            addQueryParameter("action", "query")
            addQueryParameter("prop", "revisions")
            addQueryParameter("rvprop", "timestamp")
            addQueryParameter("rvlimit", "1")
            addQueryParameter("titles", title)
            addQueryParameter("format", "json")
            addQueryParameter("formatversion", "2")
        }))
        val p = root.getJSONObject("query").getJSONArray("pages").getJSONObject(0)
        p.optJSONArray("revisions")?.optJSONObject(0)?.optString("timestamp")?.take(10).orEmpty()
    } catch (e: Exception) {
        ""
    }

    companion object {
        const val SITE = "https://wiki.archlinux.org"
    }
}
