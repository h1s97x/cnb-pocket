package dev.h1s97x.cnbpocket.ui.home

import android.app.Application
import android.graphics.Bitmap
import android.os.Looper
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.RecentRepoStore
import dev.h1s97x.cnbpocket.core.model.CnbUser
import dev.h1s97x.cnbpocket.core.model.RepoCard
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.theme.CnbPocketTheme
import java.io.File
import java.io.IOException
import java.time.Duration
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED
import kotlin.coroutines.resume
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val session = CnbSession(CnbHost.CNB_COOL, 1)
    private val auth = mock(AuthRepository::class.java)
    private val feed = mock(FeedRepository::class.java)
    private lateinit var model: HomeViewModel
    private var openedRepo: String? = null
    private val repo = RepoCard(
        "alice/pocket",
        "pocket",
        description = "轻量仓库工作台",
        language = "Kotlin",
        starCount = 17,
        openIssueCount = 3,
        openPullRequestCount = 2,
        visibilityLevel = "Private",
        updatedAt = "2026-12-18T09:00:00Z",
    )

    @Before
    fun prepare() = runBlocking<Unit> {
        `when`(auth.host).thenReturn(CnbHost.CNB_COOL)
        `when`(auth.username()).thenReturn("alice")
        `when`(auth.currentUser()).thenReturn(Result.success(CnbUser("alice", nickname = "Alice")))
        `when`(feed.myRepos(session)).thenReturn(emptyList())
        `when`(feed.starredRepos(session)).thenReturn(emptyList())
    }

    private fun show(
        username: String? = null,
        recentRepos: RecentRepoStore? = null,
    ) {
        compose.setContent {
            model = remember { HomeViewModel(session, auth, feed) }
            CnbPocketTheme(dynamicColor = false) {
                HomeScreen(
                    session = session,
                    feed = feed,
                    auth = auth,
                    onOpenRepo = { openedRepo = it },
                    username = username,
                    recentRepos = recentRepos,
                    viewModel = model,
                )
            }
        }
    }

    @Test
    fun accountFailureShowsReasonTraceAndRetryWithoutHidingRepositories() = runBlocking<Unit> {
        val error = CnbException.Forbidden(null, "account-profile:r", "test-trace")
        `when`(auth.currentUser()).thenReturn(Result.failure(error), Result.success(CnbUser("alice")))
        `when`(feed.myRepos(session)).thenReturn(listOf(repo))
        show()

        compose.onNodeWithText("账号信息加载失败").assertIsDisplayed()
        compose.onNodeWithText(error.message).assertIsDisplayed()
        compose.onNodeWithText("trace: test-trace").assertIsDisplayed()
        compose.onNodeWithText("alice").assertIsDisplayed()
        compose.onNodeWithText("pocket").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("重试账号信息").performScrollTo().performClick()
        compose.onNodeWithText("账号信息加载失败").assertDoesNotExist()
        verify(auth, times(2)).currentUser()
        verify(feed, times(1)).myRepos(session)
    }

    @Test
    fun loadingThenSuccessRemovesFailureAndShowsAccountName() = runBlocking<Unit> {
        lateinit var retry: Continuation<Result<CnbUser>>
        `when`(auth.currentUser()).thenReturn(Result.failure(CnbException.Unauthorized())).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<Result<CnbUser>>
            retry = continuation
            COROUTINE_SUSPENDED
        }
        show()
        compose.onNodeWithText("账号信息加载失败").assertIsDisplayed()

        compose.onNodeWithText("重试账号信息").performClick()
        compose.onNodeWithText("正在加载账号信息…").assertIsDisplayed()
        compose.onNodeWithText("账号信息加载失败").assertDoesNotExist()
        compose.runOnIdle { retry.resume(Result.success(CnbUser("alice", nickname = "Alice"))) }

        compose.onNodeWithText("Alice").assertIsDisplayed()
        compose.onNodeWithText("正在加载账号信息…").assertDoesNotExist()
        compose.onNodeWithText("重试账号信息").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp")
    fun smallScreenCanScrollFromAccountFailureToRepositories() = runBlocking<Unit> {
        `when`(auth.currentUser()).thenReturn(
            Result.failure(CnbException.Forbidden(null, "account-profile:r", "test-trace")),
            Result.success(CnbUser("alice")),
        )
        `when`(feed.myRepos(session)).thenReturn(listOf(repo))
        show()
        compose.onNodeWithText("账号信息加载失败").assertIsDisplayed()
        compose.onNodeWithText("pocket").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("重试账号信息").performScrollTo().performClick()
        compose.onNodeWithText("账号信息加载失败").assertDoesNotExist()
        verify(auth, times(2)).currentUser()
    }

    @Test
    fun refreshFailureKeepsPreviouslyLoadedDisplayName() = runBlocking<Unit> {
        `when`(auth.currentUser()).thenReturn(
            Result.success(CnbUser("alice", nickname = "Alice")),
            Result.failure(CnbException.TooManyRequests(120)),
        )
        `when`(feed.myRepos(session)).thenReturn(listOf(repo))
        show()
        compose.onNodeWithContentDescription("刷新").performClick()

        compose.onNodeWithText("Alice").assertIsDisplayed()
        compose.onNodeWithText("账号信息加载失败").assertIsDisplayed()
        compose.onNodeWithText("重试账号信息").assertIsDisplayed()
        compose.onNodeWithText("pocket").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun clearSearchReloadsUnfilteredRepositories() = runBlocking<Unit> {
        val match = RepoCard("alice/matched-repository", "matched-repository")
        `when`(feed.myRepos(session)).thenReturn(listOf(repo))
        `when`(feed.myRepos(session, search = "match")).thenReturn(listOf(match))
        show()
        compose.onNode(hasSetTextAction()).performTextInput("match")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400))
        compose.waitUntil(timeoutMillis = 5_000) { model.state.value.repos == UiState.Ready(listOf(match)) }
        compose.onNodeWithText("matched-repository").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("pocket").assertDoesNotExist()

        compose.onNodeWithText("清空搜索").performScrollTo().performClick()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400))
        compose.waitUntil(timeoutMillis = 5_000) {
            model.state.value.query.isEmpty() && model.state.value.repos == UiState.Ready(listOf(repo))
        }
        compose.onNodeWithText("清空搜索").assertDoesNotExist()
        compose.onNodeWithText("pocket").performScrollTo().assertIsDisplayed()
        verify(feed, times(2)).myRepos(session)
        verify(feed).myRepos(session, search = "match")
        capture("home-cleared-search")
    }

    @Test
    fun newSearchHidesOldRepositoryWhileResponseIsPending() = runBlocking<Unit> {
        var pending: Continuation<List<RepoCard>>? = null
        val match = RepoCard("alice/matched-repository", "matched-repository")
        `when`(feed.myRepos(session)).thenReturn(listOf(repo))
        `when`(feed.myRepos(session, search = "match")).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<List<RepoCard>>
            pending = continuation
            COROUTINE_SUSPENDED
        }
        show()
        compose.onNodeWithText("pocket").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("match")
        compose.onNodeWithText("pocket").assertDoesNotExist()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400))
        compose.waitUntil(timeoutMillis = 5_000) { pending != null }
        compose.runOnIdle { requireNotNull(pending).resume(listOf(match)) }
        compose.onNodeWithText("matched-repository").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun localRefreshFailureKeepsRepositoryVisibleAndRetryReplacesIt() = runBlocking<Unit> {
        val error = CnbException.Forbidden(null, "repo:r", "test-trace")
        val fresh = RepoCard("alice/fresh", "fresh")
        `when`(feed.myRepos(session)).thenReturn(listOf(repo)).thenAnswer { throw error }.thenReturn(listOf(fresh))
        show()
        compose.onNodeWithContentDescription("刷新").performClick()

        compose.onNodeWithText("刷新失败，仍显示上次成功的仓库。").assertIsDisplayed()
        compose.onNodeWithText(error.message).assertIsDisplayed()
        compose.onNodeWithText("trace: test-trace").assertIsDisplayed()
        compose.onNodeWithText("pocket").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("pocket").performClick()
        compose.runOnIdle { assertEquals(repo.path, openedRepo) }
        capture("home-refresh-failed")
        compose.onNodeWithText("重试刷新").performScrollTo().performClick()

        compose.onNodeWithText("刷新失败，仍显示上次成功的仓库。").assertDoesNotExist()
        compose.onNodeWithText("fresh").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("pocket").assertDoesNotExist()
        compose.onNodeWithText("Alice").assertIsDisplayed()
        verify(feed, times(3)).myRepos(session)
    }

    @Test
    fun refreshingShowsProgressWithoutHidingRepository() = runBlocking<Unit> {
        lateinit var pending: Continuation<List<RepoCard>>
        `when`(feed.myRepos(session)).thenReturn(listOf(repo)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<List<RepoCard>>
            pending = continuation
            COROUTINE_SUSPENDED
        }
        show()
        compose.onNodeWithContentDescription("刷新").performClick()
        compose.onNodeWithText("正在刷新仓库…").assertIsDisplayed()
        compose.onNodeWithText("pocket").assertIsDisplayed()
        compose.runOnIdle { assertTrue(model.state.value.refreshing) }
        capture("home-refreshing")
        compose.runOnIdle { pending.resume(listOf(repo)) }
        compose.onNodeWithText("正在刷新仓库…").assertDoesNotExist()
        compose.onNodeWithText("pocket").assertIsDisplayed()
    }

    @Test
    fun compactRepositoryShowsRealMetadataAndOpensCorrectPath() = runBlocking<Unit> {
        `when`(feed.myRepos(session)).thenReturn(listOf(repo))
        show()
        compose.onNodeWithText("pocket").assertIsDisplayed()
        compose.onNodeWithText("@alice").assertIsDisplayed()
        compose.onNodeWithText("私有").assertIsDisplayed()
        compose.onNodeWithText("★ 17").assertIsDisplayed()
        compose.onNodeWithText("Issue 3").assertIsDisplayed()
        compose.onNodeWithText("PR 2").assertIsDisplayed()
        compose.onNodeWithText("Kotlin").assertIsDisplayed()
        compose.onNodeWithText("2026-12-18").assertIsDisplayed()
        compose.onNodeWithText("查看详情  ›").assertDoesNotExist()
        compose.onNodeWithText("pocket")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        compose.runOnIdle { assertEquals(repo.path, openedRepo) }
        capture("home-compact-repository")
    }

    @Test
    fun scopesAndSearchHaveSpecificEmptyStatesAndStarDoesNotSearch() = runBlocking<Unit> {
        `when`(feed.myRepos(session, role = "Guest")).thenReturn(emptyList())
        `when`(feed.myRepos(session, search = "missing", role = "Guest")).thenReturn(emptyList())
        show()
        compose.onNodeWithText("当前账号下没有可见的自有仓库。").assertIsDisplayed()
        compose.onNodeWithText("我参与的").performClick()
        compose.onNodeWithText("当前账号下没有可见的参与仓库。").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("missing")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400))
        compose.waitUntil(timeoutMillis = 5_000) {
            model.state.value.query == "missing" && model.state.value.repos is UiState.Ready
        }
        compose.onNodeWithText("没有匹配“missing”的仓库，试试其他名称或清空搜索。").assertIsDisplayed()

        compose.onNodeWithText("已 Star").performClick()
        compose.onNodeWithText("Star 列表没有搜索接口，这里按收藏顺序展示。").assertIsDisplayed()
        compose.onNodeWithText("还没有已 Star 的仓库。").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.onNodeWithText("清空搜索").assertDoesNotExist()
        compose.runOnIdle { assertEquals("", model.state.value.query) }
        verify(feed).starredRepos(session)
        verify(feed, never()).myRepos(session, search = "missing", role = "Owner")
        capture("home-star-empty")
    }

    @Test
    fun initialRepositoryFailureRetriesWithoutLosingAccount() = runBlocking<Unit> {
        val error = CnbException.Network(IOException("test-only-offline"))
        `when`(feed.myRepos(session)).thenAnswer { throw error }.thenReturn(listOf(repo))
        show()
        compose.onNodeWithText("Alice").assertIsDisplayed()
        compose.onNodeWithText(error.message).assertIsDisplayed()
        compose.onNodeWithText("重试").performClick()
        compose.onNodeWithText("pocket").assertIsDisplayed()
        compose.onNodeWithText("Alice").assertIsDisplayed()
        verify(feed, times(2)).myRepos(session)
    }

    private fun capture(name: String) {
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        val target = File("build/p1-screenshots/$name.png").absoluteFile
        val directory = requireNotNull(target.parentFile)
        check(directory.isDirectory || directory.mkdirs())
        target.outputStream().use { stream ->
            check(compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
    }

    @Test
    fun recentVisitedRepositoryIsShownAndOpensFromHome() = runBlocking<Unit> {
        val store = RecentRepoStore(RuntimeEnvironment.getApplication())
        store.record(session.host.id, "alice", "group/recent")
        show(username = "alice", recentRepos = store)

        compose.onNodeWithText("最近访问").assertIsDisplayed()
        compose.onNodeWithText("group/recent").performScrollTo().performClick()
        assertEquals("group/recent", openedRepo)
    }
}
