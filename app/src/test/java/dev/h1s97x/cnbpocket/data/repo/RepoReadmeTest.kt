package dev.h1s97x.cnbpocket.data.repo

import android.app.Application
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbApi
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.RepoContent
import dev.h1s97x.cnbpocket.data.model.RepoFile
import dev.h1s97x.cnbpocket.data.model.RepoReadme
import dev.h1s97x.cnbpocket.data.model.TreeEntry
import dev.h1s97x.cnbpocket.data.model.readmeEntry
import java.util.Base64
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class RepoReadmeTest {
    private val session = CnbSession(CnbHost.CNB_COOL, 1)
    private val repo = "group/pocket"
    private val clients = mock(CnbClientFactory::class.java)
    private val api = mock(CnbApi::class.java)
    private val repositories = RepoRepository(clients)

    @Before
    fun setUp() {
        `when`(clients.api(session)).thenReturn(api)
    }

    @Test
    fun markdownMdWinsRegardlessOfOrderAndCase() {
        val selected = entry("rEaDmE.Md")
        val root = directory(entry("README.txt"), entry("README"), entry("README.markdown"), selected)

        assertSame(selected, root.readmeEntry())
        assertSame(selected, root.copy(entries = root.entries.reversed()).readmeEntry())
    }

    @Test
    fun markdownExtensionWinsOverPlainAndText() {
        val selected = entry("README.markdown")
        assertSame(selected, directory(entry("README.txt"), entry("README"), selected).readmeEntry())
    }

    @Test
    fun plainReadmeWinsOverTextAndOtherExtensions() {
        val selected = entry("ReadMe")
        assertSame(selected, directory(entry("README.rst"), entry("README.txt"), selected).readmeEntry())
    }

    @Test
    fun textWinsOverOtherExtensions() {
        val selected = entry("README.TXT")
        assertSame(selected, directory(entry("README.adoc"), selected, entry("README.rst")).readmeEntry())
    }

    @Test
    fun otherExtensionsAreSortedByNameRatherThanResponseOrder() {
        val selected = entry("README.adoc")
        val root = directory(entry("README.z"), entry("readme.RST"), selected)
        assertSame(selected, root.readmeEntry())
        assertSame(selected, root.copy(entries = root.entries.reversed()).readmeEntry())
    }

    @Test
    fun directoriesAndReadmeLikeBasenamesAreExcluded() {
        val excluded = listOf(
            entry("README.md", type = "tree"),
            entry("README", type = "tree"),
            entry("README-old.md"),
            entry("README_backup.txt"),
            entry("MYREADME.md"),
            entry("docs.README.md"),
        )
        assertNull(RepoContent(type = "tree", entries = excluded).readmeEntry())
        val selected = entry("README.txt")
        assertSame(selected, RepoContent(type = "tree", entries = excluded + selected).readmeEntry())
    }

    @Test
    fun noReadmeReturnsSuccessfulBundleWithoutRequestingAnyFile() = runTest {
        val root = directory(entry("src", type = "tree"), entry("README.md", type = "tree"), entry("README-old.md"))
        `when`(api.rootContents(repo, null)).thenReturn(root)

        val result = repositories.readme(session, repo)

        assertSame(root, result.directory)
        assertNull(result.file)
        verify(api, times(1)).rootContents(repo, null)
        verifyNoMoreInteractions(api)
        verify(clients, times(1)).api(session)
    }

    @Test
    fun defaultRefLoadsOnlySelectedReadmeAndDecodesItsContent() = runTest {
        val root = directory(entry("README.txt"), entry("README.md"))
        val text = "# Pocket\n仓库概览"
        `when`(api.rootContents(repo, null)).thenReturn(root)
        `when`(api.pathContents(repo, "README.md", null)).thenReturn(fileContent("README.md", text))

        val result = repositories.readme(session, repo)

        assertEquals(RepoReadme(root, RepoFile("README.md", text.toByteArray().size.toLong(), text)), result)
        verify(api, times(1)).rootContents(repo, null)
        verify(api, times(1)).pathContents(repo, "README.md", null)
        verifyNoMoreInteractions(api)
    }

    @Test
    fun explicitRefReachesRootAndFileWhileNonAsciiPathSegmentsAreEncoded() = runTest {
        val ref = "feature/中文"
        val path = "资料/README.中文 #1.md"
        val encodedPath = "%E8%B5%84%E6%96%99/README.%E4%B8%AD%E6%96%87%20%231.md"
        val root = directory(TreeEntry(name = "README.中文 #1.md", path = path, type = "blob"))
        `when`(api.rootContents(repo, ref)).thenReturn(root)
        `when`(api.pathContents(repo, encodedPath, ref)).thenReturn(fileContent(path, "说明"))

        val result = repositories.readme(session, repo, ref)

        assertSame(root, result.directory)
        assertEquals(path, result.file?.path)
        assertEquals("说明", result.file?.text)
        verify(api, times(1)).rootContents(repo, ref)
        verify(api, times(1)).pathContents(repo, encodedPath, ref)
        verifyNoMoreInteractions(api)
    }

    @Test
    fun fileFailureIsNotConvertedToEmptyReadmeOrFallbackFile() = runTest {
        val root = directory(entry("README.txt"), entry("README.md"))
        val error = CnbException.NotFound("README.md")
        `when`(api.rootContents(repo, "main")).thenReturn(root)
        `when`(api.pathContents(repo, "README.md", "main")).thenAnswer { throw error }

        val result = try {
            Result.success(repositories.readme(session, repo, "main"))
        } catch (failure: CnbException) {
            Result.failure<RepoReadme>(failure)
        }

        assertSame(error, result.exceptionOrNull())
        verify(api).rootContents(repo, "main")
        verify(api).pathContents(repo, "README.md", "main")
        verifyNoMoreInteractions(api)
    }

    private fun entry(name: String, type: String = "blob") = TreeEntry(name = name, path = name, type = type)

    private fun directory(vararg entries: TreeEntry) = RepoContent(type = "tree", entries = entries.toList())

    private fun fileContent(path: String, text: String): RepoContent {
        val bytes = text.toByteArray()
        return RepoContent(
            type = "blob",
            path = path,
            size = bytes.size.toLong(),
            encoding = "base64",
            content = Base64.getEncoder().encodeToString(bytes),
        )
    }
}
