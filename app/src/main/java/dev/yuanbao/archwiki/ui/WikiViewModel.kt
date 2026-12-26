package dev.yuanbao.archwiki.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.yuanbao.archwiki.data.SearchResult
import dev.yuanbao.archwiki.data.Store
import dev.yuanbao.archwiki.data.WikiApi
import dev.yuanbao.archwiki.data.WikiPage
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Home : Screen
    data class Search(val query: String) : Screen
    data class Article(val title: String) : Screen
}

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Ok<T>(val value: T) : UiState<T>
    data class Fail(val message: String) : UiState<Nothing>
}

class WikiViewModel(app: Application) : AndroidViewModel(app) {
    private val api = WikiApi()
    private val store = Store(app)
    private val stack = ArrayDeque<Screen>().apply { add(Screen.Home) }
    private var searchJob: Job? = null
    private var pageJob: Job? = null

    var screen by mutableStateOf<Screen>(Screen.Home)
        private set
    var queryText by mutableStateOf("")
    var searchState by mutableStateOf<UiState<List<SearchResult>>>(UiState.Idle)
        private set
    var articleState by mutableStateOf<UiState<WikiPage>>(UiState.Idle)
        private set
    var bookmarks by mutableStateOf(store.bookmarks())
        private set
    var history by mutableStateOf(store.history())
        private set

    fun search(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        queryText = q
        navigate(Screen.Search(q))
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            searchState = UiState.Loading
            searchState = try {
                UiState.Ok(api.search(q))
            } catch (e: Exception) {
                UiState.Fail(e.message ?: "Search failed")
            }
        }
    }

    fun openPage(title: String, force: Boolean = false) {
        val clean = title.trim().replace(' ', '_')
        if (clean.isEmpty()) return
        navigate(Screen.Article(clean))
        if (!force && (articleState as? UiState.Ok)?.value?.title == clean) return
        pageJob?.cancel()
        pageJob = viewModelScope.launch {
            articleState = UiState.Loading
            articleState = try {
                val page = api.page(clean)
                store.recordHistory(page.title)
                history = store.history()
                UiState.Ok(page)
            } catch (e: Exception) {
                UiState.Fail(e.message ?: "Could not load this page")
            }
        }
    }

    fun refresh() {
        val current = screen as? Screen.Article ?: return
        openPage(current.title, force = true)
    }

    fun toggleBookmark(title: String) {
        store.toggleBookmark(title)
        bookmarks = store.bookmarks()
    }

    fun isBookmarked(title: String): Boolean = bookmarks.contains(title)

    fun goHome() {
        stack.clear()
        stack.add(Screen.Home)
        screen = Screen.Home
    }

    fun back(): Boolean {
        if (stack.size <= 1) return false
        stack.removeLast()
        screen = stack.last()
        return true
    }

    private fun navigate(target: Screen) {
        if (stack.lastOrNull() == target) {
            screen = target
            return
        }
        stack.addLast(target)
        screen = target
    }
}
