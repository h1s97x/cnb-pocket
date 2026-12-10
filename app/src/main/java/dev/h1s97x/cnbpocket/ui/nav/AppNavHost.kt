package dev.h1s97x.cnbpocket.ui.nav

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.h1s97x.cnbpocket.AppContainer
import dev.h1s97x.cnbpocket.ui.activity.ActivityScreen
import dev.h1s97x.cnbpocket.ui.activity.ActivityWatchScreen
import dev.h1s97x.cnbpocket.ui.build.BuildDetailScreen
import dev.h1s97x.cnbpocket.ui.build.BuildListScreen
import dev.h1s97x.cnbpocket.ui.code.CodeBrowserScreen
import dev.h1s97x.cnbpocket.ui.download.DownloadsScreen
import dev.h1s97x.cnbpocket.ui.home.HomeScreen
import dev.h1s97x.cnbpocket.ui.login.LoginScreen
import dev.h1s97x.cnbpocket.ui.pull.PullDetailScreen
import dev.h1s97x.cnbpocket.ui.repository.RepositoryDetailScreen
import dev.h1s97x.cnbpocket.ui.release.ReleaseDetailScreen
import dev.h1s97x.cnbpocket.ui.release.ReleaseListScreen
import dev.h1s97x.cnbpocket.ui.settings.AboutScreen
import dev.h1s97x.cnbpocket.ui.settings.SettingsScreen
import dev.h1s97x.cnbpocket.ui.work.IssueDetailScreen
import dev.h1s97x.cnbpocket.ui.work.IssueEditorMode
import dev.h1s97x.cnbpocket.ui.work.IssueEditorScreen
import dev.h1s97x.cnbpocket.ui.work.MyIssuesScreen
import dev.h1s97x.cnbpocket.ui.work.WorkListScreen
import dev.h1s97x.cnbpocket.ui.work.WorkType

object Route {
    const val LOGIN = "login"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val ACTIVITY = "activity"
    const val ACTIVITY_WATCH = "activity/watch"
    const val MY_ISSUES = "my-issues"
    const val REPOSITORY = "repository/{repo}"
    const val CODE = "repository/{repo}/code"
    const val WORK_LIST = "repository/{repo}/work/{type}"
    const val ISSUE_DETAIL = "repository/{repo}/issue/{number}"
    const val PULL_DETAIL = "repository/{repo}/pull/{number}"
    const val ISSUE_EDITOR =
        "repository/{repo}/issue-editor/{mode}?number={number}&commentId={commentId}"
    const val BUILD_LIST = "repository/{repo}/builds"
    const val BUILD_DETAIL = "repository/{repo}/builds/{sn}"
    const val RELEASE_LIST = "repository/{repo}/releases"
    const val RELEASE_DETAIL = "repository/{repo}/releases/{releaseId}"
    const val DOWNLOADS = "downloads"
    const val ABOUT = "about"

    /** 编辑页保存成功后，让上一个页面刷新用。 */
    const val KEY_REFRESH = "refresh"

    fun repository(repo: String) = "repository/${Uri.encode(repo)}"

    fun code(repo: String) = "repository/${Uri.encode(repo)}/code"

    fun workList(repo: String, type: WorkType) =
        "repository/${Uri.encode(repo)}/work/${type.name}"

    fun workDetail(repo: String, type: WorkType, number: String) = when (type) {
        WorkType.ISSUE -> "repository/${Uri.encode(repo)}/issue/${Uri.encode(number)}"
        WorkType.PULL -> "repository/${Uri.encode(repo)}/pull/${Uri.encode(number)}"
    }

    fun issueEditor(
        repo: String,
        mode: IssueEditorMode,
        number: String = "",
        commentId: String = "",
    ) = "repository/${Uri.encode(repo)}/issue-editor/${mode.name}" +
        "?number=${Uri.encode(number)}&commentId=${Uri.encode(commentId)}"

