package dev.h1s97x.cnbpocket.ui.components

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.h1s97x.cnbpocket.data.model.RepoFile
import dev.h1s97x.cnbpocket.ui.theme.CnbMono
import java.net.URI
import kotlinx.coroutines.launch

fun repositoryFileBaseUrl(webBase: String, repoPath: String, ref: String?, path: String): String {
    val repo = repoPath.split('/').joinToString("/") { Uri.encode(it) }
    val file = path.split('/').joinToString("/") { Uri.encode(it) }
    return "${webBase.trimEnd('/')}/$repo/-/git/raw/${Uri.encode(ref ?: "HEAD")}/$file"
}

@Composable
fun ReadmeContent(
    file: RepoFile,
    baseUrl: String? = null,
    documentPath: String? = null,
    onOpenRepoPath: ((String, Boolean) -> Unit)? = null,
    showToc: Boolean = false,
) {
    when {
        file.text == null -> Text(
            file.unsupportedReason ?: "这个 README 暂时无法预览。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        file.text.isEmpty() -> Text("README 是空文件。", style = MaterialTheme.typography.bodyMedium)
        file.path.endsWith(".md", ignoreCase = true) || file.path.endsWith(".markdown", ignoreCase = true) ->
            MarkdownContent(
                markdown = file.text,
                baseUrl = baseUrl,
                documentPath = documentPath,
                onOpenRepoPath = onOpenRepoPath,
                showToc = showToc,
            )
        else -> SelectionContainer {
            Text(file.text, style = MaterialTheme.typography.bodyMedium, fontFamily = CnbMono)
        }
    }
    if (file.truncated) {
        Text("文件较大，只显示开头部分。", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class Code(val language: String?, val code: String) : MarkdownBlock
    data class Quote(val lines: List<String>) : MarkdownBlock
    data class Listing(val ordered: Boolean, val items: List<String>) : MarkdownBlock
    data class Table(val rows: List<String>) : MarkdownBlock
    data object Divider : MarkdownBlock
}

data class MarkdownHeading(
    val blockIndex: Int,
    val level: Int,
    val text: String,
    val anchor: String,
)

data class RenderedMarkdown(
    val blocks: List<MarkdownBlock>,
    val truncated: Boolean,
)

data class RepoMarkdownTarget(
    val path: String,
    val isDirectory: Boolean,
)

private const val MAX_MARKDOWN_CHARS = 60_000
private val URI_SCHEME = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

fun renderMarkdownBlocks(markdown: String): RenderedMarkdown {
    val truncated = markdown.length > MAX_MARKDOWN_CHARS
    val source = if (truncated) markdown.take(MAX_MARKDOWN_CHARS) else markdown
    return RenderedMarkdown(parseMarkdown(source), truncated)
}

fun markdownHeadings(blocks: List<MarkdownBlock>): List<MarkdownHeading> {
    val counts = mutableMapOf<String, Int>()
    return blocks.mapIndexedNotNull { index, block ->
        if (block !is MarkdownBlock.Heading) return@mapIndexedNotNull null
        val base = markdownAnchorSlug(block.text)
        val seen = counts.getOrDefault(base, 0)
        counts[base] = seen + 1
        MarkdownHeading(
            blockIndex = index,
            level = block.level,
            text = block.text,
            anchor = if (seen == 0) base else "$base-$seen",
        )
    }
}

fun markdownAnchorSlug(text: String): String {
    val plain = stripInlineMarkdown(text).lowercase()
    val slug = buildString {
        var pendingDash = false
        plain.forEach { char ->
            when {
                char.isLetterOrDigit() -> {
                    if (pendingDash && isNotEmpty()) append('-')
                    pendingDash = false
                    append(char)
                }
                char.isWhitespace() || char == '-' || char == '_' -> pendingDash = true
            }
        }
    }
    return slug.ifEmpty { "section" }
}

fun resolveMarkdownHeading(fragment: String, headings: List<MarkdownHeading>): MarkdownHeading? {
    val decoded = runCatching { Uri.decode(fragment) }.getOrDefault(fragment).trim().lowercase()
    if (decoded.isEmpty()) return null
    return headings.firstOrNull { it.anchor == decoded || it.anchor == markdownAnchorSlug(decoded) }
        ?: headings.firstOrNull { stripInlineMarkdown(it.text).trim().lowercase() == decoded }
}

private fun stripInlineMarkdown(text: String): String {
    var value = text
    value = Regex("!\\[([^]]*)]\\([^)]*\\)").replace(value, "$1")
    value = Regex("\\[([^]]*)]\\([^)]*\\)").replace(value, "$1")
    value = value.replace("`", "").replace("*", "").replace("~", "")
    return value
}

/**
 * 把 Markdown 里的相对路径解析成仓库内路径；只接受仓库内相对路径或根路径，
 * 协议链接、锚点和越过仓库根的路径返回 null。
 */
fun resolveRepoMarkdownTarget(raw: String, documentPath: String): RepoMarkdownTarget? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) return null
    if (URI_SCHEME.containsMatchIn(trimmed)) return null
    val beforeFragment = trimmed.substringBefore('#')
    val pathPart = beforeFragment.substringBefore('?')
    val decoded = runCatching { Uri.decode(pathPart) }.getOrNull() ?: return null
    if (decoded.isBlank() || decoded.contains('\u0000')) return null
    val normalized = decoded.replace('\\', '/')
    val rootBased = normalized.startsWith("/")
    val directoryHint = normalized.endsWith("/") || normalized == "." || normalized == ".."
    val segments = mutableListOf<String>()
    if (!rootBased) {
        segments += documentPath.split('/').dropLast(1).filter { it.isNotEmpty() }
    }
    for (part in normalized.split('/')) {
        when (part) {
            "", "." -> continue
            ".." -> {
                if (segments.isEmpty()) return null
                segments.removeAt(segments.lastIndex)
            }
            else -> segments += part
        }
    }
    val path = segments.joinToString("/")
    if (path.isEmpty()) {
        return if (directoryHint || normalized == "/") RepoMarkdownTarget("", isDirectory = true) else null
    }
    return RepoMarkdownTarget(path, isDirectory = directoryHint)
}

@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    baseUrl: String? = null,
    documentPath: String? = null,
    onOpenRepoPath: ((String, Boolean) -> Unit)? = null,
    showToc: Boolean = false,
) {
    val rendered = remember(markdown) { renderMarkdownBlocks(markdown) }
    val blocks = rendered.blocks
    val headings = remember(blocks) { markdownHeadings(blocks) }
    val requesters = remember(blocks) {
        blocks.map { block -> if (block is MarkdownBlock.Heading) BringIntoViewRequester() else null }
    }
    val scope = rememberCoroutineScope()
    var tocOpen by remember { mutableStateOf(false) }
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val onAnchorClick: (String) -> Unit = { fragment ->
        resolveMarkdownHeading(fragment, headings)?.let { heading ->
            requesters[heading.blockIndex]?.let { requester ->
                scope.launch { requester.bringIntoView() }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showToc && headings.isNotEmpty()) {
            MarkdownTocButton(headings.size) { tocOpen = true }
        }
        SelectionContainer(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                blocks.forEachIndexed { index, block ->
                    val requester = requesters[index]
                    val blockModifier = if (requester != null) {
                        Modifier.bringIntoViewRequester(requester)
                    } else {
                        Modifier
                    }
                    Box(blockModifier) {
                        MarkdownBlockView(
                            block = block,
                            baseUrl = baseUrl,
                            documentPath = documentPath,
                            onOpenRepoPath = onOpenRepoPath,
                            onAnchorClick = onAnchorClick,
                            highlightQuery = null,
                            highlightColor = highlightColor,
                        )
                    }
                }
                if (rendered.truncated) {
                    Text(
                        "内容较长，只显示前 ${MAX_MARKDOWN_CHARS / 10000} 万字符。",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    if (tocOpen) {
        MarkdownTocDialog(
            headings = headings,
            onDismiss = { tocOpen = false },
            onSelect = { heading ->
                tocOpen = false
                requesters[heading.blockIndex]?.let { requester ->
                    scope.launch { requester.bringIntoView() }
                }
            },
        )
    }
}

@Composable
fun LazyMarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    baseUrl: String? = null,
    documentPath: String? = null,
    onOpenRepoPath: ((String, Boolean) -> Unit)? = null,
    showToc: Boolean = false,
    highlightQuery: String? = null,
    focusBlock: Int? = null,
    focusToken: Int = 0,
    fileTruncated: Boolean = false,
) {
    val rendered = remember(markdown) { renderMarkdownBlocks(markdown) }
    val blocks = rendered.blocks
    val headings = remember(blocks) { markdownHeadings(blocks) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var tocOpen by remember { mutableStateOf(false) }
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val onAnchorClick: (String) -> Unit = { fragment ->
        resolveMarkdownHeading(fragment, headings)?.let { heading ->
            scope.launch { listState.scrollToItem(heading.blockIndex) }
        }
    }
    LaunchedEffect(focusToken) {
        val target = focusBlock
        if (target != null && target in blocks.indices) {
            listState.scrollToItem(target)
        }
    }

    Column(modifier = modifier) {
        if (showToc && headings.isNotEmpty()) {
            MarkdownTocButton(headings.size) { tocOpen = true }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).testTag("markdown-file"),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            itemsIndexed(blocks, key = { index, _ -> index }) { _, block ->
                SelectionContainer {
                    MarkdownBlockView(
                        block = block,
                        baseUrl = baseUrl,
                        documentPath = documentPath,
                        onOpenRepoPath = onOpenRepoPath,
                        onAnchorClick = onAnchorClick,
                        highlightQuery = highlightQuery,
                        highlightColor = highlightColor,
                    )
                }
            }
            if (rendered.truncated) {
                item(key = "markdown-truncated") {
                    Text(
                        "内容较长，只显示前 ${MAX_MARKDOWN_CHARS / 10000} 万字符。",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (fileTruncated) {
                item(key = "file-truncated") {
                    Text(
                        "文件较大，只显示开头部分。",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    if (tocOpen) {
        MarkdownTocDialog(
            headings = headings,
            onDismiss = { tocOpen = false },
            onSelect = { heading ->
                tocOpen = false
                scope.launch { listState.scrollToItem(heading.blockIndex) }
            },
        )
    }
}

@Composable
private fun MarkdownTocButton(count: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(onClick = onClick) {
            Text("目录")
        }
        Text(
            "$count 个标题",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 4.dp).align(androidx.compose.ui.Alignment.CenterVertically),
        )
    }
}

@Composable
private fun MarkdownTocDialog(
    headings: List<MarkdownHeading>,
    onDismiss: () -> Unit,
    onSelect: (MarkdownHeading) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 3.dp,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(
                        "标题目录",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭标题目录")
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).testTag("toc-list"),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(headings, key = { _, heading -> heading.blockIndex }) { _, heading ->
                        Text(
                            heading.text.ifBlank { "（空标题）" },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { onSelect(heading) }
                                .padding(
                                    start = ((heading.level - 1).coerceIn(0, 5) * 12).dp,
                                    end = 8.dp,
                                    top = 10.dp,
                                    bottom = 10.dp,
                                )
                                .testTag("toc-item-${heading.blockIndex}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkdownBlockView(
    block: MarkdownBlock,
    baseUrl: String?,
    documentPath: String?,
    onOpenRepoPath: ((String, Boolean) -> Unit)?,
    onAnchorClick: ((String) -> Unit)?,
    highlightQuery: String?,
    highlightColor: Color,
) {
    val linkStyle = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
    )
    val codeStyle = SpanStyle(
        fontFamily = CnbMono,
        background = MaterialTheme.colorScheme.surfaceContainerHigh,
    )

    fun inline(text: String): AnnotatedString = inlineText(
        text = text,
        baseUrl = baseUrl,
        documentPath = documentPath,
        onOpenRepoPath = onOpenRepoPath,
        onAnchorClick = onAnchorClick,
        highlightQuery = highlightQuery,
        highlightColor = highlightColor,
        linkStyle = linkStyle,
        codeStyle = codeStyle,
    )

    when (block) {
        is MarkdownBlock.Heading -> Text(
            inline(block.text),
            style = when (block.level) {
                1 -> MaterialTheme.typography.headlineSmall
                2 -> MaterialTheme.typography.titleLarge
                3 -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleSmall
            },
            fontWeight = FontWeight.ExtraBold,
        )

        is MarkdownBlock.Paragraph -> Text(
            inline(block.text),
            style = MaterialTheme.typography.bodyLarge,
        )

        is MarkdownBlock.Code -> MonospaceBlock(
            text = buildString {
                block.language?.takeIf { it.isNotBlank() }?.let { append("// $it\n") }
                append(block.code)
            },
            highlightQuery = highlightQuery,
            highlightColor = highlightColor,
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
                inline(block.lines.joinToString("\n")),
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
                        inline(item),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        is MarkdownBlock.Table -> MonospaceBlock(
            text = block.rows.joinToString("\n"),
            highlightQuery = highlightQuery,
            highlightColor = highlightColor,
        )

        MarkdownBlock.Divider -> HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun MonospaceBlock(
    text: String,
    highlightQuery: String? = null,
    highlightColor: Color = Color.Unspecified,
) {
    val annotated = remember(text, highlightQuery, highlightColor) {
        highlightPlainText(text, highlightQuery, highlightColor)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            annotated,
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

/**
 * README 图片不自动下载，统一渲染成文字占位：显示替代文本，以及目标域名或仓库内路径。
 * 这样既不会触发第三方请求，也不会把注入的远程图片地址当链接打开。
 */
internal fun markdownImagePlaceholder(
    label: String,
    raw: String,
    baseUrl: String?,
    documentPath: String?,
): String {
    val alt = label.trim().ifEmpty { "未命名图片" }
    val trimmed = raw.trim()
    val repoTarget = if (documentPath != null) resolveRepoMarkdownTarget(trimmed, documentPath) else null
    if (repoTarget != null) {
        return if (repoTarget.path.isEmpty()) {
            "图片：$alt（仓库内图片，未加载）"
        } else {
            "图片：$alt（仓库内图片 ${repoTarget.path}，未加载）"
        }
    }
    val host = resolveMarkdownLink(trimmed, baseUrl)?.let(::imageHost)
        ?: if (trimmed.startsWith("//")) imageHost("https:$trimmed") else null
    return if (host != null) {
        "图片：$alt（外部图片，未加载：$host）"
    } else {
        "图片：$alt（未加载）"
    }
}

private fun imageHost(url: String): String? =
    runCatching { URI(url).host }.getOrNull()?.takeIf { it.isNotBlank() }

private fun findOccurrences(text: String, query: String): List<IntRange> {
    if (query.isEmpty()) return emptyList()
    val ranges = mutableListOf<IntRange>()
    var index = 0
    while (index <= text.length - query.length) {
        val found = text.indexOf(query, index, ignoreCase = true)
        if (found < 0) break
        ranges += found until (found + query.length)
        index = found + query.length
    }
    return ranges
}

private fun highlightPlainText(text: String, query: String?, color: Color): AnnotatedString {
    if (query.isNullOrEmpty()) return AnnotatedString(text)
    val ranges = findOccurrences(text, query)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        ranges.forEach { range -> addStyle(SpanStyle(background = color), range.first, range.last + 1) }
    }
}

private fun AnnotatedString.withHighlight(query: String?, color: Color): AnnotatedString {
    if (query.isNullOrEmpty()) return this
    val ranges = findOccurrences(text, query)
    if (ranges.isEmpty()) return this
    return buildAnnotatedString {
        append(this@withHighlight)
        ranges.forEach { range -> addStyle(SpanStyle(background = color), range.first, range.last + 1) }
    }
}

private fun inlineText(
    text: String,
    baseUrl: String?,
    documentPath: String?,
    onOpenRepoPath: ((String, Boolean) -> Unit)?,
    onAnchorClick: ((String) -> Unit)?,
    highlightQuery: String?,
    highlightColor: Color,
    linkStyle: SpanStyle,
    codeStyle: SpanStyle,
): AnnotatedString {
    val builder = buildAnnotatedString {
        var index = 0

        fun appendLink(label: String, raw: String) {
            val trimmed = raw.trim()
            if (trimmed.startsWith("#") && onAnchorClick != null && trimmed.length > 1) {
                val fragment = trimmed.removePrefix("#")
                val clickable = LinkAnnotation.Clickable(
                    tag = "anchor:$fragment",
                    styles = TextLinkStyles(style = linkStyle),
                    linkInteractionListener = { onAnchorClick(fragment) },
                )
                withLink(clickable) { append(label) }
                return
            }
            val repo = if (documentPath != null) resolveRepoMarkdownTarget(trimmed, documentPath) else null
            if (repo != null && onOpenRepoPath != null) {
                val clickable = LinkAnnotation.Clickable(
                    tag = "repo:${repo.path}",
                    styles = TextLinkStyles(style = linkStyle),
                    linkInteractionListener = { onOpenRepoPath(repo.path, repo.isDirectory) },
                )
                withLink(clickable) { append(label) }
                return
            }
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
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(markdownImagePlaceholder(parsed.label, parsed.url, baseUrl, documentPath))
                        }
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
    return if (highlightQuery.isNullOrEmpty()) builder else builder.withHighlight(highlightQuery, highlightColor)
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
