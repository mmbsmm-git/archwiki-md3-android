package dev.yuanbao.archwiki.data

/** One row of the official "Table of contents" classification tree. */
data class TocEntry(
    val label: String,
    val count: Int,
    val depth: Int,
    val target: String,
    val isCategory: Boolean,
)

/** One member of a Category: page (either a subcategory or an article). */
data class CategoryEntry(
    val title: String,
    val isCategory: Boolean,
)

/** What the browse tab renders at a given point in the navigation path. */
data class BrowseData(
    val tocEntries: List<TocEntry> = emptyList(),
    val subCategories: List<CategoryEntry> = emptyList(),
    val pages: List<CategoryEntry> = emptyList(),
    val isRoot: Boolean = true,
)
