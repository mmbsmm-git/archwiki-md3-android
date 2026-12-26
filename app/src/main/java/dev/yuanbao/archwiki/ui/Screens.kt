package dev.yuanbao.archwiki.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yuanbao.archwiki.data.SearchResult
import dev.yuanbao.archwiki.data.WikiApi

private val QUICK_LINKS = listOf(
    "Installation_guide", "General_recommendations", "Pacman", "Arch_User_Repository",
    "Network_configuration", "NVIDIA", "Systemd", "GRUB",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(vm: WikiViewModel) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text("ArchWiki MD3", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "纯原生 ArchWiki 客户端 · M3 Expressive · 0.2.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "不套壳、不用 WebView，也不依赖官网 CSS。内容经 MediaWiki API 拉取后转成 Markdown，再由 Compose 原生组件渲染，因此外观与 App 主题一致。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Kotlin", "Jetpack Compose", "Material 3 Expressive", "Markdown", "MediaWiki API", "MaterialKolor")
                            .forEach { AssistChip(onClick = {}, label = { Text(it) }) }
                    }
                }
            }
        }
        item { SectionTitle("它怎么工作") }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    listOf(
                        "1" to "全文搜索：api.php?list=search，中文或英文关键词直接发送，可优先显示简体中文页面",
                        "2" to "实时取页：action=parse 拉取当前 HTML，跟随官网更新",
                        "3" to "转换：Jsoup 去除导航噪音，转成 Markdown（代码块、表格、提示框）",
                        "4" to "渲染：Compose 原生组件 + M3 排版与配色，按章节分块，可跳转目录",
                    ).forEach { (n, text) ->
                        Row(Modifier.padding(vertical = 5.dp)) {
                            Text(n, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.size(12.dp))
                            Text(text, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        item { SectionTitle("随手走走") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { vm.randomArticle() }, label = { Text("随机条目") }, leadingIcon = {
                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                })
                AssistChip(onClick = { vm.selectTab(Tab.SEARCH) }, label = { Text("开始搜索") }, leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                })
                AssistChip(onClick = { vm.selectTab(Tab.BROWSE) }, label = { Text("Wiki 目录") }, leadingIcon = {
                    Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(18.dp))
                })
            }
        }
        if (vm.settings.showQuickLinks) {
            item { SectionTitle("常用页面") }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QUICK_LINKS.forEach { title ->
                        AssistChip(onClick = { vm.openPage(title) }, label = { Text(title.replace('_', ' ')) })
                    }
                }
            }
        }
        if (vm.history.isNotEmpty()) {
            item { SectionTitle("最近阅读") }
            items(vm.history.take(8), key = { "h:$it" }) { LinkRow(it, vm) }
        }
        item { SectionTitle("关于") }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "数据来自 wiki.archlinux.org（GFDL）。配色方案采用 ColorBlendr 的 10 种 Monet 风格预设，由 MaterialKolor 生成；M3 Expressive 交互参照 WikiReader，正文渲染用 multiplatform-markdown-renderer-m3。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/mmbsmm-git/archwiki-md3-android")))
                        }
                    }) { Text("项目源码") }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun SearchScreen(vm: WikiViewModel) {
    val focusManager = LocalFocusManager.current
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = vm.queryText,
            onValueChange = { vm.updateQuery(it) },
            label = { Text("中文 / 英文关键词") },
            placeholder = { Text("例如：蓝牙、pacman mirror、fstab") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (vm.queryText.isNotEmpty()) {
                    IconButton(onClick = { vm.updateQuery("") }) {
                        Icon(Icons.Default.Close, contentDescription = "清空")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                focusManager.clearFocus()
                vm.search(vm.queryText)
            }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        when (val state = vm.searchState) {
            UiState.Idle -> {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    if (vm.suggestions.isNotEmpty()) {
                        SectionTitle("联想词")
                        FlowRowChips(vm.suggestions) { vm.openPage(it) }
                    }
                    if (vm.searchHistory.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionTitle("搜索历史")
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { vm.clearSearchHistory() }) { Text("清空") }
                        }
                        FlowRowChips(vm.searchHistory) { vm.search(it) }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "搜索会把关键词原样发给 ArchWiki 全文检索，中文页面与英文页面都在结果里；可在设置中让简体中文页面排前面。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            UiState.Loading -> LoadingBox("正在全文检索…")
            is UiState.Fail -> ErrorBox(state.message) { vm.search(vm.queryText) }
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
                                    Text(result.title.replace('_', ' '), style = MaterialTheme.typography.titleSmall)
                                },
                                supportingContent = {
                                    Text(result.snippet, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                },
                                overlineContent = {
                                    Row {
                                        if (result.isChinese) {
                                            Text("简体中文 · ", color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (result.timestamp.isNotEmpty()) Text(result.timestamp)
                                    }
                                },
                                trailingContent = {
                                    Icon(Icons.Default.ChevronRight, contentDescription = null)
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
}

@Composable
fun LibraryScreen(vm: WikiViewModel) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = vm.libraryTab == 0, onClick = { vm.libraryTab = 0 },
                label = { Text("收藏 (${vm.bookmarks.size})") },
                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp)) })
            FilterChip(selected = vm.libraryTab == 1, onClick = { vm.libraryTab = 1 },
                label = { Text("历史 (${vm.history.size})") },
                leadingIcon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) })
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { if (vm.libraryTab == 0) vm.clearBookmarks() else vm.clearHistory() }) {
                Icon(Icons.Default.Delete, contentDescription = "清空")
            }
        }
        val list = if (vm.libraryTab == 0) vm.bookmarks else vm.history
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text("这里还是空的", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it }) { LinkRow(it, vm) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowChips(items: List<String>, onClick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { AssistChip(onClick = { onClick(it) }, label = { Text(it.replace('_', ' '), maxLines = 1) }) }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
}

@Composable
fun LinkRow(title: String, vm: WikiViewModel) {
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
        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
        modifier = Modifier.clickable { vm.openPage(title) },
    )
    HorizontalDivider()
}

@Composable
fun LoadingBox(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ElevatedCard(
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier.padding(24.dp),
        ) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("加载失败", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer)
                TextButton(onClick = onRetry) { Text("重试") }
            }
        }
    }
}
