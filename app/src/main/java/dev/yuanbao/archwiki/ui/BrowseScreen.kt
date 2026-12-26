package dev.yuanbao.archwiki.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yuanbao.archwiki.data.BrowseData
import dev.yuanbao.archwiki.data.CategoryEntry
import dev.yuanbao.archwiki.data.TocEntry

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowseScreen(vm: WikiViewModel) {
    Column(Modifier.fillMaxSize()) {
        BrowseHeader(vm)
        when (val state = vm.browseState) {
            UiState.Idle, UiState.Loading -> LoadingBox("正在读取 Wiki 目录…")
            is UiState.Fail -> ErrorBox(state.message) { vm.browseReload() }
            is UiState.Ok -> BrowseContent(vm, state.value)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrowseHeader(vm: WikiViewModel) {
    ElevatedCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (vm.browsePath.isEmpty()) "官方分类目录" else "分类浏览",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                AssistChip(onClick = { vm.browseReload() }, label = { Text("刷新") }, leadingIcon = {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AssistChip(onClick = { vm.browseRoot() },
                    label = { Text(if (vm.settings.tocLanguage == 1) "中文目录" else "Wiki 目录") },
                    leadingIcon = {
                        Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                    })
                vm.browsePath.forEachIndexed { index, name ->
                    Icon(Icons.Default.ChevronRight, contentDescription = null,
                        modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    AssistChip(onClick = { vm.browseTo(index + 1) },
                        label = { Text(name.replace('_', ' '), maxLines = 1) })
                }
            }
            if (vm.browsePath.isEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "来自 ArchWiki 的 Table of contents 分类树，层级与编号按官方目录展示；点分类进入成员列表，点条目直接打开文章。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { vm.updateSettings(vm.settings.copy(tocLanguage = 0)) },
                        label = { Text("英文目录") },
                    )
                    AssistChip(
                        onClick = { vm.updateSettings(vm.settings.copy(tocLanguage = 1)) },
                        label = { Text("简体中文目录") },
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowseContent(vm: WikiViewModel, data: BrowseData) {
    LazyColumn(Modifier.fillMaxSize()) {
        if (data.isRoot) {
            if (data.tocEntries.isEmpty()) {
                item { EmptyHint("目录页没有解析到链接，可切换目录语言或刷新") }
            } else {
                item {
                    Text("共 ${data.tocEntries.size} 个分类节点",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp))
                }
                items(data.tocEntries, key = { it.target }) { entry ->
                    TocRow(entry) {
                        if (entry.isCategory) vm.openCategory(entry.target.removePrefix("Category:"))
                        else vm.openPage(entry.target)
                    }
                }
            }
        } else {
            if (data.subCategories.isNotEmpty()) {
                item { GroupTitle("子分类 (${data.subCategories.size})") }
                items(data.subCategories, key = { "c:" + it.title }) { entry ->
                    CategoryRow(entry, isCategory = true) { vm.openCategory(entry.title) }
                }
            }
            if (data.pages.isNotEmpty()) {
                item { GroupTitle("分类内页面 (${data.pages.size})") }
                items(data.pages, key = { "p:" + it.title }) { entry ->
                    CategoryRow(entry, isCategory = false) { vm.openPage(entry.title) }
                }
            }
            if (data.subCategories.isEmpty() && data.pages.isEmpty()) {
                item { EmptyHint("这个分类下没有内容，试试返回上一级") }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun GroupTitle(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

@Composable
private fun TocRow(entry: TocEntry, onClick: () -> Unit) {
    ListItem(
        headlineContent = {
            Text(entry.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = if (entry.depth == 0) MaterialTheme.typography.titleSmall
                else MaterialTheme.typography.bodyMedium)
        },
        leadingContent = {
            Icon(
                if (entry.isCategory) Icons.Default.Folder else Icons.Default.Article,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (entry.isCategory) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (entry.count > 0) {
                    Text("${entry.count}", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null,
                    modifier = Modifier.size(18.dp))
            }
        },
        modifier = Modifier
            .padding(start = (entry.depth * 14).dp)
            .clickable(onClick = onClick),
    )
    HorizontalDivider(modifier = Modifier.padding(start = (entry.depth * 14 + 16).dp))
}

@Composable
private fun CategoryRow(entry: CategoryEntry, isCategory: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(entry.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        leadingContent = {
            Icon(
                if (isCategory) Icons.Default.Folder else Icons.Default.Article,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (isCategory) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
        modifier = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}

@Composable
private fun EmptyHint(text: String) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.AccountTree, contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
