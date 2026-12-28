package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.model.RepoContent
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepoFileDecodingTest {

    private fun base64(text: String): String = Base64.getEncoder().encodeToString(text.toByteArray())

    @Test
    fun `empty type and empty content are normal empty files`() {
        val typed = decodeRepoFile(RepoContent(type = "empty", path = "empty.txt", size = 0))
        assertEquals("empty.txt", typed.path)
        assertEquals("", typed.text)
        assertNull(typed.unsupportedReason)
        assertFalse(typed.truncated)

        val missingContent = decodeRepoFile(RepoContent(type = "blob", path = "empty.txt", size = 0))
        assertEquals("", missingContent.text)
        assertNull(missingContent.unsupportedReason)

        val encodedEmpty = decodeRepoFile(
            RepoContent(type = "blob", path = "empty.txt", size = 0, content = ""),
        )
        assertEquals("", encodedEmpty.text)
        assertNull(encodedEmpty.unsupportedReason)
    }

    @Test
    fun `valid utf8 content decodes to text`() {
        val text = "你好，CNB\nval answer = 42\n"
        val file = decodeRepoFile(
            RepoContent(type = "blob", path = "docs/说明.md", size = text.toByteArray().size.toLong(), content = base64(text)),
        )
        assertEquals(text, file.text)
        assertNull(file.unsupportedReason)
        assertFalse(file.truncated)
    }

    @Test
    fun `lfs tree oversize binary and invalid base64 have distinct explanations`() {
        val lfs = decodeRepoFile(RepoContent(type = "lfs", path = "big.bin", size = 1, lfsSize = 2048))
        assertEquals(2048L, lfs.size)
        assertNull(lfs.text)
        assertNotNull(lfs.unsupportedReason)
        assertTrue(lfs.unsupportedReason!!.contains("LFS"))

        val tree = decodeRepoFile(RepoContent(type = "tree", path = "docs"))
        assertNull(tree.text)
        assertEquals(DIRECTORY_FILE_REASON, tree.unsupportedReason)

        val oversize = decodeRepoFile(RepoContent(type = "blob", path = "big.txt", size = 512L * 1024 + 1))
        assertNull(oversize.text)
        assertTrue(oversize.unsupportedReason!!.contains("512 KB"))

        val binary = decodeRepoFile(
            RepoContent(type = "blob", path = "a.bin", size = 4, content = Base64.getEncoder().encodeToString(byteArrayOf(1, 0, 2, 3))),
        )
        assertNull(binary.text)
        assertTrue(binary.unsupportedReason!!.contains("二进制"))

        val broken = decodeRepoFile(RepoContent(type = "blob", path = "a.txt", size = 3, content = "%%%"))
        assertNull(broken.text)
        assertTrue(broken.unsupportedReason!!.contains("无法解码"))
    }

    @Test
    fun `content longer than preview limit is truncated with flag`() {
        val text = "a".repeat(120_001)
        val file = decodeRepoFile(
            RepoContent(type = "blob", path = "long.txt", size = text.length.toLong(), content = base64(text)),
        )
        assertNotNull(file.text)
        assertEquals(120_000, file.text!!.length)
        assertTrue(file.truncated)
        assertNull(file.unsupportedReason)
    }
}
