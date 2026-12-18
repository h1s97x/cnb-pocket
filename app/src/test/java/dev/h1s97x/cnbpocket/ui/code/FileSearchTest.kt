package dev.h1s97x.cnbpocket.ui.code

import dev.h1s97x.cnbpocket.ui.components.MarkdownBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileSearchTest {

    @Test
    fun `code search is case insensitive and non overlapping per line`() {
        val text = "Alpha beta\nval alpha = ALPHA\nno match"
        val result = findCodeMatches(text, "alpha")
        assertEquals(
            listOf(
                CodeMatch(0, 0 until 5),
                CodeMatch(1, 4 until 9),
                CodeMatch(1, 12 until 17),
            ),
            result.matches,
        )
        assertEquals(listOf(0 until 5), result.byLine[0])
        assertEquals(listOf(4 until 9, 12 until 17), result.byLine[1])
        assertTrue(findCodeMatches(text, "").matches.isEmpty())
        assertTrue(findCodeMatches(text, "\n").matches.isEmpty())
    }

    @Test
    fun `markdown search counts every occurrence inside a block`() {
        val blocks = listOf(
            MarkdownBlock.Heading(1, "Alpha 标题"),
            MarkdownBlock.Paragraph("alpha alpha"),
            MarkdownBlock.Code("kotlin", "val x = alpha"),
            MarkdownBlock.Divider,
        )
        assertEquals(
            listOf(MarkdownMatch(0), MarkdownMatch(1), MarkdownMatch(1), MarkdownMatch(2)),
            findMarkdownMatches(blocks, "ALPHA"),
        )
        assertTrue(findMarkdownMatches(blocks, "").isEmpty())
        assertTrue(findMarkdownMatches(blocks, "missing").isEmpty())
    }

    @Test
    fun `code chunks split by line and char budget without losing lines`() {
        val lines = (1..20).joinToString("\n") { "line $it" }
        val chunks = chunkCodeLines(lines, maxLines = 6, maxChars = 1_000)
        assertEquals(4, chunks.size)
        assertEquals(0, chunks.first().startLine)
        assertEquals(6, chunks[1].startLine)
        assertEquals(12, chunks[2].startLine)
        assertEquals(18, chunks[3].startLine)
        assertEquals(lines, chunks.flatMap { it.lines }.joinToString("\n"))

        val longLine = "x".repeat(50)
        val charSplit = chunkCodeLines("$longLine\n$longLine\n$longLine", maxLines = 10, maxChars = 60)
        assertEquals(3, charSplit.size)
        assertFalse(charSplit.any { it.lines.isEmpty() })
    }
}
