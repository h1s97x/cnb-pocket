package dev.h1s97x.cnbpocket.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.h1s97x.cnbpocket.ui.theme.CnbMono
import java.net.URI

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class Code(val language: String?, val code: String) : MarkdownBlock
    data class Quote(val lines: List<String>) : MarkdownBlock
    data class Listing(val ordered: Boolean, val items: List<String>) : MarkdownBlock
    data class Table(val rows: List<String>) : MarkdownBlock
    data object Divider : MarkdownBlock
}

private const val MAX_MARKDOWN_CHARS = 60_000

/**
 * 只渲染文本，不执行 HTML、不加载图片：链接交给系统浏览器，
 * 图片以「图片：说明」的形式保留，避免 README 里的外链图片泄露访问行为。
 */
@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    baseUrl: String? = null,
) {
    val truncated = markdown.length > MAX_MARKDOWN_CHARS
    val blocks = remember(markdown, baseUrl) {
        parseMarkdown(if (truncated) markdown.take(MAX_MARKDOWN_CHARS) else markdown)
    }

    SelectionContainer(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            blocks.forEach { block -> MarkdownBlockView(block, baseUrl) }
            if (truncated) {
                Text(
                    "内容较长，只显示前 ${MAX_MARKDOWN_CHARS / 10000} 万字符。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MarkdownBlockView(block: MarkdownBlock, baseUrl: String?) {
    val linkStyle = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
    )
    val codeStyle = SpanStyle(
        fontFamily = CnbMono,
        background = MaterialTheme.colorScheme.surfaceContainerHigh,
    )

    when (block) {
        is MarkdownBlock.Heading -> Text(
            inlineText(block.text, baseUrl, linkStyle, codeStyle),
            style = when (block.level) {
                1 -> MaterialTheme.typography.headlineSmall
                2 -> MaterialTheme.typography.titleLarge
                3 -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleSmall
            },
            fontWeight = FontWeight.ExtraBold,
        )

        is MarkdownBlock.Paragraph -> Text(
            inlineText(block.text, baseUrl, linkStyle, codeStyle),
            style = MaterialTheme.typography.bodyLarge,
        )

        is MarkdownBlock.Code -> MonospaceBlock(
            text = buildString {
                block.language?.takeIf { it.isNotBlank() }?.let { append("// $it\n") }
                append(block.code)
            },
        )

        is MarkdownBlock.Quote -> Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(2.dp)),
            )
            Text(
                inlineText(block.lines.joinToString("\n"), baseUrl, linkStyle, codeStyle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        is MarkdownBlock.Listing -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            block.items.forEachIndexed { index, item ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (block.ordered) "${index + 1}." else "•",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        inlineText(item, baseUrl, linkStyle, codeStyle),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        is MarkdownBlock.Table -> MonospaceBlock(block.rows.joinToString("\n"))

        MarkdownBlock.Divider -> HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun MonospaceBlock(text: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = CnbMono,
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(12.dp),
        )
    }
}

fun parseMarkdown(source: String): List<MarkdownBlock> {
    val lines = source.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraph = StringBuilder()

    fun flushParagraph() {
        if (paragraph.isNotBlank()) blocks += MarkdownBlock.Paragraph(paragraph.toString().trim())
        paragraph.setLength(0)
    }

    var index = 0
    while (index < lines.size) {
        val trimmed = lines[index].trim()
        when {
            trimmed.startsWith("```") || trimmed.startsWith("~~~") -> {
                flushParagraph()
                val fence = trimmed.take(3)
                val language = trimmed.drop(3).trim().takeIf { it.isNotEmpty() }
                val code = StringBuilder()
                index++
                while (index < lines.size && !lines[index].trim().startsWith(fence)) {
                    code.append(lines[index]).append('\n')
                    index++
                }
                index++
                blocks += MarkdownBlock.Code(language, code.toString().trimEnd('\n'))
            }

            trimmed.isEmpty() -> {
                flushParagraph()
                index++
            }

            trimmed.startsWith("#") && trimmed.dropWhile { it == '#' }.startsWith(" ") -> {
                flushParagraph()
                val level = trimmed.takeWhile { it == '#' }.length.coerceAtMost(6)
                blocks += MarkdownBlock.Heading(level, trimmed.drop(level).trim())
                index++
            }

            trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                flushParagraph()
                blocks += MarkdownBlock.Divider
                index++
            }

            trimmed.startsWith(">") -> {
                flushParagraph()
                val quoted = mutableListOf<String>()
                while (index < lines.size && lines[index].trim().startsWith(">")) {
                    quoted += lines[index].trim().removePrefix(">").trim()
                    index++
                }
                blocks += MarkdownBlock.Quote(quoted)
            }

            listMarker(trimmed) != null -> {
                flushParagraph()
                val ordered = trimmed.first().isDigit()
                val items = mutableListOf<String>()
                while (index < lines.size) {
                    val marker = listMarker(lines[index].trim()) ?: break
                    items += lines[index].trim().drop(marker.length).trim()
                    index++
                }
                blocks += MarkdownBlock.Listing(ordered, items)
            }

            isTableRow(trimmed) && index + 1 < lines.size && isTableSeparator(lines[index + 1].trim()) -> {
                flushParagraph()
                val rows = mutableListOf(trimmed)
                index += 2
                while (index < lines.size && isTableRow(lines[index].trim())) {
                    rows += lines[index].trim()
                    index++
                }
                blocks += MarkdownBlock.Table(rows)
            }

            else -> {
                if (paragraph.isNotEmpty()) paragraph.append('\n')
                paragraph.append(trimmed)
                index++
            }
        }
    }
    flushParagraph()
    return blocks
}

private fun listMarker(line: String): String? = when {
    line.startsWith("- ") || line.startsWith("* ") || line.startsWith("+ ") -> line.take(2)
    line.firstOrNull()?.isDigit() == true -> {
        val digits = line.takeWhile { it.isDigit() }
        val next = line.getOrNull(digits.length)
        if (next == '.' || next == ')') "$digits$next " else null
    }
    else -> null
}

private fun isTableRow(line: String): Boolean = line.startsWith("|") && line.count { it == '|' } >= 2

private fun isTableSeparator(line: String): Boolean =
    line.startsWith("|") && line.contains('-') && line.all { it == '|' || it == '-' || it == ':' || it == ' ' }

/** 只放行 http/https：javascript、file、content、intent 一律当成纯文本。 */
fun resolveMarkdownLink(raw: String, baseUrl: String?): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed.startsWith("#")) return null
    val lower = trimmed.lowercase()
    val absolute = when {
        lower.startsWith("http://") || lower.startsWith("https://") -> trimmed
        trimmed.startsWith("//") || baseUrl == null -> return null
        else -> runCatching { URI(baseUrl).resolve(trimmed).toString() }.getOrNull() ?: return null
    }
    return absolute.takeIf { it.startsWith("http://") || it.startsWith("https://") }
}

