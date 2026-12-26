package dev.yuanbao.archwiki.ui

import android.content.ClipData
import android.content.Context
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownTypography
import dev.yuanbao.archwiki.data.ArticleBlocks
import dev.yuanbao.archwiki.data.WikiApi
import dev.yuanbao.archwiki.data.WikiPage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleScreen(vm: WikiViewModel, title: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var showToc by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }
    val settings = vm.settings

    when (val state = vm.articleState) {
        UiState.Idle, UiState.Loading -> LoadingBox("正在获取最新页面…")
        is UiState.Fail -> ErrorBox(state.message) { vm.refresh() }
        is UiState.Ok -> {
            val page: WikiPage = state.value
            val blocks = remember(page.markdown) { ArticleBlocks.split(page.markdown) }
            val family = when (settings.fontFamily) {
                1 -> FontFamily.Monospace
                2 -> FontFamily.Serif
                else -> FontFamily.Default
            }
            val body = TextStyle(
                fontSize = settings.fontSize.sp,
                lineHeight = (settings.fontSize * settings.lineHeight).sp,
                fontFamily = family,
            )
            val typography = markdownTypography(
                text = body,
                paragraph = body,
                ordered = body,
                bullet = body,
                list = body,
                link = body.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline),
                code = body.copy(fontFamily = FontFamily.Monospace, fontSize = (settings.fontSize - 2).sp),
                inlineCode = body.copy(fontFamily = FontFamily.Monospace),
                quote = body.copy(fontStyle = FontStyle.Italic),
                table = body,
            )
            val horizontal = if (settings.readingWidth == 0) 8.dp else 16.dp

            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    ArticleActions(
                        page = page,
                        bookmarked = vm.isBookmarked(page.title),
                        onBookmark = { vm.toggleBookmark(page.title) },
                        onCopy = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("ArchWiki Markdown", page.markdown))
                            vm.notify("已复制全文 Markdown")
                        },
                        onShare = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${WikiApi.SITE}/title/${page.title}")
                            }
                            runCatching { context.startActivity(Intent.createChooser(send, "分享条目")) }
                        },
                        onOpenSite = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW,
                                    Uri.parse("${WikiApi.SITE}/title/${page.title}")))
                            }
                        },
                        onToc = { showToc = true },
                        categoryCount = page.categories.size,
                        onCategories = { showCategories = true },
                    )
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().padding(horizontal = horizontal),
                    ) {
                        itemsIndexed(blocks, key = { i, _ -> i }) { _, block ->
                            Markdown(content = block.markdown, typography = typography,
                                modifier = Modifier.fillMaxWidth())
                        }
                        item {
                            Column(Modifier.padding(vertical = 24.dp)) {
                                if (settings.showUpdatedTime && page.updated.isNotEmpty()) {
                                    Text("最后修订：${page.updated}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    if (vm.fromCache) "当前为本地缓存，联网后自动刷新" else "实时来自 wiki.archlinux.org · 共 ${blocks.size} 个章节",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(48.dp))
                            }
                        }
                    }
                }
                if (settings.showTocFab) {
                    FloatingActionButton(
                        onClick = { showToc = true },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    ) {
                        Icon(Icons.Default.List, contentDescription = "目录")
                    }
                }
            }

            if (showCategories) {
                ModalBottomSheet(onDismissRequest = { showCategories = false }) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text("所属分类", style = MaterialTheme.typography.titleLarge)
                        Text("点击可在 Wiki 目录中浏览该分类",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        if (page.categories.isEmpty()) {
                            Text("这个页面没有登记分类", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            LazyColumn(Modifier.fillMaxWidth()) {
                                itemsIndexed(page.categories) { _, category ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp)
                                            .clickable {
                                                showCategories = false
                                                vm.browseFromArticle(category)
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.size(12.dp))
                                        Text(category.replace('_', ' '),
                                            style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }

            if (showToc) {
                ModalBottomSheet(onDismissRequest = { showToc = false }) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text("目录", style = MaterialTheme.typography.titleLarge)
                        Text("${blocks.size} 个章节 · 点击跳转",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(Modifier.fillMaxWidth()) {
                            itemsIndexed(blocks) { index, block ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = ((block.level - 1) * 16).dp, top = 8.dp, bottom = 8.dp)
                                        .clickable {
                                            scope.launch {
                                                showToc = false
                                                listState.animateScrollToItem(index)
                                            }
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(block.title, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArticleActions(
    page: WikiPage,
    bookmarked: Boolean,
    onBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onOpenSite: () -> Unit,
    onToc: () -> Unit,
    categoryCount: Int,
    onCategories: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AssistChip(onClick = onToc, label = { Text("章节目录") }, leadingIcon = {
            Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(18.dp))
        })
        AssistChip(onClick = onCategories, label = { Text("所属分类 ($categoryCount)") }, leadingIcon = {
            Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
        })
        AssistChip(onClick = onBookmark, label = { Text(if (bookmarked) "已收藏" else "收藏") }, leadingIcon = {
            Icon(if (bookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                contentDescription = null, modifier = Modifier.size(18.dp))
        })
        AssistChip(onClick = onCopy, label = { Text("复制 MD") }, leadingIcon = {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
        })
        AssistChip(onClick = onShare, label = { Text("分享") }, leadingIcon = {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        })
        AssistChip(onClick = onOpenSite, label = { Text("官网") }, leadingIcon = {
            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
        })
    }
}
