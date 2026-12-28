package dev.h1s97x.cnbpocket.ui.repository

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.RepoCard
import dev.h1s97x.cnbpocket.core.model.RepoContent
import dev.h1s97x.cnbpocket.core.model.RepoFile
import dev.h1s97x.cnbpocket.core.model.RepoReadme
import dev.h1s97x.cnbpocket.core.model.TreeEntry
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.components.repositoryFileBaseUrl
import dev.h1s97x.cnbpocket.ui.components.resolveMarkdownLink
import dev.h1s97x.cnbpocket.ui.theme.CnbPocketTheme
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RepositoryDetailScreenTest {
    @get:Rule
    val compose = createComposeRule()
    private val session = CnbSession(CnbHost.CNB_COOL, 1)
    private val repo = RepoCard("group/sample", "sample", description = "一个用于阅读与代码浏览的示例仓库。", language = "Kotlin", starCount = 42)
    private val root = RepoContent(type = "tree")
    private val file = RepoFile("README.md", 100, "# 原生阅读\n\n在概览直接查看 README，不必先进入目录。")
    private val state = RepositoryUiState(UiState.Ready(repo), UiState.Ready(RepoReadme(root, file)))
    private var repositoryRefreshes = 0
    private var readmeRefreshes = 0
    private var backClicks = 0
    private var opened = ""

    private fun showOverview(current: RepositoryUiState = state, fontScale: Float = 1f, dark: Boolean = false) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                CnbPocketTheme(darkTheme = dark, dynamicColor = false) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        RepositoryOverviewContent(
                            session = session,
                            repoPath = repo.path,
                            state = current,
                            onRefreshRepository = { repositoryRefreshes++ },
                            onRefreshReadme = { readmeRefreshes++ },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    private fun shellRepository(): RepoRepository = mock(RepoRepository::class.java).also { repositories ->
        runBlocking {
            `when`(repositories.repository(session, repo.path)).thenReturn(repo)
            `when`(repositories.readme(session, repo.path)).thenReturn(RepoReadme(root, file))
            `when`(repositories.branches(session, repo.path)).thenReturn(emptyList())
            listOf("open", "closed", "all").forEach { filter ->
                `when`(repositories.issues(session, repo.path, state = filter, page = 1, pageSize = 30)).thenReturn(emptyList())
                `when`(repositories.pulls(session, repo.path, state = filter, page = 1, pageSize = 30)).thenReturn(emptyList())
            }
        }
    }

    private fun showShell(
        repositories: RepoRepository = shellRepository(),
        fontScale: Float = 1f,
        dark: Boolean = false,
        initialTab: RepositoryTab = RepositoryTab.OVERVIEW,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                CnbPocketTheme(darkTheme = dark, dynamicColor = false) {
                    RepositoryScreen(
                        session = session,
                        repoPath = repo.path,
                        repositories = repositories,
                        onBack = { backClicks++ },
                        onOpenBuilds = { opened = "builds" },
                        onOpenReleases = { opened = "releases" },
                        onOpenWorkDetail = { _, number -> opened = "work-$number" },
                        onCreateIssue = { opened = "create" },
                        initialTab = initialTab,
                    )
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val directory = File("build/p1-screenshots").apply { mkdirs() }
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tab(label: String) = compose.onNode(hasText(label) and hasClickAction())

    @Test
    fun overviewDirectlyRendersReadmeAndKeepsRefreshActions() {
        showOverview()
        compose.onNodeWithText("原生阅读").assertIsDisplayed()
        compose.onNodeWithText("刷新 README").performClick()
        assertEquals(1, readmeRefreshes)
        assertEquals(0, repositoryRefreshes)
        capture("repository-overview")
    }

    @Test
    fun repositoryTabsSwitchInPlaceAndMoreKeepsBuildsAndReleases() = runBlocking<Unit> {
        showShell()
        tab("概览").assertIsSelected()
        compose.onNodeWithText("原生阅读").assertIsDisplayed()

        tab("代码").performClick()
        tab("代码").assertIsSelected()
        compose.onNodeWithText("根目录").assertIsDisplayed()
        capture("repository-code-directory")

        tab("Issues").performClick()
        tab("Issues").assertIsSelected()
        compose.onNodeWithText("这里还没有Issue。").assertIsDisplayed()
        capture("repository-work-issues")

        tab("PR").performClick()
        tab("PR").assertIsSelected()
        compose.onNodeWithText("这里还没有Pull request。").assertIsDisplayed()
        capture("repository-work-pr")

        tab("概览").performClick()
        compose.onNodeWithText("原生阅读").assertIsDisplayed()
        capture("repository-tabs-overview")

        compose.onNodeWithContentDescription("更多").performClick()
        compose.onNodeWithText("构建与流水线").performClick()
        assertEquals("builds", opened)

        compose.onNodeWithContentDescription("更多").performClick()
        compose.onNodeWithText("Releases").performClick()
        assertEquals("releases", opened)
    }

    @Test
    fun failedMetadataDoesNotBlockReadmeAndRetryOnlyReloadsMetadata() {
        showOverview(state.copy(repository = UiState.Failed(CnbException.Forbidden(null, "repo:r"))))
        compose.onNodeWithText("原生阅读").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("重试").performScrollTo().performClick()
        assertEquals(1, repositoryRefreshes)
        assertEquals(0, readmeRefreshes)
    }

    @Test
    fun failedReadmeDoesNotBlockMetadataAndHasItsOwnRetry() {
        showOverview(state.copy(readme = UiState.Failed(CnbException.TooManyRequests(60))))
        compose.onNodeWithText(repo.description!!).assertIsDisplayed()
        compose.onNodeWithText("重试").performScrollTo().performClick()
        assertEquals(1, readmeRefreshes)
        assertEquals(0, repositoryRefreshes)
        capture("repository-readme-error")
    }

    @Test
    fun missingReadmeIsAnEmptyStateRatherThanAnError() {
        showOverview(state.copy(readme = UiState.Ready(RepoReadme(root, null))))
        compose.onNodeWithText("默认分支的根目录没有 README，可进入代码与文件继续浏览。").assertIsDisplayed()
        compose.onNodeWithText("重试").assertDoesNotExist()
    }

    @Test
    fun plainReadmePreservesTextAndDoesNotInterpretMarkdown() {
        val plain = file.copy(path = "README.txt", text = "# 这是普通文本\n**保持原样**")
        showOverview(state.copy(readme = UiState.Ready(RepoReadme(root, plain))))
        compose.onNodeWithText("# 这是普通文本\n**保持原样**").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp")
    fun smallScreenLargeFontKeepsReadmeAndShellActionsReachable() = runBlocking<Unit> {
        showShell(fontScale = 1.5f)
        compose.onNodeWithText("原生阅读").performScrollTo().assertIsDisplayed()
        capture("repository-overview-small-large-font")
        tab("代码").performClick()
        tab("代码").assertIsSelected()
        compose.onNodeWithContentDescription("更多").performClick()
        compose.onNodeWithText("Releases").performClick()
        assertEquals("releases", opened)
    }

    @Test
    fun darkThemeAndFailedRefreshKeepPreviousReadmeVisible() {
        showOverview(
            state.copy(readmeRefreshError = CnbException.TooManyRequests(60)),
            dark = true,
        )
        compose.onNodeWithText("README 刷新失败，保留上次内容。").assertIsDisplayed()
        compose.onNodeWithText("原生阅读").performScrollTo().assertIsDisplayed()
        capture("repository-overview-dark-refresh-error")
        compose.onNodeWithText("重试 README").performScrollTo().performClick()
        assertEquals(1, readmeRefreshes)
        assertEquals(0, repositoryRefreshes)
    }

    @Test
    fun unsupportedReadmeExplainsPreviewLimitWithoutPretendingItIsMissing() {
        val unsupported = file.copy(text = null, unsupportedReason = "这是 LFS 文件，暂不支持预览。")
        showOverview(state.copy(readme = UiState.Ready(RepoReadme(root, unsupported))))
        compose.onNodeWithText("这是 LFS 文件，暂不支持预览。").assertIsDisplayed()
        compose.onNodeWithText("默认分支的根目录没有 README，可进入代码与文件继续浏览。").assertDoesNotExist()
    }

    @Test
    fun metadataRefreshErrorKeepsRepositoryAndReadmeAvailable() {
        showOverview(state.copy(repositoryRefreshError = CnbException.TooManyRequests(60)))
        compose.onNodeWithText(repo.description!!).assertIsDisplayed()
        compose.onNodeWithText("原生阅读").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("重试仓库信息").performScrollTo().performClick()
        assertEquals(1, repositoryRefreshes)
        assertEquals(0, readmeRefreshes)
    }

    @Test
    fun relativeLinksResolveWithRepositoryRefAndFileDirectoryWithoutLosingEncoding() {
        val base = repositoryFileBaseUrl("https://cnb.cool", "group/sample", "feature/docs", "docs/使用说明.md")
        assertEquals("https://cnb.cool/group/sample/-/git/raw/feature%2Fdocs/docs/%E4%BD%BF%E7%94%A8%E8%AF%B4%E6%98%8E.md", base)
        assertEquals("https://cnb.cool/group/sample/-/git/raw/feature%2Fdocs/examples/demo.md", resolveMarkdownLink("../examples/demo.md", base))
        assertEquals("https://cnb.cool/group/sample/-/git/raw/HEAD/README.md", repositoryFileBaseUrl("https://cnb.cool/", "group/sample", null, "README.md"))
    }

    @Test
    fun overviewReadmeRelativeLinkSwitchesToCodeAndOpensTarget() = runBlocking<Unit> {
        val linkFile = RepoFile("README.md", 40, "# 概览\n\n[打开指南](docs/guide.md)")
        val rootWithDocs = RepoContent(
            type = "tree",
            path = "",
            sha = "root",
            entries = listOf(
                TreeEntry(name = "docs", path = "docs", type = "tree"),
                TreeEntry(name = "guide.md", path = "docs/guide.md", type = "blob"),
            ),
        )
        val docs = RepoContent(
            type = "tree",
            path = "docs",
            sha = "docs",
            entries = listOf(TreeEntry(name = "guide.md", path = "docs/guide.md", type = "blob")),
        )
        val guide = RepoFile("docs/guide.md", 12, "# 指南\n\n正文内容")
        val repositories = mock(RepoRepository::class.java).also {
            `when`(it.repository(session, repo.path)).thenReturn(repo)
            `when`(it.readme(session, repo.path)).thenReturn(RepoReadme(root, linkFile))
            `when`(it.branches(session, repo.path)).thenReturn(emptyList())
            `when`(it.contents(session, repo.path, "", null)).thenReturn(rootWithDocs)
            `when`(it.contents(session, repo.path, "docs", null)).thenReturn(docs)
            `when`(it.file(session, repo.path, "docs/guide.md", null)).thenReturn(guide)
        }
        showShell(repositories = repositories)

        compose.onNodeWithText("打开指南").performScrollTo().performClick()
        compose.waitForIdle()

        tab("代码").assertIsSelected()
        compose.onNodeWithText("正文内容").assertIsDisplayed()
    }
}
