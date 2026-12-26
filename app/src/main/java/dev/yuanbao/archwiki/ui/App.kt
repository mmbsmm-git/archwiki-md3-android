package dev.yuanbao.archwiki.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mikepenz.markdown.m3.Markdown
import dev.yuanbao.archwiki.data.HtmlToMarkdown
import dev.yuanbao.archwiki.data.SearchResult
import dev.yuanbao.archwiki.data.WikiApi
import dev.yuanbao.archwiki.data.WikiPage

private val QUICK_LINKS = listOf(
    "Installation_guide",
    "General_recommendations",
    "Pacman",
    "Arch_User_Repository",
    "Network_configuration",
    "NVIDIA",
)

/** Intercepts in-wiki links so they open inside the native client. */
private class WikiUriHandler(
    private val fallback: UriHandler,
    private val onPage: (String) -> Unit,
) : UriHandler {
    override fun openUri(uri: String) {
        if (uri.startsWith(HtmlToMarkdown.PAGE_SCHEME)) {
            onPage(uri.removePrefix(HtmlToMarkdown.PAGE_SCHEME))
        } else {
            runCatching { fallback.openUri(uri) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchWikiApp(vm: WikiViewModel = viewModel()) {
    val fallbackHandler = LocalUriHandler.current
    val handler = remember(fallbackHandler, vm) {
        WikiUriHandler(fallbackHandler) { title -> vm.openPage(title) }
    }
    BackHandler(enabled = vm.screen !is Screen.Home) { vm.back() }

    CompositionLocalProvider(LocalUriHandler provides handler) {
        Scaffold(
            topBar = { AppTopBar(vm) },
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (val screen = vm.screen) {
                    Screen.Home -> HomeScreen(vm)
                    is Screen.Search -> SearchScreen(vm, screen.query)
                    is Screen.Article -> ArticleScreen(vm, screen.title)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(vm: WikiViewModel) {
    val context = LocalContext.current
    TopAppBar(
        title = {
            Text(
                when (val s = vm.screen) {
                    Screen.Home -> "ArchWiki"
                    is Screen.Search -> "搜索：${s.query}"
                    is Screen.Article -> s.title.replace('_', ' ')
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            if (vm.screen !is Screen.Home) {
                IconButton(onClick = { vm.back() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            }
        },
        actions = {
            when (vm.screen) {
                is Screen.Article -> {
                    val title = (vm.screen as Screen.Article).title
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新")
                    }
                    IconButton(onClick = { vm.toggleBookmark(title) }) {
                        Icon(
                            if (vm.isBookmarked(title)) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "收藏",
                        )
                    }
                    IconButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("${WikiApi.SITE}/title/$title"))
                            )
                        }
                    }) {
                        Icon(Icons.Default.OpenInNew, contentDescription = "在浏览器打开")
                    }
                }
                else -> {}
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeScreen(vm: WikiViewModel) {
    val focusManager = LocalFocusManager.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Text("按需查阅，实时更新", style = MaterialTheme.typography.titleMedium)
            Text(
                "内容来自 wiki.archlinux.org 的 MediaWiki API，正文转 Markdown 后由原生组件渲染。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
        }
        item {
            OutlinedTextField(
                value = vm.queryText,
                onValueChange = { vm.queryText = it },
                label = { Text("全文搜索") },
                placeholder = { Text("例如：pacman mirror、蓝牙、fstab") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (vm.queryText.isNotEmpty()) {
                        IconButton(onClick = { vm.queryText = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "清空")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    focusManager.clearFocus()
                    vm.search(vm.queryText)
                }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Text(
                "常用页面",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QUICK_LINKS.forEach { title ->
                    AssistChip(
                        onClick = { vm.openPage(title) },
                        label = { Text(title.replace('_', ' ')) },
                    )
                }
            }
        }
        if (vm.bookmarks.isNotEmpty()) {
            item { SectionTitle("收藏") }
            items(vm.bookmarks, key = { "b:$it" }) { LinkRow(it, vm) }
        }
        if (vm.history.isNotEmpty()) {
            item { SectionTitle("最近访问") }
            items(vm.history.take(12), key = { "h:$it" }) { LinkRow(it, vm) }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun LinkRow(title: String, vm: WikiViewModel) {
    ListItem(
        headlineContent = { Text(title.replace('_', ' '), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingContent = {
            Icon(
                if (vm.isBookmarked(title)) Icons.Default.Star else Icons.Default.History,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        modifier = Modifier.clickable { vm.openPage(title) },
    )
    HorizontalDivider()
}

@Composable
private fun SearchScreen(vm: WikiViewModel, query: String) {
    when (val state = vm.searchState) {
        UiState.Idle, UiState.Loading -> LoadingBox("正在全文检索…")
        is UiState.Fail -> ErrorBox(state.message) { vm.search(query) }
        is UiState.Ok -> {
            val results: List<SearchResult> = state.value
            if (results.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("没有找到相关条目", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(results, key = { it.title }) { result ->
                        ListItem(
                            headlineContent = {
                                Text(result.title, style = MaterialTheme.typography.titleSmall)
                            },
                            supportingContent = {
                                Text(result.snippet, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            },
                            overlineContent = {
                                if (result.timestamp.isNotEmpty()) Text(result.timestamp)
                            },
                            modifier = Modifier.clickable { vm.openPage(result.title) },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleScreen(vm: WikiViewModel, title: String) {
    when (val state = vm.articleState) {
        UiState.Idle, UiState.Loading -> LoadingBox("正在获取最新页面…")
        is UiState.Fail -> ErrorBox(state.message) { vm.openPage(title, force = true) }
        is UiState.Ok -> {
            val page: WikiPage = state.value
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Markdown(
                    content = page.markdown,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(48.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "每次打开都从 ArchWiki 实时拉取，无缓存。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun LoadingBox(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ErrorBox(message: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
            ),
            modifier = Modifier.padding(24.dp),
        ) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("加载失败", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                TextButton(onClick = onRetry) { Text("重试") }
            }
        }
    }
}
