package dev.h1s97x.cnbpocket.ui.code

import android.app.Application
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.os.Looper
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.Branch
import dev.h1s97x.cnbpocket.core.model.RepoContent
import dev.h1s97x.cnbpocket.core.model.RepoFile
import dev.h1s97x.cnbpocket.core.model.RepoReadme
import dev.h1s97x.cnbpocket.core.model.TreeEntry
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.components.markdownHeadings
import dev.h1s97x.cnbpocket.ui.components.renderMarkdownBlocks
import dev.h1s97x.cnbpocket.ui.components.repositoryFileBaseUrl
import dev.h1s97x.cnbpocket.ui.theme.CnbPocketTheme
import java.io.File
import java.time.Duration
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CodeBrowserScreenTest {
    @get:Rule
    val compose = createComposeRule()
    private val session = CnbSession(CnbHost.CNB_COOL, 1)
    private val repo = "group/sample"
    private val repositories = mock(RepoRepository::class.java)

    private fun entry(name: String, path: String = name, type: String = "blob") =
        TreeEntry(name = name, path = path, type = type)

    private fun directory(path: String, vararg entries: TreeEntry) =
        RepoContent(type = "tree", path = path, sha = "sha-$path", entries = entries.toList())

    private fun createModel(
        root: RepoContent,
        rootReadme: RepoFile? = null,
        branches: List<Branch> = listOf(Branch("main"), Branch("dev")),
    ): CodeBrowserViewModel {
        runBlocking {
            `when`(repositories.branches(session, repo)).thenReturn(branches)
            `when`(repositories.contents(session, repo, "", null)).thenReturn(root)
            rootReadme?.let { `when`(repositories.file(session, repo, it.path, null)).thenReturn(it) }
        }
        return CodeBrowserViewModel(
            session = session,
            repoPath = repo,
            repositories = repositories,
            initialReadme = RepoReadme(root, rootReadme),
        )
    }

    private fun show(
        model: CodeBrowserViewModel,
        dark: Boolean = false,
        fontScale: Float = 1f,
        uriHandler: UriHandler? = null,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            val fallbackUriHandler = LocalUriHandler.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
                LocalUriHandler provides (uriHandler ?: fallbackUriHandler),
            ) {
                CnbPocketTheme(darkTheme = dark, dynamicColor = false) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        CodeBrowserContent(
                            session = session,
                            repoPath = repo,
                            viewModel = model,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val folder = if (name.startsWith("p2b-")) "build/p2b-screenshots" else "build/p2a-screenshots"
        val directory = File(folder).apply { mkdirs() }
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun directoryFilterOpensFileAndBreadcrumbRestoresDirectoryWithoutBackendFilter() = runBlocking<Unit> {
        val root = directory("", entry("docs", type = "tree"), entry("src", type = "tree"), entry("README.md"))
        val docs = directory(
            "docs",
            entry("guide.md", "docs/guide.md"),
            entry("nested", "docs/nested", type = "tree"),
        )
        val guide = RepoFile("docs/guide.md", 12, "# 指南\n正文")
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        `when`(repositories.file(session, repo, "docs/guide.md", null)).thenReturn(guide)
        val model = createModel(root, RepoFile("README.md", 4, "root"))
        show(model)

        compose.onNodeWithText("docs").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("根目录").assertIsDisplayed()
        compose.onNodeWithText("guide.md").assertIsDisplayed()
        capture("p2a-directory")

        compose.onNodeWithTag("directory-filter").performTextInput("guide")
        compose.waitForIdle()
        compose.onNodeWithText("仅筛选当前目录，不搜索子目录").assertIsDisplayed()
        compose.onNodeWithText("guide.md").assertIsDisplayed()
        compose.onNodeWithText("nested").assertDoesNotExist()

        compose.onNodeWithTag("directory-filter").performTextReplacement("zzz")
        compose.waitForIdle()
        compose.onNodeWithText("当前目录没有匹配「zzz」的文件。").assertIsDisplayed()

        compose.onNodeWithTag("directory-filter").performTextReplacement("guide")
        compose.waitForIdle()
        compose.onNodeWithText("guide.md").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("正文").assertIsDisplayed()
        compose.onNodeWithText("复制路径").performClick()
        val clipboard = RuntimeEnvironment.getApplication().getSystemService(ClipboardManager::class.java)
        assertEquals("docs/guide.md", clipboard.primaryClip?.getItemAt(0)?.text.toString())

        compose.onNode(hasText("docs") and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("清空目录筛选").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("nested").assertIsDisplayed()
    }

    @Test
    fun directoryListKeepsScrollPositionAcrossFileOpenAndClose() {
        val entries = (1..30).map { index ->
            val name = "note%02d.txt".format(index)
            entry(name, "note/$name")
        }
        val root = directory("", *entries.toTypedArray())
        val targetPath = "note/note20.txt"
        val file = RepoFile(targetPath, 4, "content")
        runBlocking {
            `when`(repositories.file(session, repo, targetPath, null)).thenReturn(file)
        }
        val model = createModel(root)
        show(model)

        compose.onNodeWithTag("directory-filter").assertIsDisplayed()
        compose.onNodeWithTag("directory-list").performScrollToNode(hasText("note20.txt"))
        compose.onNodeWithText("note20.txt").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("content").assertIsDisplayed()

        compose.onNode(hasText("根目录") and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("note20.txt").assertIsDisplayed()
        compose.onNodeWithText("note01.txt").assertDoesNotExist()
    }

    @Test
    fun missingPathAndEmptyDirectoryHaveDistinctPrompts() = runBlocking<Unit> {
        val root = directory("", entry("docs", type = "tree"), entry("empty", "empty", type = "tree"))
        `when`(repositories.contents(session, repo, "missing", null))
            .thenAnswer { throw CnbException.NotFound("missing") }
        `when`(repositories.contents(session, repo, "empty", null)).thenReturn(directory("empty"))
        val model = createModel(root)
        show(model)

        model.openDirectory("missing")
        compose.waitForIdle()
        compose.onNodeWithText("当前分支没有这个目录：missing").assertIsDisplayed()
        compose.onNodeWithText("回到根目录").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("empty").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("这个目录是空的。").assertIsDisplayed()
        compose.onNodeWithText("当前分支没有这个目录：missing").assertDoesNotExist()
    }

    @Test
    fun chineseAndSpacePathSupportsFileNavigationAndBreadcrumbBack() = runBlocking<Unit> {
        val root = directory("", entry("文档 资料", type = "tree"))
        val first = directory("文档 资料", entry("层 二", "文档 资料/层 二", type = "tree"))
        val second = directory("文档 资料/层 二", entry("说明 文件.md", "文档 资料/层 二/说明 文件.md"))
        val file = RepoFile("文档 资料/层 二/说明 文件.md", 8, "# 标题\n正文内容")
        `when`(repositories.contents(session, repo, "文档 资料", null)).thenReturn(first)
        `when`(repositories.contents(session, repo, "文档 资料/层 二", null)).thenReturn(second)
        `when`(repositories.file(session, repo, "文档 资料/层 二/说明 文件.md", null)).thenReturn(file)
        val model = createModel(root)
        show(model)

        compose.onNodeWithText("文档 资料").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("层 二").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("说明 文件.md").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("正文内容").assertIsDisplayed()

        compose.onNodeWithTag("breadcrumbs").performTouchInput { swipeRight() }
        compose.onNode(hasText("文档 资料") and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("层 二").assertIsDisplayed()
    }

    @Test
    fun branchPanelSearchesWithDebounceAndLoadsNextPageAfterFailure() = runBlocking<Unit> {
        val defaultBranches = (1..CodeBrowserViewModel.BRANCH_PAGE_SIZE).map { Branch("b-$it") }
        val firstPage = (1..CodeBrowserViewModel.BRANCH_PAGE_SIZE).map { Branch("feature/$it") }
        val secondPage = listOf(Branch("feature/51"))
        `when`(repositories.branches(session, repo, page = 1, query = "feature")).thenReturn(firstPage)
        `when`(repositories.branches(session, repo, page = 2, query = "feature"))
            .thenAnswer { throw CnbException.Network(RuntimeException("offline")) }
            .thenReturn(secondPage)
        val model = createModel(directory(""), branches = defaultBranches)
        show(model)

        compose.onNodeWithText("默认分支").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("选择分支").assertIsDisplayed()
        compose.onNodeWithText("当前").assertIsDisplayed()

        compose.onNodeWithTag("branch-search").performTextInput("feature")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(CodeBrowserViewModel.BRANCH_SEARCH_DEBOUNCE_MS + 100))
        compose.waitForIdle()
        compose.onNode(hasText("feature/1") and hasClickAction()).assertIsDisplayed()
        compose.onNodeWithText("b-1").assertDoesNotExist()
        capture("p2a-branch-picker")

        compose.onNodeWithTag("branch-list").performScrollToNode(hasText("加载更多"))
        compose.onNodeWithText("加载更多").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("加载更多失败").assertIsDisplayed()
        compose.onNodeWithTag("branch-list").performScrollToNode(hasText("feature/50"))
        compose.onNode(hasText("feature/50") and hasClickAction()).assertIsDisplayed()
        compose.onNodeWithTag("branch-list").performScrollToNode(hasText("点此重试"))
        compose.onNodeWithText("点此重试").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("branch-list").performScrollToNode(hasText("feature/51"))
        compose.onNode(hasText("feature/51") and hasClickAction()).assertIsDisplayed()
    }

    @Test
    fun longCodeFileUsesLazyChunksAndReachesTheEndWithLineNumbers() = runBlocking<Unit> {
        val lineCount = 5_000
        val text = (1..lineCount).joinToString("\n") { index -> "val value$index = compute($index) // line $index" }
        val longFile = RepoFile("src/Long.kt", text.length.toLong(), text, truncated = true)
        `when`(repositories.file(session, repo, "src/Long.kt", null)).thenReturn(longFile)
        val model = createModel(directory(""))
        show(model, dark = true)

        model.openFile("src/Long.kt")
        compose.waitForIdle()
        compose.onNodeWithTag("code-file").assertIsDisplayed()
        compose.onNodeWithText("val value1 = compute(1) // line 1", substring = true).assertIsDisplayed()
        compose.onNodeWithText("默认分支 · ${formatFileSize(text.length.toLong())} · 仅显示开头部分").assertIsDisplayed()
        capture("p2a-long-code-dark")

        compose.onNodeWithTag("code-file").performScrollToNode(hasText("val value5000 = compute(5000) // line 5000", substring = true))
        compose.waitForIdle()
        compose.onNodeWithText("val value5000 = compute(5000) // line 5000", substring = true).assertIsDisplayed()
        capture("p2a-long-code-end-dark")
        assertTrue(chunkCodeLines(text).size > 50)
        compose.onNodeWithTag("code-file").performScrollToNode(hasText("文件较大，只显示开头部分。"))
        compose.onNodeWithText("文件较大，只显示开头部分。").assertIsDisplayed()
    }

    @Test
    fun longCodeReaderSupportsFindJumpFontWrapAndCopy() = runBlocking<Unit> {
        val text = (1..5_000).joinToString("\n") { index ->
            when (index) {
                10 -> "val first = AlphaToken"
                4_999 -> "val last = alphatoken"
                else -> "val value$index = compute($index) // line $index"
            }
        }
        val file = RepoFile("src/Reader.kt", text.length.toLong(), text, truncated = true)
        `when`(repositories.file(session, repo, "src/Reader.kt", null)).thenReturn(file)
        val model = createModel(directory(""))
        show(model, dark = true)
        model.openFile("src/Reader.kt")
        compose.waitForIdle()

        compose.onNodeWithText("查找").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("输入关键字查找已载入内容").assertIsDisplayed()
        compose.onNodeWithTag("file-find").performTextInput("alphatoken")
        compose.waitForIdle()
        compose.onNodeWithText("第 1 / 2 个").assertIsDisplayed()
        compose.onNodeWithText("只搜索已载入部分").assertIsDisplayed()
        compose.onNodeWithText("val first = AlphaToken", substring = true).assertIsDisplayed()
        capture("p2b-code-find-dark")

        compose.onNodeWithText("下一个").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("第 2 / 2 个").assertIsDisplayed()
        compose.onNodeWithText("val last = alphatoken", substring = true).assertIsDisplayed()

        compose.onNodeWithText("下一个").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("第 1 / 2 个").assertIsDisplayed()
        compose.onNodeWithText("val first = AlphaToken", substring = true).assertIsDisplayed()

        compose.onNodeWithText("上一个").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("第 2 / 2 个").assertIsDisplayed()

        compose.onNodeWithContentDescription("关闭查找").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("file-find").assertDoesNotExist()

        compose.onNodeWithText("跳行").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("跳转到行").assertIsDisplayed()
        compose.onNodeWithTag("jump-line-input").performTextInput("5000")
        compose.onNodeWithText("跳转").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("val value5000 = compute(5000) // line 5000", substring = true).assertIsDisplayed()
        capture("p2b-code-jump-dark")

        compose.onNodeWithContentDescription("增大字号").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("字号 14").assertIsDisplayed()
        compose.onNodeWithContentDescription("减小字号").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("字号 13").assertIsDisplayed()

        compose.onNodeWithText("换行：关").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("换行：开").assertIsDisplayed()
        compose.onNodeWithTag("code-file")
            .performScrollToNode(hasText("val value5000 = compute(5000) // line 5000", substring = true))
        compose.waitForIdle()
        compose.onNodeWithText("val value5000 = compute(5000) // line 5000", substring = true).assertIsDisplayed()
        capture("p2b-code-wrap-dark")

        compose.onNodeWithText("复制内容").performScrollTo().performClick()
        compose.waitForIdle()
        val clipboard = RuntimeEnvironment.getApplication().getSystemService(ClipboardManager::class.java)
        assertEquals(text, clipboard.primaryClip?.getItemAt(0)?.text.toString())
    }

    @Test
    fun longMarkdownSupportsTocSourceToggleAnchorsAndRelativeLinks() = runBlocking<Unit> {
        val paragraphs = (1..120).joinToString("\n\n") { index ->
            "这是第 $index 个段落，用来拉开长文档的滚动距离，确保懒加载只组合当前视口附近的内容。"
        }
        val longText = "# 开头\n\n[打开指南](guide2.md)\n\n[跳到结尾](#结尾)\n\n$paragraphs\n\n## 结尾\n\n到达结尾段落。"
        val guide2Text = "# 指南二\n\n这是指南二内容\n\n[所在目录](./)"
        val root = directory("", entry("docs", type = "tree"))
        val docs = directory(
            "docs",
            entry("guide.md", "docs/guide.md"),
            entry("guide2.md", "docs/guide2.md"),
        )
        `when`(repositories.contents(session, repo, "docs", null)).thenReturn(docs)
        `when`(repositories.file(session, repo, "docs/guide.md", null))
            .thenReturn(RepoFile("docs/guide.md", longText.length.toLong(), longText))
        `when`(repositories.file(session, repo, "docs/guide2.md", null))
            .thenReturn(RepoFile("docs/guide2.md", guide2Text.length.toLong(), guide2Text))
        val model = createModel(root)
        show(model)
        model.openFile("docs/guide.md")
        compose.waitForIdle()

        compose.onNodeWithText("开头").assertIsDisplayed()
        compose.onNodeWithText("结尾").assertDoesNotExist()
        capture("p2b-markdown-long")

        compose.onNodeWithText("目录").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("标题目录").assertIsDisplayed()
        capture("p2b-markdown-toc-dialog")
        val headings = markdownHeadings(renderMarkdownBlocks(longText).blocks)
        val ending = headings.first { it.text == "结尾" }
        compose.onNodeWithTag("toc-item-${ending.blockIndex}").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("结尾").assertIsDisplayed()
        compose.onNodeWithText("到达结尾段落。").assertIsDisplayed()
        capture("p2b-markdown-end")

        compose.onNodeWithTag("markdown-file").performScrollToNode(hasText("跳到结尾"))
        compose.onNodeWithText("跳到结尾").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("结尾").assertIsDisplayed()

        compose.onNodeWithTag("markdown-file").performScrollToNode(hasText("打开指南"))
        compose.onNodeWithText("源码").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("# 开头", substring = true).assertIsDisplayed()
        compose.onNodeWithText("渲染").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("开头").assertIsDisplayed()

        compose.onNodeWithText("打开指南").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("这是指南二内容").assertIsDisplayed()

        compose.onNodeWithText("所在目录").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("guide.md").assertIsDisplayed()
        compose.onNodeWithText("guide2.md").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp")
    fun wideMarkdownTableAndCodeRemainReadableOnSmallScreenWithLargeFont() = runBlocking<Unit> {
        val markdown = "# 小屏阅读\n\n" +
            "| 模块 | 说明 | 负责人 | 状态 |\n" +
            "| --- | --- | --- | --- |\n" +
            "| cnb-pocket | 面向移动端的 CNB 客户端，支持仓库浏览与动态 | h1s97x | 稳定迭代 |\n\n" +
            "```kotlin\n" +
            "val veryLongCodeLine = listOf(\"alpha\", \"beta\", \"gamma\", \"delta\", \"epsilon\", \"zeta\").joinToString(\" | \") { it.uppercase() }\n" +
            "```"
        `when`(repositories.file(session, repo, "docs/Wide.md", null))
            .thenReturn(RepoFile("docs/Wide.md", markdown.length.toLong(), markdown))
        val model = createModel(directory(""))
        show(model, fontScale = 1.5f)
        model.openFile("docs/Wide.md")
        compose.waitForIdle()

        compose.onNodeWithText("小屏阅读").assertIsDisplayed()
        compose.onNodeWithText("cnb-pocket", substring = true).assertIsDisplayed()
        compose.onNodeWithText("veryLongCodeLine", substring = true).assertIsDisplayed()
        capture("p2b-markdown-small-large-font")
        compose.onNodeWithText("veryLongCodeLine", substring = true).performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("veryLongCodeLine", substring = true).assertIsDisplayed()
        capture("p2b-markdown-small-scrolled")
    }

    @Test
    fun emptyAndUnsupportedFilesExplainStateAndOpenRawFileInBrowser() = runBlocking<Unit> {
        val opened = mutableListOf<String>()
        val root = directory("", entry("empty.txt"), entry("blob.bin"), entry("lfs.bin"), entry("big.txt"))
        val empty = RepoFile("empty.txt", 0, "")
        val blob = RepoFile("blob.bin", 4, null, unsupportedReason = "看起来是二进制文件，暂不支持预览。")
        val lfs = RepoFile("lfs.bin", 2048, null, unsupportedReason = "这是 LFS 文件，暂不支持预览。")
        val big = RepoFile("big.txt", 600_000, null, unsupportedReason = "文件超过 512 KB，暂不支持预览。")
        `when`(repositories.file(session, repo, "empty.txt", null)).thenReturn(empty)
        `when`(repositories.file(session, repo, "blob.bin", null)).thenReturn(blob)
        `when`(repositories.file(session, repo, "lfs.bin", null)).thenReturn(lfs)
        `when`(repositories.file(session, repo, "big.txt", null)).thenReturn(big)
        val model = createModel(root)
        show(
            model,
            uriHandler = object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            },
        )

        model.openFile("empty.txt")
        compose.waitForIdle()
        compose.onNodeWithText("这个文件是空的。").assertIsDisplayed()
        compose.onNodeWithText("在浏览器打开原始文件").assertDoesNotExist()
        capture("p2b-empty-file")

        model.openFile("blob.bin")
        compose.waitForIdle()
        compose.onNodeWithText(blob.unsupportedReason!!).assertIsDisplayed()
        compose.onNodeWithText("应用内只直接阅读文本内容，可以到浏览器查看原始文件。").assertIsDisplayed()
        compose.onNodeWithText("在浏览器打开原始文件").performClick()
        compose.waitForIdle()
        assertEquals(repositoryFileBaseUrl(session.host.webBase, repo, null, "blob.bin"), opened.last())
        capture("p2b-unsupported-file")

        model.openFile("lfs.bin")
        compose.waitForIdle()
        compose.onNodeWithText(lfs.unsupportedReason!!).assertIsDisplayed()
        compose.onNodeWithText("在浏览器打开原始文件").performClick()
        compose.waitForIdle()
        assertEquals(repositoryFileBaseUrl(session.host.webBase, repo, null, "lfs.bin"), opened.last())

        model.openFile("big.txt")
        compose.waitForIdle()
        compose.onNodeWithText(big.unsupportedReason!!).assertIsDisplayed()
        compose.onNodeWithText("在浏览器打开原始文件").performClick()
        compose.waitForIdle()
        assertEquals(repositoryFileBaseUrl(session.host.webBase, repo, null, "big.txt"), opened.last())
    }

    @Test
    fun refreshingOpenFileKeepsScrollPositionAndShowsUpdatedContent() = runBlocking<Unit> {
        val original = (1..2_000).joinToString("\n") { index ->
            "val value$index = compute($index) // line $index"
        }
        val updated = original.replace(
            "val value1000 = compute(1000) // line 1000",
            "val value1000 = compute(1000) // refreshed line 1000",
        )
        `when`(repositories.file(session, repo, "src/Position.kt", null))
            .thenReturn(RepoFile("src/Position.kt", original.length.toLong(), original))
            .thenReturn(RepoFile("src/Position.kt", updated.length.toLong(), updated))
        val model = createModel(directory(""))
        show(model)
        model.openFile("src/Position.kt")
        compose.waitForIdle()

        compose.onNodeWithTag("code-file")
            .performScrollToNode(hasText("val value1000 = compute(1000) // line 1000", substring = true))
        compose.waitForIdle()
        compose.onNodeWithText("val value1000 = compute(1000) // line 1000", substring = true).assertIsDisplayed()

        compose.onNodeWithContentDescription("刷新").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("refreshed line 1000", substring = true).assertIsDisplayed()
        capture("p2b-refresh-position")
    }
}
