package dev.yuanbao.archwiki.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.yuanbao.archwiki.data.SearchResult
import dev.yuanbao.archwiki.data.Settings
import dev.yuanbao.archwiki.data.Store
import dev.yuanbao.archwiki.data.WikiApi
import dev.yuanbao.archwiki.data.WikiPage
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class Tab { HOME, SEARCH, LIBRARY, SETTINGS }

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Ok<T>(val value: T) : UiState<T>
    data class Fail(val message: String) : UiState<Nothing>
}

class WikiViewModel(app: Application) : AndroidViewModel(app) {
    private val api = WikiApi()
    private val store = Store(app)
    private var searchJob: Job? = null
    private var pageJob: Job? = null
    private var suggestJob: Job? = null
    private val articleStack = ArrayDeque<String>()

    var settings by mutableStateOf(store.settings())
        private set
    var tab by mutableStateOf(Tab.entries[store.settings().startPage.coerceIn(0, 2)])
        private set
    var articleTitle by mutableStateOf<String?>(null)
        private set
    var queryText by mutableStateOf("")
    var searchState by mutableStateOf<UiState<List<SearchResult>>>(UiState.Idle)
        private set
    var articleState by mutableStateOf<UiState<WikiPage>>(UiState.Idle)
        private set
    var suggestions by mutableStateOf<List<String>>(emptyList())
        private set
    var fromCache by mutableStateOf(false)
        private set
    var notice by mutableStateOf<String?>(null)
        private set
    var libraryTab by mutableStateOf(0)
    var bookmarks by mutableStateOf(store.bookmarks())
        private set
    var history by mutableStateOf(store.history())
        private set
    var searchHistory by mutableStateOf(store.searchHistory())
        private set

    fun updateSettings(value: Settings) {
        store.save(value)
        settings = value
    }

    fun notify(message: String) { notice = message }
    fun consumeNotice() { notice = null }

    fun selectTab(value: Tab) {
        tab = value
        articleTitle = null
        articleStack.clear()
    }

    fun updateQuery(text: String) {
        queryText = text
        suggestJob?.cancel()
        suggestJob = viewModelScope.launch {
            suggestions = try { api.suggest(text) } catch (e: Exception) { emptyList() }
        }
    }

    fun search(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        queryText = q
        articleTitle = null
        tab = Tab.SEARCH
        if (settings.saveSearchHistory) {
            store.recordSearch(q)
            searchHistory = store.searchHistory()
        }
        if (!wifiOk()) {
            searchState = UiState.Fail("当前为仅 Wi-Fi 加载，请连接 Wi-Fi")
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            searchState = UiState.Loading
            searchState = try {
                UiState.Ok(api.search(q, settings.searchLimit, settings.preferChinese))
            } catch (e: Exception) {
                UiState.Fail(e.message ?: "搜索失败")
            }
        }
    }

    fun openPage(title: String, force: Boolean = false) {
        val clean = title.trim().replace(' ', '_')
        if (clean.isEmpty()) return
        val cached = if (settings.cacheRecent && !force) store.cacheGet(clean) else null
        if (cached != null) {
            articleState = UiState.Ok(cached)
            fromCache = true
        } else {
            fromCache = false
            articleState = UiState.Loading
        }
        if (articleStack.lastOrNull() != clean) articleStack.addLast(clean)
        articleTitle = clean
        loadPage(clean, cached != null)
    }

    private fun loadPage(title: String, hasCache: Boolean) {
        if (!wifiOk()) {
            if (hasCache) notice = "仅 Wi-Fi 加载：当前显示缓存内容"
            else articleState = UiState.Fail("当前为仅 Wi-Fi 加载，请连接 Wi-Fi")
            return
        }
        pageJob?.cancel()
        pageJob = viewModelScope.launch {
            if (!hasCache) articleState = UiState.Loading
            try {
                val page = api.page(title, settings.codeLanguageLabel)
                store.recordHistory(page.title)
                history = store.history()
                if (settings.cacheRecent) store.cachePut(page)
                fromCache = false
                articleState = UiState.Ok(page)
            } catch (e: Exception) {
                if (hasCache) notice = "刷新失败，继续显示缓存：${e.message ?: "网络错误"}"
                else articleState = UiState.Fail(e.message ?: "无法加载页面")
            }
        }
    }

    fun refresh() {
        val title = articleTitle ?: return
        val cached = if (settings.cacheRecent) store.cacheGet(title) else null
        loadPage(title, cached != null)
    }

    fun randomArticle() {
        if (!wifiOk()) {
            notice = "当前为仅 Wi-Fi 加载，请连接 Wi-Fi"
            return
        }
        viewModelScope.launch {
            try {
                openPage(api.randomTitle())
            } catch (e: Exception) {
                notice = "随机条目失败：${e.message ?: "网络错误"}"
            }
        }
    }

    fun toggleBookmark(title: String) {
        store.toggleBookmark(title)
        bookmarks = store.bookmarks()
    }

    fun isBookmarked(title: String): Boolean = bookmarks.contains(title)

    fun clearBookmarks() { store.clearBookmarks(); bookmarks = emptyList() }
    fun clearHistory() { store.clearHistory(); history = emptyList() }
    fun clearSearchHistory() { store.clearSearchHistory(); searchHistory = emptyList() }
    fun clearCache() { store.clearCache(); notice = "已清除离线缓存" }
    fun cacheSize(): Long = store.cacheSize()

    fun back(): Boolean {
        if (articleTitle != null) {
            articleStack.removeLastOrNull()
            val previous = articleStack.lastOrNull()
            articleTitle = previous
            if (previous != null) {
                val cached = if (settings.cacheRecent) store.cacheGet(previous) else null
                if (cached != null) {
                    articleState = UiState.Ok(cached)
                    fromCache = true
                    loadPage(previous, true)
                } else {
                    articleState = UiState.Loading
                    loadPage(previous, false)
                }
            }
            return true
        }
        if (tab != Tab.entries[settings.startPage.coerceIn(0, 2)]) {
            tab = Tab.entries[settings.startPage.coerceIn(0, 2)]
            return true
        }
        return false
    }

    private fun wifiOk(): Boolean {
        if (!settings.wifiOnly) return true
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}
