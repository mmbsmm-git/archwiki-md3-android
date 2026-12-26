package dev.yuanbao.archwiki.data

/** One renderable chunk of an article, aligned with a table-of-contents entry. */
data class ArticleBlock(
    val title: String,
    val level: Int,
    val markdown: String,
)

object ArticleBlocks {
    private val heading = Regex("^(#{1,6})\\s+(.+)$")

    /** Split Markdown on headings so the article can be lazily rendered and jumped to. */
    fun split(markdown: String): List<ArticleBlock> {
        val blocks = mutableListOf<ArticleBlock>()
        var currentTitle = "概述"
        var currentLevel = 1
        val current = StringBuilder()

        fun flush() {
            val text = current.toString().trim()
            if (text.isNotEmpty()) blocks.add(ArticleBlock(currentTitle, currentLevel, text))
            current.setLength(0)
        }

        var inFence = false
        for (line in markdown.lines()) {
            if (line.trimStart().startsWith("```")) inFence = !inFence
            val match = if (inFence) null else heading.find(line.trimEnd())
            if (match != null) {
                flush()
                currentLevel = match.groupValues[1].length
                currentTitle = match.groupValues[2].trim()
            }
            current.appendLine(line)
        }
        flush()
        return blocks.ifEmpty { listOf(ArticleBlock("概述", 1, markdown)) }
    }
}
