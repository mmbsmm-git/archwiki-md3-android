package dev.yuanbao.archwiki.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
)

data class WikiPage(
    val title: String,
    val markdown: String,
    val sections: List<WikiSection>,
)

data class WikiSection(val level: Int, val title: String, val anchor: String)

class WikiApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    private val base = "https://wiki.archlinux.org/api.php"

    private fun get(url: okhttp3.HttpUrl): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ArchWiki-MD3/0.1 (native Compose client; +https://github.com)")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}: ${body.take(200)}")
            return body
        }
    }

    /** MediaWiki full-text search (CirrusSearch under the hood). */
    suspend fun search(query: String): List<SearchResult> = withContext(Dispatchers.IO) {
        val url = base.toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("list", "search")
            .addQueryParameter("srsearch", query)
            .addQueryParameter("srnamespace", "0")
            .addQueryParameter("srlimit", "30")
            .addQueryParameter("srprop", "snippet|timestamp")
            .addQueryParameter("format", "json")
            .addQueryParameter("formatversion", "2")
            .build()
        val root = JSONObject(get(url))
        val results = root.optJSONObject("query")?.optJSONArray("search")
            ?: return@withContext emptyList()
        (0 until results.length()).map { i ->
            val item = results.getJSONObject(i)
            SearchResult(
                title = item.optString("title"),
                // Snippets come back as HTML with <span class="searchmatch"> highlights.
                snippet = Jsoup.parseBodyFragment(item.optString("snippet")).text(),
                timestamp = item.optString("timestamp").take(10),
            )
        }
    }

    /** Always fetches live content, so articles follow the current ArchWiki pages. */
    suspend fun page(title: String): WikiPage = withContext(Dispatchers.IO) {
        val url = base.toHttpUrl().newBuilder()
            .addQueryParameter("action", "parse")
            .addQueryParameter("page", title)
            .addQueryParameter("prop", "text|sections|displaytitle")
            .addQueryParameter("format", "json")
            .addQueryParameter("formatversion", "2")
            .build()
        val root = JSONObject(get(url))
        val error = root.optJSONObject("error")
        if (error != null) throw IllegalStateException(error.optString("info", "API error"))
        val parse = root.optJSONObject("parse")
            ?: throw IllegalStateException("Unexpected API response")
        val html = parse.optString("text")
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
        WikiPage(
            title = parse.optString("title", title),
            markdown = HtmlToMarkdown.convert(html),
            sections = sections,
        )
    }

    companion object {
        const val SITE = "https://wiki.archlinux.org"
    }
}
