package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.net.CnbException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicRepoRepositoryTest {
    private val original by lazy { PUBLIC_EXAMPLES.first() }

    @Test
    fun rawUrlPointsToWhitelistedPublicRepositoryHeadReadme() {
        assertEquals(
            "https://cnb.cool/examples/showcase/-/git/raw/HEAD/README.md",
            publicRawUrl("examples/showcase", "README.md"),
        )
    }

    @Test
    fun readmeLoadsWhitelistedRepoAndTruncatesVeryLongContent() = runBlocking {
        var requested = ""
        val repository = PublicRepoRepository { url ->
            requested = url
            "a".repeat(120_050)
        }
        val readme = repository.readme(original.repoPath)

        assertEquals(publicRawUrl(original.repoPath, "README.md"), requested)
        assertTrue(readme.truncated)
        assertEquals(120_000, readme.text.length)
    }

    @Test
    fun unknownRepositoryIsRejectedWithoutNetworkRequest() = runBlocking {
        var requested = false
        val repository = PublicRepoRepository { requested = true; "" }
        val error = runCatching { repository.readme("someone/private-repo") }.exceptionOrNull()

        assertTrue(error is CnbException.InvalidInput)
        assertEquals(false, requested)
    }

    @Test
    fun shortReadmeIsReturnedUntruncated() = runBlocking {
        val repository = PublicRepoRepository { "# 标题\n\n正文" }
        val readme = repository.readme(original.repoPath)
        assertEquals("# 标题\n\n正文", readme.text)
        assertEquals(false, readme.truncated)
    }
}
