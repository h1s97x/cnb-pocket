package dev.h1s97x.cnbpocket.ui.nav

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import dev.h1s97x.cnbpocket.AppContainer
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.store.RecentRepoStore
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import dev.h1s97x.cnbpocket.core.model.BuildLogsResult
import dev.h1s97x.cnbpocket.core.model.CnbUser
import dev.h1s97x.cnbpocket.core.model.RankLanguageList
import dev.h1s97x.cnbpocket.core.model.RankResult
import dev.h1s97x.cnbpocket.core.model.RepoCard
import dev.h1s97x.cnbpocket.core.model.RepoContent
import dev.h1s97x.cnbpocket.core.model.TreeEntry
import dev.h1s97x.cnbpocket.core.model.RepoFile
import dev.h1s97x.cnbpocket.core.model.RepoReadme
import dev.h1s97x.cnbpocket.data.repo.ActivityFeed
import dev.h1s97x.cnbpocket.data.repo.ActivityRepository
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.data.repo.PublicRepoRepository
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.data.repo.DownloadManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import dev.h1s97x.cnbpocket.ui.theme.CnbPocketTheme
import java.io.File
import java.time.LocalDateTime
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.never
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlinx.coroutines.runBlocking

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppNavHostTest {
    @get:Rule
    val compose = createComposeRule()

    private val host = CnbHost.CNB_COOL
    private val sessions = SessionManager(host, StoredTokens("test-only-token", username = "alice"), { _, _ -> }, {})
    private val session = requireNotNull(sessions.current())
    private val container = mock(AppContainer::class.java)
    private val auth = mock(AuthRepository::class.java)
    private val feed = mock(FeedRepository::class.java)
    private val repositories = mock(RepoRepository::class.java)
    private val activity = mock(ActivityRepository::class.java)
    private val downloads = mock(DownloadManager::class.java)
    private val repos = (1..30).map { RepoCard("group/repo-$it", "repo-$it", description = "Repository $it", language = "Kotlin") }
    private lateinit var back: OnBackPressedDispatcher

    @Before
    fun prepare() = runBlocking<Unit> {
        `when`(container.sessions).thenReturn(sessions)
        `when`(container.auth).thenReturn(auth)
        `when`(container.feed).thenReturn(feed)
        `when`(container.repos).thenReturn(repositories)
        `when`(container.activity).thenReturn(activity)
        `when`(container.downloads).thenReturn(downloads)
        `when`(container.recentRepos).thenReturn(mock(RecentRepoStore::class.java))
        `when`(downloads.tasks).thenReturn(MutableStateFlow(emptyList()))
        `when`(auth.host).thenReturn(host)
        `when`(auth.username()).thenAnswer { sessions.snapshot()?.tokens?.username }
        `when`(auth.currentUser()).thenReturn(Result.success(CnbUser("alice", nickname = "Alice")))
        `when`(feed.myRepos(session)).thenReturn(repos)
        `when`(feed.starredRepos(session)).thenReturn(repos)
        `when`(feed.rank(session, FeedRepository.RankPeriod.DAILY)).thenReturn(RankResult(listOf(RepoCard("group/daily", "daily"))))
        `when`(feed.rank(session, FeedRepository.RankPeriod.WEEKLY)).thenReturn(RankResult(listOf(RepoCard("group/weekly", "weekly"))))
        `when`(feed.rankLanguages(session, FeedRepository.RankPeriod.DAILY)).thenReturn(RankLanguageList(listOf("Kotlin", "Go")))
        `when`(feed.rankLanguages(session, FeedRepository.RankPeriod.WEEKLY)).thenReturn(RankLanguageList())
        `when`(repositories.repository(session, "group/repo-1")).thenReturn(repos.first())
        `when`(repositories.readme(session, "group/repo-1")).thenReturn(RepoReadme(RepoContent(type = "tree"), null))
        `when`(repositories.branches(session, "group/repo-1")).thenReturn(emptyList())
        listOf("open", "closed", "all").forEach { filter ->
            `when`(repositories.issues(session, "group/repo-1", state = filter, page = 1, pageSize = 30)).thenReturn(emptyList())
            `when`(repositories.pulls(session, "group/repo-1", state = filter, page = 1, pageSize = 30)).thenReturn(emptyList())
        }
        `when`(repositories.buildHistory(session, "group/repo-1")).thenReturn(BuildLogsResult())
        `when`(repositories.releases(session, "group/repo-1")).thenReturn(emptyList())
        val now = LocalDateTime.of(2026, 12, 18, 9, 0)
        `when`(activity.feedProgress(session, "alice", 6)).thenReturn(flowOf(ActivityFeed(emptyList(), emptyList(), emptyList(), now.minusHours(6), now, 1L, true, 0)))
    }

    private fun show(
        fontScale: Float = 1f,
        oauthCallback: String? = null,
        onHandled: () -> Unit = {},
        publicRepos: PublicRepoRepository = PublicRepoRepository { error("unexpected public readme request") },
        uriHandler: UriHandler? = null,
    ) {
        val callback = mutableStateOf(oauthCallback)
        compose.setContent {
            back = requireNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
                LocalUriHandler provides (uriHandler ?: LocalUriHandler.current),
            ) {
                CnbPocketTheme(dynamicColor = false) {
                    AppNavHost(
                        container = container,
                        oauthCallback = callback.value,
                        onOAuthCallbackHandled = { callback.value = null; onHandled() },
                        publicRepos = publicRepos,
                    )
                }
            }
        }
    }

    private fun tab(label: String) = compose.onNode(hasText(label) and hasClickAction())

    private fun verticalScrollable() = compose.onNode(
        hasScrollAction() and SemanticsMatcher("vertical") { SemanticsProperties.VerticalScrollAxisRange in it.config },
    )

    @Test
    fun rootsKeepFiltersScrollAndRankingPeriod() = runBlocking<Unit> {
        show()
        tab("仓库").assertIsSelected()
        compose.onNodeWithText("已 Star").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("repo-20"))
        compose.onNodeWithText("repo-20").assertIsDisplayed()
        tab("探索").performClick()
        compose.onNodeWithText("本周").performClick()
        compose.onNodeWithText("weekly").assertIsDisplayed()
        tab("我的").performClick()
        compose.onNodeWithText("我的 Issue").performScrollTo().assertIsDisplayed()
        tab("探索").performClick()
        compose.onNodeWithText("本周").assertIsSelected()
        compose.onNodeWithText("weekly").assertIsDisplayed()
        tab("仓库").performClick()
        compose.onNodeWithText("repo-20").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("已 Star"))
        compose.onNodeWithText("已 Star").assertIsSelected()
        verify(feed, times(1)).starredRepos(session)
        verify(feed, times(1)).rank(session, FeedRepository.RankPeriod.WEEKLY)
    }

    @Test
    fun detailHidesTabsAndBackReturnsToRepositoryRoot() {
        show()
        compose.onNodeWithText("repo-1").performScrollTo().performClick()
        tab("仓库").assertDoesNotExist()
        tab("动态").assertDoesNotExist()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("仓库").assertIsSelected()
        compose.onNodeWithText("repo-1").assertIsDisplayed()
    }

    @Test
    fun existingRepositoryWorkRoutesRemainReachable() {
        show()
        compose.onNodeWithText("repo-1").performScrollTo().performClick()
        listOf("Issues", "PR").forEach { label ->
            tab(label).performClick()
            tab("仓库").assertDoesNotExist()
            tab(label).assertIsSelected()
            val empty = if (label == "Issues") "这里还没有Issue。" else "这里还没有Pull request。"
            compose.onNodeWithText(empty).assertIsDisplayed()
            compose.onNodeWithContentDescription("返回").performClick()
            tab("概览").assertIsSelected()
        }
        listOf("构建与流水线", "Releases").forEach { label ->
            compose.onNodeWithContentDescription("更多").performClick()
            compose.onNodeWithText(label).performClick()
            tab("仓库").assertDoesNotExist()
            compose.onNodeWithContentDescription("返回").performClick()
            tab("概览").assertIsSelected()
        }
    }

    @Test
    fun repositoryTabsKeepFiltersAndMoreReturnsToOriginalTab() = runBlocking<Unit> {
        show()
        compose.onNodeWithText("repo-1").performScrollTo().performClick()
        tab("Issues").performClick()
        compose.onNodeWithText("已关闭").performClick().assertIsSelected()
        tab("PR").performClick()
        compose.onNodeWithText("全部").performClick().assertIsSelected()
        tab("Issues").performClick()
        compose.onNodeWithText("已关闭").assertIsSelected()
        tab("PR").performClick()
        compose.onNodeWithText("全部").assertIsSelected()
        compose.onNodeWithContentDescription("更多").performClick()
        compose.onNodeWithText("构建与流水线").performClick()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("PR").assertIsSelected()
        compose.onNodeWithText("全部").assertIsSelected()
        compose.onNodeWithContentDescription("更多").performClick()
        compose.onNodeWithText("Releases").performClick()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("PR").assertIsSelected()
        verify(repositories, times(1)).repository(session, "group/repo-1")
    }

    @Test
    fun codeBackClosesFileThenDirectoryThenRepository() = runBlocking<Unit> {
        val path = "group/repo-1"
        `when`(repositories.branches(session, path)).thenReturn(emptyList())
        `when`(repositories.readme(session, path)).thenReturn(
            RepoReadme(RepoContent(type = "tree", entries = listOf(TreeEntry("src", "src", type = "tree"))), null),
        )
        `when`(repositories.contents(session, path, path = "")).thenReturn(
            RepoContent(type = "tree", entries = listOf(TreeEntry("src", "src", type = "tree"))),
        )
        `when`(repositories.contents(session, path, path = "src")).thenReturn(
            RepoContent(type = "tree", entries = listOf(TreeEntry("Main.kt", "src/Main.kt", type = "blob"))),
        )
        `when`(repositories.file(session, path, "src/Main.kt")).thenReturn(RepoFile("src/Main.kt", 12, "sample text"))
        show()
        compose.onNodeWithText("repo-1").performScrollTo().performClick()
        tab("代码").performClick()
        compose.onNodeWithText("src").performClick()
        compose.onNodeWithText("Main.kt").performClick()
        compose.onNodeWithText("sample text").assertIsDisplayed()
        capture("code-file")
        compose.onNodeWithContentDescription("返回").performClick()
        compose.onNodeWithText("sample text").assertDoesNotExist()
        compose.onNodeWithText("Main.kt").assertIsDisplayed()
        compose.onNodeWithContentDescription("返回").performClick()
        compose.onNodeWithText("src").assertIsDisplayed()
        tab("代码").assertIsSelected()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("概览").assertIsSelected()
        tab("仓库").assertDoesNotExist()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("仓库").assertIsSelected()
    }

    @Test
    fun readmeToCodeAndBackKeepsReadingAndRepositoryListPosition() = runBlocking<Unit> {
        val path = "group/repo-20"
        val root = RepoContent(type = "tree", entries = listOf(TreeEntry("src", "src", type = "tree")))
        val text = (1..20).joinToString("\n\n") { "阅读段落 $it：仓库的使用方法与说明。" } + "\n\n# 阅读终点"
        `when`(repositories.repository(session, path)).thenReturn(repos[19])
        `when`(repositories.readme(session, path)).thenReturn(RepoReadme(root, RepoFile("README.md", 2000, text)))
        `when`(repositories.branches(session, path)).thenReturn(emptyList())
        show()
        verticalScrollable().performScrollToNode(hasText("repo-20"))
        compose.onNodeWithText("repo-20").performClick()
        verticalScrollable().performScrollToNode(hasText("阅读终点"))
        compose.onNodeWithText("阅读终点").assertIsDisplayed()
        tab("代码").performClick()
        compose.onNodeWithText("src").assertIsDisplayed()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("概览").assertIsSelected()
        compose.onNodeWithText("阅读终点").assertIsDisplayed()
        capture("p1-overview-reading-return")
        compose.onNodeWithContentDescription("返回").performClick()
        compose.onNodeWithText("repo-20").assertIsDisplayed()
        verify(repositories, times(1)).readme(session, path)
        verify(repositories, never()).contents(session, path, path = "")
        verify(repositories, never()).file(session, path, "README.md")
    }

    @Test
    fun myDownloadsRemainsReachable() {
        show()
        tab("我的").performClick()
        compose.onNodeWithText("下载记录与清理").performScrollTo().performClick()
        compose.onNodeWithText("下载记录").assertIsDisplayed()
        tab("我的").assertDoesNotExist()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("我的").assertIsSelected()
    }

    @Test
    fun myAboutRouteReturnsToMyRoot() {
        show()
        tab("我的").performClick()
        compose.onNodeWithText("关于与许可（隐私说明、第三方组件）").performScrollTo().performClick()
        tab("我的").assertDoesNotExist()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("我的").assertIsSelected()
    }

    @Test
    fun activityWaitsForLegacyIdentityThenBindsCorrectAccount() = runBlocking<Unit> {
        sessions.replaceTokens(requireNotNull(sessions.snapshot()), StoredTokens("test-only-token"))
        val error = CnbException.Forbidden(null, "account-profile:r", "test-trace")
        `when`(auth.currentUser()).thenReturn(Result.failure(error))
        show()
        tab("动态").performClick()
        compose.onNodeWithText("重试账号信息").assertIsDisplayed()
        verifyNoInteractions(activity)
        `when`(auth.currentUser()).thenAnswer {
            sessions.recordUsername(session, "alice")
            Result.success(CnbUser("alice"))
        }
        compose.onNodeWithText("重试账号信息").performClick()
        compose.waitForIdle()
        verify(activity).feedProgress(session, "alice", 6)
        tab("动态").assertIsSelected()
        compose.onNodeWithText("重试账号信息").assertDoesNotExist()
    }

    @Test
    fun accountSwitchResetsRootsAndOldAccountFilters() = runBlocking<Unit> {
        show()
        compose.onNodeWithText("已 Star").performClick()
        tab("探索").performClick()
        val next = requireNotNull(sessions.activate(host, StoredTokens("test-only-bob", username = "bob"), sessions.beginLogin()))
        `when`(auth.currentUser()).thenReturn(Result.success(CnbUser("bob")))
        `when`(feed.myRepos(next)).thenReturn(emptyList())
        compose.waitForIdle()
        tab("仓库").assertIsSelected()
        compose.onNodeWithText("我拥有的").assertIsSelected()
        compose.onNodeWithText("当前账号下没有可见的自有仓库。").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp")
    fun smallScreenLargeFontKeepsRootsReachable() {
        show(fontScale = 1.5f)
        tab("仓库").assertIsDisplayed()
        tab("动态").assertIsDisplayed()
        tab("探索").assertIsDisplayed().performClick()
        compose.onNodeWithText("daily").performScrollTo().assertIsDisplayed()
        capture("small-font-explore")
        tab("我的").assertIsDisplayed().performClick()
        compose.onNodeWithText("我的 Issue").performScrollTo().assertIsDisplayed()
        capture("small-font-mine")
    }

    @Test
    fun capturesStageScreensAndSystemBackReturnsHome() {
        show()
        capture("repositories")
        tab("探索").performClick()
        compose.onNodeWithText("daily").assertIsDisplayed()
        capture("explore")
        tab("我的").performClick()
        capture("mine")
        tab("动态").performClick()
        capture("activity")
        compose.runOnIdle { back.onBackPressed() }
        tab("仓库").assertIsSelected()
    }

    @Test
    fun firstLaunchExploresWithoutCallingAuthenticatedApis() = runBlocking<Unit> {
        sessions.signOut()
        show()
        tab("探索").assertIsSelected()
        compose.onNodeWithText("公开项目，随手探索").assertIsDisplayed()
        compose.onNodeWithText("热门公开项目").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("使用 CNB 授权登录").assertDoesNotExist()
        compose.onNodeWithText("访问令牌").assertDoesNotExist()
        verify(auth, never()).currentUser()
        verifyNoInteractions(feed, repositories, activity, downloads)
        capture("guest-explore")
    }

    @Test
    fun guestNativeExampleReadsPublicReadmeAndBackReturnsToExplore() {
        sessions.signOut()
        var requested = ""
        val publicRepos = PublicRepoRepository { url ->
            requested = url
            "# 官方示例\n\n原生正文"
        }
        show(publicRepos = publicRepos)
        compose.onNodeWithText("官方示例仓库").performScrollTo().performClick()
        tab("探索").assertDoesNotExist()
        compose.onNodeWithText("原生正文").assertIsDisplayed()
        assertEquals("https://cnb.cool/examples/showcase/-/git/raw/HEAD/README.md", requested)
        compose.onNodeWithContentDescription("返回").performClick()
        tab("探索").assertIsSelected()
    }

    @Test
    fun guestRootsPromptInContextAndAboutRemainsAvailable() = runBlocking<Unit> {
        sessions.signOut()
        show()
        tab("仓库").performClick().assertIsSelected()
        compose.onNodeWithText("登录 CNB").assertIsDisplayed()
        compose.onNodeWithText("先探索公开项目").performClick()
        tab("探索").assertIsSelected()
        tab("动态").performClick().assertIsSelected()
        compose.onNodeWithText("登录 CNB").assertIsDisplayed()
        tab("我的").performClick().assertIsSelected()
        compose.onNodeWithText("尚未登录").assertIsDisplayed()
        capture("guest-mine")
        compose.onNodeWithText("关于与许可（隐私说明、第三方组件）").performScrollTo().performClick()
        tab("我的").assertDoesNotExist()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("我的").assertIsSelected()
        verify(auth, never()).currentUser()
        verifyNoInteractions(feed, repositories, activity, downloads)
    }

    @Test
    fun unconfiguredOAuthNeverShowsDisabledAuthorizationOrClientIdField() {
        sessions.signOut()
        show()
        compose.onNodeWithText("登录", substring = false).performClick()
        tab("探索").assertDoesNotExist()
        compose.onNodeWithText("使用 CNB 授权登录").assertDoesNotExist()
        compose.onNode(hasText("Client ID", substring = true) and hasSetTextAction()).assertDoesNotExist()
        compose.onNodeWithText("当前构建没有配置可用的 CNB 应用授权身份", substring = true).assertIsDisplayed()
        capture("guest-login")
        compose.onNodeWithText("高级方式（访问令牌 / 企业实例）").performScrollTo().performClick()
        compose.onNodeWithText("登录", substring = false).performScrollTo().assertIsEnabled()
        compose.onNodeWithText("暂不登录，继续浏览").performScrollTo().performClick()
        tab("探索").assertIsSelected()
        assertNull(sessions.current())
    }

    @Test
    fun loginBackAndSystemBackReturnToOriginatingGuestRoot() {
        sessions.signOut()
        show()
        tab("仓库").performClick()
        compose.onNodeWithText("登录 CNB").performClick()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("仓库").assertIsSelected()
        tab("我的").performClick()
        compose.onNodeWithText("登录 CNB").performClick()
        compose.runOnIdle { back.onBackPressed() }
        tab("我的").assertIsSelected()
        compose.onNodeWithText("尚未登录").assertIsDisplayed()
    }

    @Test
    fun guestExploreInputSurvivesLoginCancellationAndRejectsUntrustedLinks() {
        sessions.signOut()
        show()
        compose.onNode(hasSetTextAction()).performScrollTo().performTextInput("https://cnb.cool.evil.example/")
        compose.onNodeWithText("打开链接").performScrollTo().performClick()
        compose.onNodeWithText("请输入 cnb.cool 或 docs.cnb.cool 的完整 https 链接").assertIsDisplayed()
        compose.onNodeWithText("登录", substring = false).performClick()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("探索").assertIsSelected()
        compose.onNodeWithText("https://cnb.cool.evil.example/").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun emptyTokenShowsActionableErrorAndInvalidTokenCanBeRetried() = runBlocking<Unit> {
        sessions.signOut()
        val token = "test-only-token-for-login"
        `when`(auth.signIn(host, token)).thenReturn(Result.failure(CnbException.Unauthorized()))
        show()
        compose.onNodeWithText("登录", substring = false).performClick()
        compose.onNodeWithText("高级方式（访问令牌 / 企业实例）").performScrollTo().performClick()
        compose.onNodeWithText("登录", substring = false).performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("把 CNB 的访问令牌整段粘进来（至少 20 位）").performScrollTo().assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performScrollTo().performTextInput(token)
        compose.onNodeWithText("登录", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("令牌无效或已过期，请重新登录。").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("登录", substring = false).performScrollTo().assertIsEnabled().performClick()
        compose.waitForIdle()
        verify(auth, times(2)).signIn(host, token)
        assertNull(sessions.current())
        compose.onNodeWithContentDescription("返回").performClick()
        tab("探索").assertIsSelected()
    }

    @Test
    fun successfulGuestLoginReturnsToExploreWithoutAnotherLoginScreen() = runBlocking<Unit> {
        sessions.signOut()
        val token = "test-only-token-for-login"
        `when`(auth.signIn(host, token)).thenAnswer {
            val next = requireNotNull(sessions.activate(host, StoredTokens(token, username = "alice"), sessions.beginLogin()))
            runBlocking {
                `when`(feed.myRepos(next)).thenReturn(repos)
                `when`(feed.rank(next, FeedRepository.RankPeriod.DAILY)).thenReturn(
                    RankResult(listOf(RepoCard("group/daily", "daily"))),
                )
                `when`(feed.rankLanguages(next, FeedRepository.RankPeriod.DAILY)).thenReturn(RankLanguageList())
            }
            CnbUser("alice")
        }
        show()
        compose.onNodeWithText("登录", substring = false).performClick()
        compose.onNodeWithText("高级方式（访问令牌 / 企业实例）").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performScrollTo().performTextInput(token)
        compose.onNodeWithText("登录", substring = false).performScrollTo().performClick()
        tab("探索").assertIsSelected()
        compose.onNodeWithText("daily").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("让你的项目随身可用").assertDoesNotExist()
        assertEquals("alice", sessions.snapshot()?.tokens?.username)
    }

    @Test
    fun successfulLoginFromMineReturnsToMine() = runBlocking<Unit> {
        sessions.signOut()
        val token = "test-only-token-for-login"
        `when`(auth.signIn(host, token)).thenAnswer {
            val next = requireNotNull(sessions.activate(host, StoredTokens(token, username = "alice"), sessions.beginLogin()))
            runBlocking { `when`(feed.myRepos(next)).thenReturn(repos) }
            CnbUser("alice")
        }
        show()
        tab("我的").performClick()
        compose.onNodeWithText("登录 CNB").performScrollTo().performClick()
        compose.onNodeWithText("高级方式（访问令牌 / 企业实例）").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performScrollTo().performTextInput(token)
        compose.onNodeWithText("登录", substring = false).performScrollTo().performClick()
        tab("我的").assertIsSelected()
        compose.onNodeWithText("Alice").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun cancelledAccountSwitchKeepsExistingSessionAndRoot() {
        show()
        tab("我的").performClick()
        compose.onNodeWithText("切换账号 / 重新授权").performScrollTo().performClick()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("我的").assertIsSelected()
        assertEquals(session, sessions.current())
        compose.onNodeWithText("Alice").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun signOutReturnsToGuestExploreAndDoesNotKeepOldAccount() = runBlocking<Unit> {
        `when`(auth.signOut()).thenAnswer { sessions.signOut(); Unit }
        show()
        tab("我的").performClick()
        compose.onNodeWithText("退出登录").performScrollTo().performClick()
        tab("探索").assertIsSelected()
        compose.onNodeWithText("公开项目，随手探索").assertIsDisplayed()
        tab("我的").performClick()
        compose.onNodeWithText("尚未登录").assertIsDisplayed()
        compose.onNodeWithText("Alice").assertDoesNotExist()
        assertNull(sessions.current())
    }

    @Test
    fun failedOAuthCallbackIsConsumedOnceAndBackReturnsToExplore() = runBlocking<Unit> {
        sessions.signOut()
        val callback = "cnbpocket://oauth/callback?error=access_denied"
        `when`(auth.completeOAuth(callback)).thenReturn(Result.failure(CnbException.InvalidInput("你取消了授权")))
        var handled = 0
        show(oauthCallback = callback, onHandled = { handled++ })
        compose.onNodeWithText("你取消了授权").assertIsDisplayed()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("探索").assertIsSelected()
        compose.onNodeWithText("登录", substring = false).performClick()
        compose.onNodeWithText("你取消了授权").assertDoesNotExist()
        verify(auth, times(1)).completeOAuth(callback)
        assertEquals(1, handled)
    }

    @Test
    fun successfulOAuthCallbackIsNotReplayedAfterSessionChanges() = runBlocking<Unit> {
        sessions.signOut()
        val callback = "cnbpocket://oauth/callback?code=test-only-code&state=test-only-state"
        `when`(auth.completeOAuth(callback)).thenAnswer {
            val next = requireNotNull(sessions.activate(host, StoredTokens("test-only-token", username = "alice"), sessions.beginLogin()))
            runBlocking {
                `when`(feed.myRepos(next)).thenReturn(repos)
                `when`(feed.rank(next, FeedRepository.RankPeriod.DAILY)).thenReturn(
                    RankResult(listOf(RepoCard("group/daily", "daily"))),
                )
                `when`(feed.rankLanguages(next, FeedRepository.RankPeriod.DAILY)).thenReturn(RankLanguageList())
            }
            CnbUser("alice")
        }
        var handled = 0
        show(oauthCallback = callback, onHandled = { handled++ })
        tab("探索").assertIsSelected()
        compose.onNodeWithText("daily").performScrollTo().assertIsDisplayed()
        verify(auth, times(1)).completeOAuth(callback)
        assertEquals(1, handled)
    }

    @Test
    fun registeredBuildOffersEnabledOAuthWithoutAskingForClientId() {
        sessions.signOut()
        `when`(auth.oauthClientId()).thenReturn("test-only-public-client")
        show()
        compose.onNodeWithText("登录", substring = false).performClick()
        compose.onNodeWithText("使用 CNB 授权登录").assertIsEnabled().assertIsDisplayed()
        compose.onNode(hasText("Client ID", substring = true) and hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun nativePublicEntryOpensInAppAndBackReturnsToGuestExplore() {
        sessions.signOut()
        show(publicRepos = PublicRepoRepository { "示例 README" })
        compose.onNodeWithText("构建插件仓库").performScrollTo().performClick()
        tab("探索").assertDoesNotExist()
        compose.onNodeWithText("公开仓库 cnb/plugins/market 的 README，原生阅读，不携带登录凭据。").assertIsDisplayed()
        compose.onNodeWithContentDescription("返回").performClick()
        tab("探索").assertIsSelected()
    }

    @Test
    fun browserEntryDelegatesToSystemBrowser() {
        sessions.signOut()
        val opened = mutableListOf<String>()
        show(uriHandler = object : UriHandler {
            override fun openUri(uri: String) { opened += uri }
        })
        compose.onNodeWithText("热门公开项目").performScrollTo().performClick()
        tab("探索").assertIsSelected()
        assertEquals(listOf("https://cnb.cool/explore"), opened)
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp")
    fun guestAndLoginStayScrollableWithLargeFontsOnSmallScreens() {
        sessions.signOut()
        show(fontScale = 1.5f)
        tab("探索").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithText("热门公开项目").performScrollTo().assertIsDisplayed()
        capture("small-font-guest-explore")
        compose.onNodeWithText("登录", substring = false).performClick()
        compose.onNodeWithText("暂不登录，继续浏览").performScrollTo().assertIsDisplayed()
        capture("small-font-guest-login")
        compose.onNodeWithText("高级方式（访问令牌 / 企业实例）").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("登录", substring = false).performScrollTo().assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithText("暂不登录，继续浏览").performScrollTo().assertIsDisplayed().performClick()
        tab("探索").assertIsSelected()
    }

    private fun capture(name: String) {
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        val target = File("build/stage1-screenshots/$name.png")
        val directory = requireNotNull(target.parentFile)
        check(directory.isDirectory || directory.mkdirs())
        target.outputStream().use { stream ->
            check(compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
    }
}
