package dev.h1s97x.cnbpocket.ui.components

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class MarkdownNavigationTest {

    @Test
    fun `repo markdown targets resolve relative root parent and directory links`() {
        assertEquals(
            RepoMarkdownTarget("docs/images/a.png", false),
            resolveRepoMarkdownTarget("images/a.png", "docs/guide.md"),
        )
        assertEquals(
            RepoMarkdownTarget("README.md", false),
            resolveRepoMarkdownTarget("../README.md", "docs/guide.md"),
        )
        assertEquals(
            RepoMarkdownTarget("src/Main.kt", false),
            resolveRepoMarkdownTarget("/src/Main.kt", "docs/guide.md"),
        )
        assertEquals(
            RepoMarkdownTarget("docs", true),
            resolveRepoMarkdownTarget("docs/", "README.md"),
        )
        assertEquals(
            RepoMarkdownTarget("docs/child", true),
            resolveRepoMarkdownTarget("./child/", "docs/guide.md"),
        )
        assertEquals(
            RepoMarkdownTarget("", true),
            resolveRepoMarkdownTarget("../", "docs/guide.md"),
        )
        assertEquals(
            RepoMarkdownTarget("", true),
            resolveRepoMarkdownTarget("/", "docs/guide.md"),
        )
        assertEquals(
            RepoMarkdownTarget("a b/指南.md", false),
            resolveRepoMarkdownTarget("a%20b/指南.md?plain=1#top", "README.md"),
        )
        assertEquals(
            RepoMarkdownTarget("README.md", false),
            resolveRepoMarkdownTarget("../README.md#install", "docs/guide.md"),
        )
    }

    @Test
    fun `repo markdown targets reject unsafe or escaping links`() {
        assertNull(resolveRepoMarkdownTarget("", "README.md"))
        assertNull(resolveRepoMarkdownTarget("   ", "README.md"))
        assertNull(resolveRepoMarkdownTarget("#section", "README.md"))
        assertNull(resolveRepoMarkdownTarget("//cdn.example/a.md", "README.md"))
        assertNull(resolveRepoMarkdownTarget("https://cnb.cool/a", "README.md"))
        assertNull(resolveRepoMarkdownTarget("javascript:alert(1)", "README.md"))
        assertNull(resolveRepoMarkdownTarget("../../outside.md", "docs/guide.md"))
        assertNull(resolveRepoMarkdownTarget("a/../../../outside.md", "docs/guide.md"))
    }

    @Test
    fun `headings get stable unique anchors and resolve by fragment or title`() {
        val md = "# 指南\n\n## 安装 步骤\n\n## 安装 步骤\n\n## Hello, World!"
        val blocks = renderMarkdownBlocks(md).blocks
        val headings = markdownHeadings(blocks)
        assertEquals(listOf("指南", "安装-步骤", "安装-步骤-1", "hello-world"), headings.map { it.anchor })
        assertEquals(listOf(0, 1, 2, 3), headings.map { it.blockIndex })

        assertEquals("安装-步骤-1", resolveMarkdownHeading("%E5%AE%89%E8%A3%85-%E6%AD%A5%E9%AA%A4-1", headings)?.anchor)
        assertEquals("指南", resolveMarkdownHeading("指南", headings)?.anchor)
        assertEquals("hello-world", resolveMarkdownHeading("Hello, World!", headings)?.anchor)
        assertNull(resolveMarkdownHeading("不存在", headings))
        assertNull(resolveMarkdownHeading("", headings))
        assertEquals("section", markdownAnchorSlug("***"))
    }

    @Test
    fun `markdown rendering truncates very long documents at sixty thousand chars`() {
        val short = renderMarkdownBlocks("# 短标题\n\n正文")
        assertFalse(short.truncated)
        assertEquals(2, short.blocks.size)

        val long = renderMarkdownBlocks("# 标题\n\n" + "a".repeat(60_050))
        assertTrue(long.truncated)
        assertEquals(MarkdownBlock.Heading(1, "标题"), long.blocks.first())
        assertEquals(60_000 - "# 标题\n\n".length, (long.blocks.last() as MarkdownBlock.Paragraph).text.length)
    }
}
