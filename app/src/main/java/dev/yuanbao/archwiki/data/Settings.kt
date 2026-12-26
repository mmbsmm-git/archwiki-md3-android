package dev.yuanbao.archwiki.data

/** All user-tunable options. Persisted by [Store]. */
data class Settings(
    // 主题与外观
    val dynamicColor: Boolean = true,
    val paletteStyleIndex: Int = 0,
    val seedHex: String = "#1793D1",
    val darkMode: Int = 0, // 0 跟随系统 / 1 浅色 / 2 深色
    val amoled: Boolean = false,
    val contrast: Double = 0.0, // 0 标准 / 0.5 中 / 1.0 高
    val corner: Int = 1, // 0 小 / 1 标准 / 2 大 / 3 超大
    // 阅读体验
    val fontSize: Float = 16f,
    val lineHeight: Float = 1.5f,
    val fontFamily: Int = 0, // 0 系统 / 1 等宽 / 2 衬线
    val readingWidth: Int = 1, // 0 紧凑 / 1 舒适
    val showTocFab: Boolean = true,
    val codeLanguageLabel: Boolean = true,
    // 搜索与数据
    val searchLimit: Int = 30,
    val preferChinese: Boolean = true,
    val saveSearchHistory: Boolean = true,
    val wifiOnly: Boolean = false,
    val cacheRecent: Boolean = true,
    val startPage: Int = 0, // 0 简介 / 1 搜索 / 2 收藏 / 3 目录
    val tocLanguage: Int = 0, // 0 英文目录 / 1 简体中文目录
    val showUpdatedTime: Boolean = true,
    val showQuickLinks: Boolean = true,
    val externalLinkConfirm: Boolean = false,
)
