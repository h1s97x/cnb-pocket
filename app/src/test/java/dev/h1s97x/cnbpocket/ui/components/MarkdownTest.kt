package dev.h1s97x.cnbpocket.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MarkdownTest {

    @Test
    fun `only http and https links are clickable`() {
        assertEquals("https://cnb.cool/a", resolveMarkdownLink("https://cnb.cool/a", null))
        assertEquals("http://cnb.cool/a", resolveMarkdownLink(" http://cnb.cool/a ", null))
        assertNull(resolveMarkdownLink("javascript:alert(1)", null))
        assertNull(resolveMarkdownLink("file:///etc/passwd", null))
        assertNull(resolveMarkdownLink("content://media/external", null))
        assertNull(resolveMarkdownLink("intent://scan/#Intent;scheme=zxing;end", null))
        assertNull(resolveMarkdownLink("//cnb.cool/a", null))
        assertNull(resolveMarkdownLink("#section", null))
        assertNull(resolveMarkdownLink("", null))
    }

    @Test
    fun `relative links need a base url`() {
        val base = "https://cnb.cool/h1s97x/cnb-pocket/blob/main/"
        assertEquals(
            "https://cnb.cool/h1s97x/cnb-pocket/blob/main/docs/a.md",
            resolveMarkdownLink("docs/a.md", base),
        )
        assertNull(resolveMarkdownLink("docs/a.md", null))
        assertNull(resolveMarkdownLink("javascript:alert(1)", base))
    }

    @Test
    fun `blocks are split by fences headings lists and quotes`() {
        val blocks = parseMarkdown(
            """
            # 标题
            正文一行

            - 第一项
            - 第二项

            > 引用

            ```kotlin
            val a = 1
            ```
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                MarkdownBlock.Heading(1, "标题"),
                MarkdownBlock.Paragraph("正文一行"),
                MarkdownBlock.Listing(ordered = false, items = listOf("第一项", "第二项")),
                MarkdownBlock.Quote(listOf("引用")),
                MarkdownBlock.Code("kotlin", "val a = 1"),
            ),
            blocks,
        )
    }

    @Test
    fun `unclosed fence keeps the rest as code`() {
        val blocks = parseMarkdown("```\nline1\nline2")
        assertEquals(listOf(MarkdownBlock.Code(null, "line1\nline2")), blocks)
    }
}