    fun buildList(repo: String) = "repository/${Uri.encode(repo)}/builds"

    fun buildDetail(repo: String, sn: String) =
        "repository/${Uri.encode(repo)}/builds/${Uri.encode(sn)}"

    fun releaseList(repo: String) = "repository/${Uri.encode(repo)}/releases"

    fun releaseDetail(repo: String, releaseId: String) =
        "repository/${Uri.encode(repo)}/releases/${Uri.encode(releaseId)}"
}

@Composable
fun AppNavHost(
    container: AppContainer,
    oauthCallback: String? = null,
    onOAuthCallbackHandled: () -> Unit = {},
) {
    val session by container.sessions.session.collectAsStateWithLifecycle()

    key(session?.generation) {
        val nav = rememberNavController()
        val activeSession = session

        LaunchedEffect(oauthCallback) {
            if (oauthCallback != null) {
                nav.navigate(Route.LOGIN) {
                    popUpTo(0)
                    launchSingleTop = true
                }
            }
        }

        NavHost(navController = nav, startDestination = if (activeSession == null) Route.LOGIN else Route.HOME) {
            composable(Route.LOGIN) {
                LoginScreen(
                    auth = container.auth,
                    oauthCallback = oauthCallback,
                    onOAuthCallbackHandled = onOAuthCallbackHandled,
                )
            }
            if (activeSession != null) {
                composable(Route.HOME) {
                    HomeScreen(
                        session = activeSession,
                        feed = container.feed,
                        auth = container.auth,
                        onOpenSettings = { nav.navigate(Route.SETTINGS) },
                        onOpenRepo = { nav.navigate(Route.repository(it)) },
                        onOpenActivity = { nav.navigate(Route.ACTIVITY) },
                        onOpenMyIssues = { nav.navigate(Route.MY_ISSUES) },
                    )
                }
                composable(Route.ACTIVITY) { entry ->
                    val refresh by entry.savedStateHandle
                        .getStateFlow(Route.KEY_REFRESH, false)
                        .collectAsStateWithLifecycle()
                    ActivityScreen(
                        session = activeSession,
                        activity = container.activity,
                        username = container.auth.username(),
                        onBack = { nav.popBackStack() },
                        onOpenRepo = { nav.navigate(Route.repository(it)) },
                        onOpenWork = { repo, type, number ->
                            nav.navigate(Route.workDetail(repo, type, number))
                        },
                        onOpenWatch = { nav.navigate(Route.ACTIVITY_WATCH) },
                        refresh = refresh,
                        onRefreshConsumed = { entry.savedStateHandle[Route.KEY_REFRESH] = false },
                    )
                }
                composable(Route.ACTIVITY_WATCH) {
                    ActivityWatchScreen(
                        session = activeSession,
                        username = container.auth.username(),
                        activity = container.activity,
                        watch = container.activityWatch,
                        onBack = { nav.popBackStack() },
                        onSaved = {
                            nav.previousBackStackEntry?.savedStateHandle?.set(Route.KEY_REFRESH, true)
                            nav.popBackStack()
                        },
                    )
                }
                composable(Route.MY_ISSUES) {
                    MyIssuesScreen(
                        session = activeSession,
                        repositories = container.repos,
                        onBack = { nav.popBackStack() },
                        onOpenIssue = { repo, number ->
                            nav.navigate(Route.workDetail(repo, WorkType.ISSUE, number))
                        },
                    )
                }
                composable(Route.SETTINGS) {
                    SettingsScreen(
                        auth = container.auth,
                        onBack = { nav.popBackStack() },
                        onOpenLogin = {
                            nav.navigate(Route.LOGIN) {
                                popUpTo(0)
                                launchSingleTop = true
                            }
                        },
                        onOpenDownloads = { nav.navigate(Route.DOWNLOADS) },
                        onOpenAbout = { nav.navigate(Route.ABOUT) },
                    )
                }
                composable(Route.ABOUT) {
                    AboutScreen(onBack = { nav.popBackStack() })
                }
                composable(Route.DOWNLOADS) {
                    DownloadsScreen(
                        session = activeSession,
                        username = container.auth.username(),
                        downloads = container.downloads,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Route.REPOSITORY,
                    arguments = listOf(navArgument("repo") { type = NavType.StringType }),
                ) { entry ->
                    val repo = entry.arguments?.getString("repo").orEmpty()
                    RepositoryDetailScreen(
                        session = activeSession,
                        repoPath = repo,
                        repositories = container.repos,
                        onBack = { nav.popBackStack() },
                        onOpenIssues = { nav.navigate(Route.workList(repo, WorkType.ISSUE)) },
                        onOpenPulls = { nav.navigate(Route.workList(repo, WorkType.PULL)) },
                        onOpenBuilds = { nav.navigate(Route.buildList(repo)) },
                        onOpenReleases = { nav.navigate(Route.releaseList(repo)) },
                        onOpenCode = { nav.navigate(Route.code(repo)) },
                    )
                }
                composable(
                    route = Route.CODE,
                    arguments = listOf(navArgument("repo") { type = NavType.StringType }),
                ) { entry ->
                    CodeBrowserScreen(
                        session = activeSession,
                        repoPath = entry.arguments?.getString("repo").orEmpty(),
                        repositories = container.repos,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Route.RELEASE_LIST,
                    arguments = listOf(navArgument("repo") { type = NavType.StringType }),
                ) { entry ->
                    val repo = entry.arguments?.getString("repo").orEmpty()
                    ReleaseListScreen(
                        session = activeSession,
                        repoPath = repo,
                        repositories = container.repos,
                        onBack = { nav.popBackStack() },
                        onOpenRelease = { nav.navigate(Route.releaseDetail(repo, it)) },
                    )
                }
                composable(
                    route = Route.RELEASE_DETAIL,
                    arguments = listOf(
                        navArgument("repo") { type = NavType.StringType },
                        navArgument("releaseId") { type = NavType.StringType },
                    ),
                ) { entry ->
                    ReleaseDetailScreen(
                        session = activeSession,
                        repoPath = entry.arguments?.getString("repo").orEmpty(),
                        releaseId = entry.arguments?.getString("releaseId").orEmpty(),
                        repositories = container.repos,
                        downloads = container.downloads,
                        username = container.auth.username(),
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Route.WORK_LIST,
                    arguments = listOf(
                        navArgument("repo") { type = NavType.StringType },
                        navArgument("type") { type = NavType.StringType },
                    ),
                ) { entry ->
                    val repo = entry.arguments?.getString("repo").orEmpty()
                    val type = WorkType.valueOf(entry.arguments?.getString("type").orEmpty())
                    val refresh by entry.savedStateHandle
                        .getStateFlow(Route.KEY_REFRESH, false)
                        .collectAsStateWithLifecycle()
                    WorkListScreen(
                        session = activeSession,
                        repoPath = repo,
                        type = type,
                        repositories = container.repos,
                        onBack = { nav.popBackStack() },
                        onOpenDetail = { nav.navigate(Route.workDetail(repo, type, it)) },
                        onCreateIssue = if (type == WorkType.ISSUE) {
                            { nav.navigate(Route.issueEditor(repo, IssueEditorMode.CREATE)) }
                        } else {
                            null
                        },
                        refresh = refresh,
                        onRefreshConsumed = { entry.savedStateHandle[Route.KEY_REFRESH] = false },
                    )
                }
                composable(
                    route = Route.ISSUE_DETAIL,
                    arguments = listOf(
                        navArgument("repo") { type = NavType.StringType },
                        navArgument("number") { type = NavType.StringType },
                    ),
                ) { entry ->
                    val repo = entry.arguments?.getString("repo").orEmpty()
                    val number = entry.arguments?.getString("number").orEmpty()
                    val refresh by entry.savedStateHandle
                        .getStateFlow(Route.KEY_REFRESH, false)
                        .collectAsStateWithLifecycle()
                    IssueDetailScreen(
                        session = activeSession,
                        repoPath = repo,
                        number = number,
                        repositories = container.repos,
                        onBack = { nav.popBackStack() },
                        currentUsername = container.auth.username(),
                        onEditIssue = { nav.navigate(Route.issueEditor(repo, IssueEditorMode.EDIT, number)) },
                        onAddComment = { nav.navigate(Route.issueEditor(repo, IssueEditorMode.COMMENT, number)) },
                        onEditComment = { commentId ->
                            nav.navigate(
                                Route.issueEditor(repo, IssueEditorMode.EDIT_COMMENT, number, commentId),
                            )
                        },
                        refresh = refresh,
                        onRefreshConsumed = { entry.savedStateHandle[Route.KEY_REFRESH] = false },
                    )
                }
                composable(
                    route = Route.PULL_DETAIL,
                    arguments = listOf(
                        navArgument("repo") { type = NavType.StringType },
                        navArgument("number") { type = NavType.StringType },
                    ),
                ) { entry ->
                    PullDetailScreen(
                        session = activeSession,
                        repoPath = entry.arguments?.getString("repo").orEmpty(),
                        number = entry.arguments?.getString("number").orEmpty(),
                        repositories = container.repos,
                        auth = container.auth,
                        drafts = container.issueDrafts,
                        viewedStore = container.pullViewed,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Route.ISSUE_EDITOR,
                    arguments = listOf(
                        navArgument("repo") { type = NavType.StringType },
                        navArgument("mode") { type = NavType.StringType },
                        navArgument("number") { type = NavType.StringType; defaultValue = "" },
                        navArgument("commentId") { type = NavType.StringType; defaultValue = "" },
                    ),
                ) { entry ->
                    val repo = entry.arguments?.getString("repo").orEmpty()
                    val mode = IssueEditorMode.valueOf(entry.arguments?.getString("mode").orEmpty())
                    val number = entry.arguments?.getString("number").orEmpty()
                    val commentId = entry.arguments?.getString("commentId").orEmpty()
                    IssueEditorScreen(
                        session = activeSession,
                        repoPath = repo,
                        mode = mode,
                        number = number.takeIf { it.isNotEmpty() },
                        commentId = commentId.takeIf { it.isNotEmpty() },
                        repositories = container.repos,
                        auth = container.auth,
                        drafts = container.issueDrafts,
                        onBack = { nav.popBackStack() },
                        onSaved = {
                            nav.previousBackStackEntry?.savedStateHandle?.set(Route.KEY_REFRESH, true)
                            nav.popBackStack()
                        },
                    )
                }
                composable(
                    route = Route.BUILD_LIST,
                    arguments = listOf(navArgument("repo") { type = NavType.StringType }),
                ) { entry ->
                    val repo = entry.arguments?.getString("repo").orEmpty()
                    BuildListScreen(
                        session = activeSession,
                        repoPath = repo,
                        repositories = container.repos,
                        onBack = { nav.popBackStack() },
                        onOpenBuild = { nav.navigate(Route.buildDetail(repo, it)) },
                    )
                }
                composable(
                    route = Route.BUILD_DETAIL,
                    arguments = listOf(
                        navArgument("repo") { type = NavType.StringType },
                        navArgument("sn") { type = NavType.StringType },
                    ),
                ) { entry ->
                    val repo = entry.arguments?.getString("repo").orEmpty()
                    val sn = entry.arguments?.getString("sn").orEmpty()
                    BuildDetailScreen(
                        session = activeSession,
                        repoPath = repo,
                        sn = sn,
                        repositories = container.repos,
                        onBack = { nav.popBackStack() },
                    )
                }
            }
        }
    }
}
