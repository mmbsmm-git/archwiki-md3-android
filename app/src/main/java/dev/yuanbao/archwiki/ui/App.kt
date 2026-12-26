package dev.yuanbao.archwiki.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.yuanbao.archwiki.data.HtmlToMarkdown

/** Intercepts in-wiki links so they open inside the native client. */
private class WikiUriHandler(
    private val fallback: UriHandler,
    private val confirmExternal: () -> Boolean,
    private val onNotice: (String) -> Unit,
    private val onPage: (String) -> Unit,
) : UriHandler {
    override fun openUri(uri: String) {
        if (uri.startsWith(HtmlToMarkdown.PAGE_SCHEME)) {
            onPage(uri.removePrefix(HtmlToMarkdown.PAGE_SCHEME))
        } else if (confirmExternal()) {
            onNotice("已拦截外链：$uri")
        } else {
            runCatching { fallback.openUri(uri) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchWikiApp(vm: WikiViewModel = viewModel()) {
    val fallback = LocalUriHandler.current
    val handler = remember(fallback, vm) {
        WikiUriHandler(
            fallback = fallback,
            confirmExternal = { vm.settings.externalLinkConfirm },
            onNotice = { vm.notify(it) },
            onPage = { vm.openPage(it) },
        )
    }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm.notice) {
        vm.notice?.let {
            snackbar.showSnackbar(it)
            vm.consumeNotice()
        }
    }
    val canGoBack = vm.articleTitle != null || vm.tab != startTabFor(vm.settings) ||
        (vm.tab == Tab.BROWSE && vm.browsePath.isNotEmpty())
    BackHandler(enabled = canGoBack) { vm.back() }

    CompositionLocalProvider(LocalUriHandler provides handler) {
        Scaffold(
            topBar = { AppTopBar(vm) },
            bottomBar = { if (vm.articleTitle == null) AppNavigationBar(vm) },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                val title = vm.articleTitle
                if (title != null) {
                    ArticleScreen(vm, title)
                } else {
                    when (vm.tab) {
                        Tab.HOME -> HomeScreen(vm)
                        Tab.SEARCH -> SearchScreen(vm)
                        Tab.LIBRARY -> LibraryScreen(vm)
                        Tab.SETTINGS -> SettingsScreen(vm)
                        Tab.BROWSE -> BrowseScreen(vm)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(vm: WikiViewModel) {
    val title = vm.articleTitle
    TopAppBar(
        title = {
            Text(
                when {
                    title != null -> title.replace('_', ' ')
                    vm.tab == Tab.HOME -> "ArchWiki · 项目简介"
                    vm.tab == Tab.SEARCH -> "全文搜索"
                    vm.tab == Tab.LIBRARY -> "收藏与历史"
                    vm.tab == Tab.BROWSE -> vm.browsePath.lastOrNull()?.replace('_', ' ')
                        ?: "Wiki 目录"
                    else -> "设置"
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            if (title != null) {
                IconButton(onClick = { vm.back() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            }
        },
        actions = {
            if (title != null) {
                IconButton(onClick = { vm.refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "刷新")
                }
            }
        },
    )
}

@Composable
private fun AppNavigationBar(vm: WikiViewModel) {
    NavigationBar {
        NavigationBarItem(
            selected = vm.tab == Tab.HOME,
            onClick = { vm.selectTab(Tab.HOME) },
            icon = { Icon(Icons.Default.Home, contentDescription = null) },
            label = { Text("简介") },
        )
        NavigationBarItem(
            selected = vm.tab == Tab.BROWSE,
            onClick = { vm.selectTab(Tab.BROWSE) },
            icon = { Icon(Icons.Default.AccountTree, contentDescription = null) },
            label = { Text("目录") },
        )
        NavigationBarItem(
            selected = vm.tab == Tab.SEARCH,
            onClick = { vm.selectTab(Tab.SEARCH) },
            icon = { Icon(Icons.Default.Search, contentDescription = null) },
            label = { Text("搜索") },
        )
        NavigationBarItem(
            selected = vm.tab == Tab.LIBRARY,
            onClick = { vm.selectTab(Tab.LIBRARY) },
            icon = { Icon(Icons.Default.Star, contentDescription = null) },
            label = { Text("收藏") },
        )
        NavigationBarItem(
            selected = vm.tab == Tab.SETTINGS,
            onClick = { vm.selectTab(Tab.SETTINGS) },
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("设置") },
        )
    }
}