private fun inlineText(
    text: String,
    baseUrl: String?,
    linkStyle: SpanStyle,
    codeStyle: SpanStyle,
): AnnotatedString = buildAnnotatedString {
    var index = 0

    fun appendLink(label: String, raw: String) {
        val url = resolveMarkdownLink(raw, baseUrl)
        if (url == null) {
            append(label)
        } else {
            withLink(LinkAnnotation.Url(url, TextLinkStyles(style = linkStyle))) { append(label) }
        }
    }

    while (index < text.length) {
        when {
            text[index] == '`' -> {
                val end = text.indexOf('`', index + 1)
                if (end < 0) {
                    append(text.substring(index))
                    index = text.length
                } else {
                    withStyle(codeStyle) { append(text.substring(index + 1, end)) }
                    index = end + 1
                }
            }

            text.startsWith("**", index) -> {
                val end = text.indexOf("**", index + 2)
                if (end < 0) {
                    append(text.substring(index))
                    index = text.length
                } else {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.substring(index + 2, end)) }
                    index = end + 2
                }
            }

            text[index] == '*' -> {
                val end = text.indexOf('*', index + 1)
                if (end < 0) {
                    append(text.substring(index))
                    index = text.length
                } else {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(text.substring(index + 1, end)) }
                    index = end + 1
                }
            }

            text[index] == '!' && text.startsWith("![", index) -> {
                val parsed = readLink(text, index + 1)
                if (parsed == null) {
                    append(text[index])
                    index++
                } else {
                    appendLink("图片：${parsed.label}", parsed.url)
                    index = parsed.next
                }
            }

            text[index] == '[' -> {
                val parsed = readLink(text, index)
                if (parsed == null) {
                    append(text[index])
                    index++
                } else {
                    appendLink(parsed.label, parsed.url)
                    index = parsed.next
                }
            }

            text[index] == '<' -> {
                val end = text.indexOf('>', index + 1)
                val candidate = if (end < 0) null else text.substring(index + 1, end)
                if (candidate == null || resolveMarkdownLink(candidate, baseUrl) == null) {
                    append(text[index])
                    index++
                } else {
                    appendLink(candidate, candidate)
                    index = end + 1
                }
            }

            text.startsWith("http://", index) || text.startsWith("https://", index) -> {
                val end = text.indexOfAny(charArrayOf(' ', '\n', ')', ']', '>', '"', '\''), index)
                    .let { if (it < 0) text.length else it }
                val raw = text.substring(index, end)
                appendLink(raw, raw)
                index = end
            }

            else -> {
                append(text[index])
                index++
            }
        }
    }
}

private data class InlineLink(val label: String, val url: String, val next: Int)

/** 从 `[` 开始读 `[label](url)`，结构不完整时返回 null。 */
private fun readLink(text: String, start: Int): InlineLink? {
    if (text.getOrNull(start) != '[') return null
    val labelEnd = text.indexOf(']', start + 1)
    if (labelEnd < 0 || text.getOrNull(labelEnd + 1) != '(') return null
    val urlEnd = text.indexOf(')', labelEnd + 2)
    if (urlEnd < 0) return null
    return InlineLink(
        label = text.substring(start + 1, labelEnd),
        url = text.substring(labelEnd + 2, urlEnd),
        next = urlEnd + 1,
    )
}
