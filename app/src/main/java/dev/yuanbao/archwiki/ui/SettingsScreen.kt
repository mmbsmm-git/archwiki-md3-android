package dev.yuanbao.archwiki.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.yuanbao.archwiki.ui.theme.MONET_STYLES
import dev.yuanbao.archwiki.ui.theme.SEED_PRESETS
import dev.yuanbao.archwiki.ui.theme.parseSeed

@Composable
fun SettingsScreen(vm: WikiViewModel) {
    val s = vm.settings
    var hexInput by remember(s.seedHex) { mutableStateOf(s.seedHex) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            SettingsGroup("主题与外观") {
                SettingSwitch(
                    "跟随系统动态取色", "Android 12+ 使用壁纸配色（Material You）",
                    s.dynamicColor, { vm.updateSettings(s.copy(dynamicColor = it)) },
                )
                Text("Monet 风格预设（ColorBlendr 10 种）", style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp))
                MonetStyleRow(s.paletteStyleIndex) { vm.updateSettings(s.copy(paletteStyleIndex = it)) }
                Text("种子色", style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    items(SEED_PRESETS) { (hex, name) ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(parseSeed(hex))
                                .border(
                                    width = if (s.seedHex.equals(hex, true)) 3.dp else 1.dp,
                                    color = if (s.seedHex.equals(hex, true)) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    hexInput = hex
                                    vm.updateSettings(s.copy(seedHex = hex))
                                },
                        )
                    }
                }
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { hexInput = it },
                        label = { Text("自定义 HEX") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.size(8.dp))
                    TextButton(onClick = {
                        val hex = hexInput.trim().let { if (it.startsWith("#")) it else "#$it" }
                        if (Regex("^#[0-9a-fA-F]{6}$").matches(hex)) {
                            vm.updateSettings(s.copy(seedHex = hex))
                        } else {
                            vm.notify("请输入 6 位十六进制色值，例如 #1793D1")
                        }
                    }) { Text("应用") }
                }
                SettingChoice("深色模式", "选择浅色、深色或跟随系统", listOf("跟随系统", "浅色", "深色"),
                    s.darkMode) { vm.updateSettings(s.copy(darkMode = it)) }
                SettingSwitch("纯黑深色", "AMOLED 纯黑背景", s.amoled,
                    { vm.updateSettings(s.copy(amoled = it)) })
                SettingChoice("对比度", "标准 / 中 / 高", listOf("标准", "中", "高"),
                    when (s.contrast) { 0.5 -> 1; 1.0 -> 2; else -> 0 }) {
                    vm.updateSettings(s.copy(contrast = when (it) { 1 -> 0.5; 2 -> 1.0; else -> 0.0 }))
                }
                SettingChoice("圆角幅度", "影响卡片、按钮与输入框", listOf("小", "标准", "大", "超大"),
                    s.corner) { vm.updateSettings(s.copy(corner = it)) }
            }
        }
        item {
            SettingsGroup("阅读体验") {
                SettingSlider("正文字号", "${s.fontSize.toInt()} sp", s.fontSize, 12f..22f,
                    { vm.updateSettings(s.copy(fontSize = it)) })
                SettingSlider("行距", String.format("%.1f ×", s.lineHeight), s.lineHeight, 1.2f..2.0f,
                    { vm.updateSettings(s.copy(lineHeight = it)) })
                SettingChoice("正文字体", "应用于文章正文", listOf("系统", "等宽", "衬线"),
                    s.fontFamily) { vm.updateSettings(s.copy(fontFamily = it)) }
                SettingChoice("阅读宽度", "紧凑或舒适的左右留白", listOf("紧凑", "舒适"),
                    s.readingWidth) { vm.updateSettings(s.copy(readingWidth = it)) }
                SettingSwitch("目录悬浮按钮", "文章页右下角快速打开章节目录", s.showTocFab,
                    { vm.updateSettings(s.copy(showTocFab = it)) })
                SettingSwitch("代码块语言标签", "在围栏代码块标注推断出的语言", s.codeLanguageLabel,
                    { vm.updateSettings(s.copy(codeLanguageLabel = it)) })
            }
        }
        item {
            SettingsGroup("搜索与数据") {
                SettingChoice("每页结果数", "全文搜索返回条目上限", listOf("10", "20", "30", "50"),
                    when (s.searchLimit) { 10 -> 0; 20 -> 1; 50 -> 3; else -> 2 }) {
                    vm.updateSettings(s.copy(searchLimit = when (it) { 0 -> 10; 1 -> 20; 3 -> 50; else -> 30 }))
                }
                SettingSwitch("简体中文优先", "把 _(简体中文) 页面排在结果前面", s.preferChinese,
                    { vm.updateSettings(s.copy(preferChinese = it)) })
                SettingSwitch("保存搜索历史", "记录最近 20 次搜索词", s.saveSearchHistory,
                    { vm.updateSettings(s.copy(saveSearchHistory = it)) })
                SettingAction("清空搜索历史", "当前 ${vm.searchHistory.size} 条") { vm.clearSearchHistory() }
                SettingSwitch("仅 Wi-Fi 加载", "移动网络下不发起请求（缓存仍可看）", s.wifiOnly,
                    { vm.updateSettings(s.copy(wifiOnly = it)) })
                SettingSwitch("缓存最近阅读", "断网或仅 Wi-Fi 时显示上次内容", s.cacheRecent,
                    { vm.updateSettings(s.copy(cacheRecent = it)) })
                SettingAction("清除离线缓存", "当前约 ${vm.cacheSize() / 1024} KB") { vm.clearCache() }
                SettingChoice("默认起始页", "启动与返回键的落脚页", listOf("简介", "搜索", "收藏", "目录"),
                    s.startPage) { vm.updateSettings(s.copy(startPage = it)) }
                SettingChoice("Wiki 目录语言", "官方 Table of contents 分类树",
                    listOf("英文", "简体中文"), s.tocLanguage) {
                    vm.updateSettings(s.copy(tocLanguage = it))
                }
                SettingSwitch("显示更新时间", "文章底部展示页面最后修订日期", s.showUpdatedTime,
                    { vm.updateSettings(s.copy(showUpdatedTime = it)) })
                SettingSwitch("主页快捷入口", "显示常用页面芯片", s.showQuickLinks,
                    { vm.updateSettings(s.copy(showQuickLinks = it)) })
                SettingSwitch("外链确认", "开启后点击外链只提示、不跳转", s.externalLinkConfirm,
                    { vm.updateSettings(s.copy(externalLinkConfirm = it)) })
                SettingAction("清空阅读历史", "当前 ${vm.history.size} 条") { vm.clearHistory() }
            }
        }
        item {
            SettingsGroup("关于") {
                ListItem(headlineContent = { Text("版本") }, supportingContent = { Text("0.2.0 · M3 Expressive") })
                ListItem(headlineContent = { Text("工具链") },
                    supportingContent = { Text("AGP 9.1.1 · Kotlin 2.4.21 · Compose 1.13.1 · Material3 1.5.0") })
                ListItem(headlineContent = { Text("数据来源") },
                    supportingContent = { Text("wiki.archlinux.org MediaWiki API（GFDL）") })
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle, style = MaterialTheme.typography.bodySmall) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
        modifier = Modifier.clickable { onChange(!checked) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingChoice(
    title: String,
    subtitle: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(subtitle, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { i, label ->
                FilterChip(selected = selected == i, onClick = { onSelect(i) }, label = { Text(label) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonetStyleRow(selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        MONET_STYLES.forEachIndexed { i, style ->
            FilterChip(selected = selected == i, onClick = { onSelect(i) },
                label = { Text("${style.label} · ${style.colorBlendrName}") })
        }
    }
}

@Composable
private fun SettingSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(valueText, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range,
            modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SettingAction(title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle, style = MaterialTheme.typography.bodySmall) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
