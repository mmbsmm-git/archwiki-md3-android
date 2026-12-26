package dev.yuanbao.archwiki.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/**
 * Converts MediaWiki-parsed HTML into plain Markdown.
 *
 * The app renders the resulting Markdown with native Compose components, so no
 * WebView and no ArchWiki CSS are involved. Keeping the intermediate format as
 * Markdown also makes the article body easy to copy, cache or diff later.
 */
object HtmlToMarkdown {
    const val PAGE_SCHEME = "archwiki://page/"

    fun convert(html: String, codeLanguageLabel: Boolean = true): String {
        val doc = Jsoup.parseBodyFragment(html, WikiApi.SITE)
        doc.select(
            "script,style,.mw-editsection,.navbox,.mw-toc,.toc,#toc,.printfooter," +
                ".mw-jump-link,sup.reference,.mw-empty-elt,.hatnote,.mw-headline-anchor," +
                ".mw-cite-backlink,.archwiki-template-meta-related-articles-start," +
                ".archwiki-template-meta-related-articles-end"
        ).remove()
        val root = doc.selectFirst(".mw-parser-output") ?: doc.body()
        val out = StringBuilder()
        root.childNodes().forEach { renderBlock(it, out, 0, codeLanguageLabel) }
        return out.toString()
            .replace(Regex("[ \\t]+\\n"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun renderBlock(node: Node, out: StringBuilder, depth: Int, langLabel: Boolean) {
        when (node) {
            is TextNode -> {
                val text = node.wholeText.replace(Regex("\\s+"), " ")
                if (text.isNotBlank() || (text == " " && out.isNotEmpty() &&
                        !out.endsWith("\n") && !out.endsWith(" "))
                ) out.append(escape(text))
            }

            is Element -> when (val tag = node.tagName().lowercase()) {
                "h1", "h2", "h3", "h4", "h5", "h6" -> {
                    val title = inlineChildren(node).trim().removeSuffix("[edit]").trim()
                    if (title.isNotEmpty()) {
                        out.append("\n").append("#".repeat(tag[1] - '0')).append(' ').append(title).append("\n\n")
                    }
                }

                "p" -> {
                    val text = inlineChildren(node).trim()
                    if (text.isNotEmpty()) out.append("\n").append(text).append("\n\n")
                }

                "pre" -> {
                    val codeEl = node.selectFirst("code")
                    val code = (codeEl?.wholeText() ?: node.wholeText()).trim('\n')
                    val lang = if (langLabel) guessLanguage(node, codeEl) else ""
                    if (code.isNotBlank()) out.append("\n```").append(lang).append('\n').append(code).append("\n```\n\n")
                }

                "ul", "ol" -> {
                    out.append("\n")
                    var index = 1
                    node.children().filter { it.tagName() == "li" }.forEach { li ->
                        val marker = if (tag == "ol") "${index++}. " else "- "
                        val line = StringBuilder()
                        li.childNodes().forEach { child ->
                            if (!(child is Element && (child.tagName() == "ul" || child.tagName() == "ol"))) {
                                line.append(inline(child))
                            }
                        }
                        out.append("  ".repeat(depth)).append(marker).append(line.toString().trim()).append("\n")
                        li.children().filter { it.tagName() == "ul" || it.tagName() == "ol" }
                            .forEach { renderBlock(it, out, depth + 1, langLabel) }
                    }
                    out.append("\n")
                }

                "table" -> renderTable(node, out)

                "blockquote" -> {
                    val text = inlineChildren(node).trim()
                    if (text.isNotEmpty()) out.append("\n> ").append(text.replace("\n", "\n> ")).append("\n\n")
                }

                "hr" -> out.append("\n---\n\n")

                else -> {
                    if (node.hasClass("archwiki-template-box") || node.hasClass("archwiki-template-message")) {
                        renderAdmonition(node, out)
                    } else if (node.isBlock) {
                        node.childNodes().forEach { renderBlock(it, out, depth, langLabel) }
                    } else {
                        out.append(inline(node))
                    }
                }
            }
        }
    }

    private fun guessLanguage(pre: Element, code: Element?): String {
        val raw = ((code?.className() ?: "") + " " + pre.className()).lowercase()
        return listOf("bash", "shell", "sh", "python", "json", "yaml", "ini", "conf", "c", "cpp",
            "rust", "go", "java", "kotlin", "xml", "html", "css", "sql", "text", "console")
            .firstOrNull { raw.contains(it) } ?: ""
    }

    private fun renderAdmonition(node: Element, out: StringBuilder) {
        val heading = node.selectFirst(".archwiki-template-box-title")?.text().orEmpty().uppercase()
        val kind = when {
            "WARNING" in heading || "CAUTION" in heading -> "WARNING"
            "TIP" in heading -> "TIP"
            "NOTE" in heading -> "NOTE"
            else -> "NOTE"
        }
        node.select(".archwiki-template-box-title").remove()
        val body = inlineChildren(node).trim()
        out.append("\n> [!").append(kind).append("]\n")
        body.split("\n").forEach { out.append("> ").append(it.trim()).append('\n') }
        out.append("\n")
    }

    private fun renderTable(node: Element, out: StringBuilder) {
        val rows = node.select("tr")
        if (rows.isEmpty()) return
        var headerWritten = false
        out.append("\n")
        rows.forEach { row ->
            val cells = row.select("th,td")
            if (cells.isEmpty()) return@forEach
            val line = cells.joinToString(" | ") { inlineChildren(it).trim().replace("|", "\\|") }
            out.append("| ").append(line).append(" |\n")
            if (!headerWritten) {
                out.append("| ").append(List(cells.size) { "---" }.joinToString(" | ")).append(" |\n")
                headerWritten = true
            }
        }
        out.append("\n")
    }

    private fun inlineChildren(element: Element): String =
        element.childNodes().joinToString("") { inline(it) }

    private fun inline(node: Node): String = when (node) {
        is TextNode -> escape(node.wholeText.replace(Regex("\\s+"), " "))

        is Element -> when (node.tagName().lowercase()) {
            "br" -> "  \n"
            "code", "kbd", "samp", "tt" -> "`${node.text().trim()}`"
            "b", "strong" -> "**${inlineChildren(node).trim()}**"
            "i", "em", "var" -> "*${inlineChildren(node).trim()}*"
            "del", "s", "strike" -> "~~${inlineChildren(node).trim()}~~"
            "a" -> link(node)
            "img" -> {
                val src = node.attr("abs:src")
                val alt = node.attr("alt").ifBlank { "图片" }
                if (src.isBlank()) escape(alt) else "[🖼 $alt]($src)"
            }
            "span" -> if (node.hasClass("searchmatch")) "**${inlineChildren(node).trim()}**" else inlineChildren(node)
            "sup", "sub", "small", "abbr", "font" -> inlineChildren(node)
            else -> inlineChildren(node)
        }

        else -> ""
    }

    private fun link(node: Element): String {
        val href = node.attr("href")
        val label = inlineChildren(node).trim().ifBlank { node.text().trim() }.ifBlank { "链接" }
        return when {
            href.isBlank() || href.startsWith("#") -> label
            href.startsWith("/title/") -> {
                val raw = href.removePrefix("/title/").substringBefore("#")
                val title = java.net.URLDecoder.decode(raw, "UTF-8").replace(' ', '_')
                "[$label]($PAGE_SCHEME$title)"
            }
            href.startsWith("http://") || href.startsWith("https://") -> "[$label]($href)"
            href.startsWith("//") -> "[$label](https:$href)"
            else -> label
        }
    }

    private fun escape(text: String): String = text
        .replace("\\", "\\\\")
        .replace("`", "\\`")
        .replace("*", "\\*")
        .replace("_", "\\_")
        .replace("[", "\\[")
        .replace("]", "\\]")
        .replace("|", "\\|")
        .replace(">", "\\>")
}
