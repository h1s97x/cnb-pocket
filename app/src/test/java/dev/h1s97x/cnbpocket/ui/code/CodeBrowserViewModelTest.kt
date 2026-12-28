package dev.h1s97x.cnbpocket.ui.code

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.Branch
import dev.h1s97x.cnbpocket.core.model.RepoContent
import dev.h1s97x.cnbpocket.core.model.RepoFile
import dev.h1s97x.cnbpocket.core.model.RepoReadme
import dev.h1s97x.cnbpocket.core.model.TreeEntry
import dev.h1s97x.cnbpocket.data.repo.DIRECTORY_FILE_REASON
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.Mockito.`when`

@OptIn(ExperimentalCoroutinesApi::class)
class CodeBrowserViewModelTest {
    private val session = CnbSession(CnbHost.CNB_COOL, 1)
    private val repo = "group/pocket"
    private val repositories = mock(RepoRepository::class.java)
    private val branches = listOf(Branch("main"), Branch("dev"))
    private val root = directory("", "initial-root", entry("README.md"))
    private val readme = RepoFile("README.md", 8, "# Pocket")
    private val initial = RepoReadme(root, readme)

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        `when`(repositories.branches(session, repo)).thenReturn(branches)
        `when`(repositories.contents(session, repo, "", null)).thenReturn(root)
        `when`(repositories.file(session, repo, "README.md", null)).thenReturn(readme)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialBundleReusesDirectoryAndReadmeButStillLoadsBranches() = runTest {
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        assertEquals(UiState.Ready(root), model.state.value.directory)
        assertEquals(UiState.Ready(readme), model.state.value.readme)
        assertSame(UiState.Loading, model.state.value.branches)
        advanceUntilIdle()

        assertEquals(UiState.Ready(branches), model.state.value.branches)
        assertEquals(UiState.Ready(root), model.state.value.directory)
        assertEquals(UiState.Ready(readme), model.state.value.readme)
        assertEquals("", model.state.value.path)
        assertNull(model.state.value.ref)
        assertNull(model.state.value.file)
        verify(repositories, times(1)).branches(session, repo)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun initialBundleWithoutReadmeDoesNotRetryRootOrFile() = runTest {
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial.copy(file = null))
        advanceUntilIdle()

        assertEquals(UiState.Ready(root), model.state.value.directory)
        assertNull(model.state.value.readme)
        assertEquals(UiState.Ready(branches), model.state.value.branches)
        verify(repositories, times(1)).branches(session, repo)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun withoutBundleLoadsRootAndSelectsReadmeUsingSharedPriorityRules() = runTest {
        val selected = entry("ReadMe.MD")
        val listed = directory(
            "", "listed-root",
            entry("README.md", type = "tree"),
            entry("README-old.md"),
            entry("README.txt"),
            entry("README.markdown"),
            selected,
        )
        val selectedFile = readme.copy(path = selected.path)
        `when`(repositories.contents(session, repo, "", null)).thenReturn(listed)
        `when`(repositories.file(session, repo, selected.path, null)).thenReturn(selectedFile)
        val model = CodeBrowserViewModel(session, repo, repositories)
        assertSame(UiState.Loading, model.state.value.directory)
        advanceUntilIdle()

        assertEquals(UiState.Ready(listed), model.state.value.directory)
        assertEquals(UiState.Ready(selectedFile), model.state.value.readme)
        verify(repositories, times(1)).branches(session, repo)
        verify(repositories, times(1)).contents(session, repo, "", null)
        verify(repositories, times(1)).file(session, repo, selected.path, null)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun withoutBundleAndWithoutReadmeLoadsRootButNoFile() = runTest {
        val listed = directory("", "no-readme", entry("src", type = "tree"), entry("README-old.md"))
        `when`(repositories.contents(session, repo, "", null)).thenReturn(listed)
        val model = CodeBrowserViewModel(session, repo, repositories)
        advanceUntilIdle()

        assertEquals(UiState.Ready(listed), model.state.value.directory)
        assertNull(model.state.value.readme)
        verify(repositories, times(1)).branches(session, repo)
        verify(repositories, times(1)).contents(session, repo, "", null)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun branchSwitchAndReturnToDefaultNeverReuseInitialBundle() = runTest {
        val devRoot = directory("", "dev-root", entry("README.md"))
        val devReadme = readme.copy(text = "Dev readme")
        val freshRoot = directory("", "fresh-default-root", entry("README.md"))
        val freshReadme = readme.copy(text = "Fresh default readme")
        `when`(repositories.contents(session, repo, "", "dev")).thenReturn(devRoot)
        `when`(repositories.file(session, repo, "README.md", "dev")).thenReturn(devReadme)
        `when`(repositories.contents(session, repo, "", null)).thenReturn(freshRoot)
        `when`(repositories.file(session, repo, "README.md", null)).thenReturn(freshReadme)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()

        model.selectRef("dev")
        assertSame(UiState.Loading, model.state.value.directory)
        assertNull(model.state.value.readme)
        advanceUntilIdle()
        assertEquals("dev", model.state.value.ref)
        assertEquals(UiState.Ready(devRoot), model.state.value.directory)
        assertEquals(UiState.Ready(devReadme), model.state.value.readme)

        model.selectRef(null)
        advanceUntilIdle()
        assertNull(model.state.value.ref)
        assertEquals(UiState.Ready(freshRoot), model.state.value.directory)
        assertEquals(UiState.Ready(freshReadme), model.state.value.readme)
        verify(repositories, times(1)).branches(session, repo)
        verify(repositories, times(1)).contents(session, repo, "", "dev")
        verify(repositories, times(1)).file(session, repo, "README.md", "dev")
        verify(repositories, times(1)).contents(session, repo, "", null)
        verify(repositories, times(1)).file(session, repo, "README.md", null)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun refreshAfterInitialBundleFetchesFreshRootAndReadme() = runTest {
        val freshRoot = root.copy(sha = "refreshed-root")
        val freshReadme = readme.copy(text = "Refreshed readme")
        `when`(repositories.contents(session, repo, "", null)).thenReturn(freshRoot)
        `when`(repositories.file(session, repo, "README.md", null)).thenReturn(freshReadme)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()

        model.refresh()
        advanceUntilIdle()

        assertEquals(UiState.Ready(freshRoot), model.state.value.directory)
        assertEquals(UiState.Ready(freshReadme), model.state.value.readme)
        verify(repositories, times(2)).branches(session, repo)
        verify(repositories, times(1)).contents(session, repo, "", null)
        verify(repositories, times(1)).file(session, repo, "README.md", null)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun lateFileSuccessFromOldRefCannotOverwriteNewFile() = assertLateFileResultAcrossRefs(fail = false)

    @Test
    fun lateFileFailureFromOldRefCannotOverwriteNewFile() = assertLateFileResultAcrossRefs(fail = true)

    @Test
    fun lateReadmeSuccessFromOldRefCannotOverwriteNewReadme() = assertLateReadmeResultAcrossRefs(fail = false)

    @Test
    fun lateReadmeFailureFromOldRefCannotOverwriteNewReadme() = assertLateReadmeResultAcrossRefs(fail = true)

    @Test
    fun directoryNavigationCancelsOldFileEvenWithoutStartingAnotherFileRequest() = runTest {
        lateinit var pending: Continuation<RepoFile>
        `when`(repositories.file(session, repo, "old.kt", null)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<RepoFile>
            pending = continuation
            COROUTINE_SUSPENDED
        }
        val docs = directory("docs", "docs-root")
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()
        model.openFile("old.kt")
        advanceUntilIdle()
        assertSame(UiState.Loading, model.state.value.file)

        model.open(entry("docs", type = "tree"))
        assertNull(model.state.value.filePath)
        assertNull(model.state.value.file)
        assertNull(model.state.value.readme)
        advanceUntilIdle()
        pending.resume(RepoFile("old.kt", 5, "stale"))
        advanceUntilIdle()

        assertEquals("docs", model.state.value.path)
        assertEquals(UiState.Ready(docs), model.state.value.directory)
        assertNull(model.state.value.filePath)
        assertNull(model.state.value.file)
        assertNull(model.state.value.readme)
        verify(repositories, times(1)).branches(session, repo)
        verify(repositories, times(1)).file(session, repo, "old.kt", null)
        verify(repositories, times(1)).contents(session, repo, "docs", null)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun directoryNavigationCancelsOldReadmeEvenWithoutStartingAnotherReadmeRequest() = runTest {
        lateinit var pending: Continuation<RepoFile>
        `when`(repositories.file(session, repo, "README.md", null)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<RepoFile>
            pending = continuation
            COROUTINE_SUSPENDED
        }
        val docs = directory("docs", "docs-root")
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        val model = CodeBrowserViewModel(session, repo, repositories)
        advanceUntilIdle()
        assertSame(UiState.Loading, model.state.value.readme)

        model.open(entry("docs", type = "tree"))
        assertNull(model.state.value.readme)
        advanceUntilIdle()
        pending.resume(readme.copy(text = "Stale root readme"))
        advanceUntilIdle()

        assertEquals("docs", model.state.value.path)
        assertEquals(UiState.Ready(docs), model.state.value.directory)
        assertNull(model.state.value.readme)
        assertNull(model.state.value.file)
        verify(repositories, times(1)).branches(session, repo)
        verify(repositories, times(1)).contents(session, repo, "", null)
        verify(repositories, times(1)).file(session, repo, "README.md", null)
        verify(repositories, times(1)).contents(session, repo, "docs", null)
        verifyNoMoreInteractions(repositories)
    }

    // Raw continuations ignore cancellation to exercise stale-result rejection.
    private fun assertLateFileResultAcrossRefs(fail: Boolean) = runTest {
        lateinit var pending: Continuation<RepoFile>
        `when`(repositories.file(session, repo, "old.kt", null)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<RepoFile>
            pending = continuation
            COROUTINE_SUSPENDED
        }
        val devRoot = directory("", "dev-root")
        val latestFile = RepoFile("new.kt", 6, "latest")
        `when`(repositories.contents(session, repo, "", "dev")).thenReturn(devRoot)
        `when`(repositories.file(session, repo, "old.kt", "dev")).thenReturn(RepoFile("old.kt", 3, "dev"))
        `when`(repositories.file(session, repo, "new.kt", "dev")).thenReturn(latestFile)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()
        model.openFile("old.kt")
        advanceUntilIdle()
        assertSame(UiState.Loading, model.state.value.file)

        model.selectRef("dev")
        assertEquals("old.kt", model.state.value.filePath)
        advanceUntilIdle()
        model.openFile("new.kt")
        advanceUntilIdle()
        assertEquals(UiState.Ready(latestFile), model.state.value.file)
        if (fail) {
            pending.resumeWithException(CnbException.NotFound("old.kt"))
        } else {
            pending.resume(RepoFile("old.kt", 5, "stale"))
        }
        advanceUntilIdle()

        assertEquals("dev", model.state.value.ref)
        assertEquals("", model.state.value.path)
        assertEquals(UiState.Ready(devRoot), model.state.value.directory)
        assertEquals("new.kt", model.state.value.filePath)
        assertEquals(UiState.Ready(latestFile), model.state.value.file)
        assertNull(model.state.value.readme)
        verify(repositories, times(1)).branches(session, repo)
        verify(repositories, times(1)).file(session, repo, "old.kt", null)
        verify(repositories, times(1)).contents(session, repo, "", "dev")
        verify(repositories, times(1)).file(session, repo, "old.kt", "dev")
        verify(repositories, times(1)).file(session, repo, "new.kt", "dev")
        verifyNoMoreInteractions(repositories)
    }

    private fun assertLateReadmeResultAcrossRefs(fail: Boolean) = runTest {
        lateinit var pending: Continuation<RepoFile>
        `when`(repositories.file(session, repo, "README.md", null)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<RepoFile>
            pending = continuation
            COROUTINE_SUSPENDED
        }
        val devRoot = directory("", "dev-root", entry("README.txt"))
        val latestReadme = RepoFile("README.txt", 6, "latest")
        `when`(repositories.contents(session, repo, "", "dev")).thenReturn(devRoot)
        `when`(repositories.file(session, repo, "README.txt", "dev")).thenReturn(latestReadme)
        val model = CodeBrowserViewModel(session, repo, repositories)
        advanceUntilIdle()
        assertSame(UiState.Loading, model.state.value.readme)

        model.selectRef("dev")
        assertNull(model.state.value.readme)
        advanceUntilIdle()
        assertEquals(UiState.Ready(latestReadme), model.state.value.readme)
        if (fail) {
            pending.resumeWithException(CnbException.NotFound("README.md"))
        } else {
            pending.resume(readme.copy(text = "Stale default readme"))
        }
        advanceUntilIdle()

        assertEquals("dev", model.state.value.ref)
        assertEquals("", model.state.value.path)
        assertEquals(UiState.Ready(devRoot), model.state.value.directory)
        assertEquals(UiState.Ready(latestReadme), model.state.value.readme)
        assertNull(model.state.value.filePath)
        assertNull(model.state.value.file)
        verify(repositories, times(1)).branches(session, repo)
        verify(repositories, times(1)).contents(session, repo, "", null)
        verify(repositories, times(1)).file(session, repo, "README.md", null)
        verify(repositories, times(1)).contents(session, repo, "", "dev")
        verify(repositories, times(1)).file(session, repo, "README.txt", "dev")
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun branchSearchUsesQueryAndAppendFailureKeepsLoadedItems() = runTest {
        val firstPage = (1..CodeBrowserViewModel.BRANCH_PAGE_SIZE).map { Branch("feature/$it") }
        val secondPage = listOf(Branch("feature/next"))
        `when`(repositories.branches(session, repo, page = 1, query = "feature")).thenReturn(firstPage)
        `when`(repositories.branches(session, repo, page = 2, query = "feature"))
            .thenAnswer { throw CnbException.Network(RuntimeException("offline")) }
            .thenReturn(secondPage)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()

        model.setBranchQuery("fe")
        model.setBranchQuery("feature")
        assertSame(UiState.Loading, model.state.value.branches)
        advanceUntilIdle()

        assertEquals(UiState.Ready(firstPage), model.state.value.branches)
        assertTrue(model.state.value.branchHasMore)
        verify(repositories, never()).branches(session, repo, page = 1, query = "fe")
        verify(repositories, times(1)).branches(session, repo, page = 1, query = "feature")

        model.loadMoreBranches()
        advanceUntilIdle()

        assertEquals(UiState.Ready(firstPage), model.state.value.branches)
        assertTrue(model.state.value.branchLoadMoreFailed)
        assertTrue(model.state.value.branchHasMore)

        model.loadMoreBranches()
        advanceUntilIdle()

        assertEquals(UiState.Ready(firstPage + secondPage), model.state.value.branches)
        assertFalse(model.state.value.branchHasMore)
        assertFalse(model.state.value.branchLoadMoreFailed)
        verify(repositories, times(2)).branches(session, repo, page = 2, query = "feature")
    }

    @Test
    fun refSwitchKeepsRelativeDirectoryAndOpenFile() = runTest {
        val docs = directory("docs", "docs-sha", entry("guide.md"))
        val guide = RepoFile("docs/guide.md", 5, "guide")
        val devDocs = directory("docs", "dev-docs", entry("guide.md"))
        val devGuide = RepoFile("docs/guide.md", 9, "dev guide")
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        `when`(repositories.file(session, repo, "docs/guide.md", null)).thenReturn(guide)
        `when`(repositories.contents(session, repo, "docs", "dev")).thenReturn(devDocs)
        `when`(repositories.file(session, repo, "docs/guide.md", "dev")).thenReturn(devGuide)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()

        model.openDirectory("docs")
        advanceUntilIdle()
        model.openFile("docs/guide.md")
        advanceUntilIdle()
        assertEquals("docs", model.state.value.path)
        assertEquals("docs/guide.md", model.state.value.filePath)

        model.selectRef("dev")
        assertEquals("dev", model.state.value.ref)
        assertEquals("docs", model.state.value.path)
        assertEquals("docs/guide.md", model.state.value.filePath)
        assertSame(UiState.Loading, model.state.value.directory)
        assertSame(UiState.Loading, model.state.value.file)
        advanceUntilIdle()

        assertEquals(UiState.Ready(devDocs), model.state.value.directory)
        assertEquals(UiState.Ready(devGuide), model.state.value.file)
        verify(repositories, times(1)).contents(session, repo, "docs", "dev")
        verify(repositories, times(1)).file(session, repo, "docs/guide.md", "dev")
    }

    @Test
    fun refSwitchMissingPathStaysFailedAndGoRootRecoversInNewRef() = runTest {
        val docs = directory("docs", "docs-sha")
        val devRoot = directory("", "dev-root", entry("docs", type = "tree"))
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        `when`(repositories.contents(session, repo, "docs", "dev"))
            .thenAnswer { throw CnbException.NotFound("docs") }
        `when`(repositories.contents(session, repo, "", "dev")).thenReturn(devRoot)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()
        model.openDirectory("docs")
        advanceUntilIdle()

        model.selectRef("dev")
        advanceUntilIdle()

        assertEquals("docs", model.state.value.path)
        assertTrue((model.state.value.directory as? UiState.Failed)?.error is CnbException.NotFound)

        model.goRoot()
        advanceUntilIdle()

        assertEquals("", model.state.value.path)
        assertEquals(UiState.Ready(devRoot), model.state.value.directory)
        verify(repositories, times(1)).contents(session, repo, "", "dev")
    }

    @Test
    fun breadcrumbToCurrentDirectoryClosesFileAndRefreshOnlyReloadsFile() = runTest {
        val docs = directory("docs", "docs-sha", entry("guide.md"))
        val guide = RepoFile("docs/guide.md", 5, "guide")
        val refreshed = guide.copy(text = "refreshed")
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        `when`(repositories.file(session, repo, "docs/guide.md", null)).thenReturn(guide)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()
        model.openDirectory("docs")
        advanceUntilIdle()
        model.openFile("docs/guide.md")
        advanceUntilIdle()

        `when`(repositories.file(session, repo, "docs/guide.md", null)).thenReturn(refreshed)
        model.refresh()
        advanceUntilIdle()

        assertEquals(UiState.Ready(refreshed), model.state.value.file)
        assertEquals("docs", model.state.value.path)
        assertNull(model.state.value.fileRefreshError)
        verify(repositories, times(1)).branches(session, repo)
        verify(repositories, times(2)).file(session, repo, "docs/guide.md", null)
        verify(repositories, times(1)).contents(session, repo, "docs", null)

        model.openDirectory("docs")
        assertNull(model.state.value.filePath)
        assertNull(model.state.value.file)
        verify(repositories, times(1)).contents(session, repo, "docs", null)
    }

    @Test
    fun openLinkOpensRelativeFileAndClosesSameDirectory() = runTest {
        val docs = directory("docs", "docs-sha", entry("guide.md"))
        val guide = RepoFile("docs/guide.md", 5, "guide")
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        `when`(repositories.file(session, repo, "docs/guide.md", null)).thenReturn(guide)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()

        model.openLink("docs/guide.md", isDirectory = false)
        advanceUntilIdle()

        assertEquals("docs", model.state.value.path)
        assertEquals("docs/guide.md", model.state.value.filePath)
        assertEquals(UiState.Ready(docs), model.state.value.directory)
        assertEquals(UiState.Ready(guide), model.state.value.file)

        model.openLink("docs", isDirectory = true)
        assertNull(model.state.value.filePath)
        assertNull(model.state.value.file)
        assertEquals("docs", model.state.value.path)
        verify(repositories, times(1)).contents(session, repo, "docs", null)
    }

    @Test
    fun openLinkToDirectoryFromFileJumpLoadsThatDirectory() = runTest {
        val docs = directory("docs", "docs-sha")
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()

        model.openLink("docs/", isDirectory = true)
        advanceUntilIdle()

        assertEquals("docs", model.state.value.path)
        assertEquals(UiState.Ready(docs), model.state.value.directory)
        assertNull(model.state.value.filePath)
        verify(repositories, times(1)).contents(session, repo, "docs", null)
    }

    @Test
    fun openLinkInRefSwitchesRefAndOpensTarget() = runTest {
        val devDocs = directory("docs", "dev-docs", entry("guide.md"))
        val devGuide = RepoFile("docs/guide.md", 9, "dev guide")
        `when`(repositories.contents(session, repo, "docs", "dev")).thenReturn(devDocs)
        `when`(repositories.file(session, repo, "docs/guide.md", "dev")).thenReturn(devGuide)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()

        model.openLinkInRef("dev", "docs/guide.md", isDirectory = false)
        advanceUntilIdle()

        assertEquals("dev", model.state.value.ref)
        assertEquals("docs", model.state.value.path)
        assertEquals("docs/guide.md", model.state.value.filePath)
        assertEquals(UiState.Ready(devDocs), model.state.value.directory)
        assertEquals(UiState.Ready(devGuide), model.state.value.file)
        verify(repositories, times(1)).contents(session, repo, "docs", "dev")
        verify(repositories, times(1)).file(session, repo, "docs/guide.md", "dev")
    }

    @Test
    fun openLinkFallsBackToDirectoryWhenFileEndpointReportsDirectory() = runTest {
        val docs = directory("docs", "docs-sha", entry("guide.md"))
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        `when`(repositories.file(session, repo, "docs", null))
            .thenReturn(RepoFile("docs", 0, null, unsupportedReason = DIRECTORY_FILE_REASON))
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()

        model.openLink("docs", isDirectory = false)
        advanceUntilIdle()

        assertEquals("docs", model.state.value.path)
        assertNull(model.state.value.filePath)
        assertNull(model.state.value.file)
        assertEquals(UiState.Ready(docs), model.state.value.directory)
        verify(repositories, times(1)).file(session, repo, "docs", null)
        verify(repositories, times(1)).contents(session, repo, "docs", null)
    }

    @Test
    fun failedFileRefreshKeepsPreviousContentVisible() = runTest {
        val docs = directory("docs", "docs-sha", entry("guide.md"))
        val guide = RepoFile("docs/guide.md", 5, "guide")
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        `when`(repositories.file(session, repo, "docs/guide.md", null)).thenReturn(guide)
        val model = CodeBrowserViewModel(session, repo, repositories, initialReadme = initial)
        advanceUntilIdle()
        model.openDirectory("docs")
        advanceUntilIdle()
        model.openFile("docs/guide.md")
        advanceUntilIdle()

        `when`(repositories.file(session, repo, "docs/guide.md", null))
            .thenAnswer { throw CnbException.TooManyRequests(60) }
        model.refresh()
        advanceUntilIdle()

        assertEquals(UiState.Ready(guide), model.state.value.file)
        assertNotNull(model.state.value.fileRefreshError)
    }

    private fun entry(name: String, type: String = "blob") = TreeEntry(name = name, path = name, type = type)

    private fun directory(path: String, sha: String, vararg entries: TreeEntry) =
        RepoContent(type = "tree", path = path, sha = sha, entries = entries.toList())
}
