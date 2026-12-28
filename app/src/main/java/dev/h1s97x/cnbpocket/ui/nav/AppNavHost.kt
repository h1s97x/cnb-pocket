package dev.h1s97x.cnbpocket.ui.nav

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.ui.platform.LocalUriHandler
import dev.h1s97x.cnbpocket.AppContainer
import dev.h1s97x.cnbpocket.ui.activity.ActivityScreen
import dev.h1s97x.cnbpocket.ui.activity.ActivityWatchScreen
import dev.h1s97x.cnbpocket.ui.build.BuildDetailScreen
import dev.h1s97x.cnbpocket.ui.build.BuildListScreen
import dev.h1s97x.cnbpocket.ui.download.DownloadsScreen
import dev.h1s97x.cnbpocket.ui.home.HomeScreen
import dev.h1s97x.cnbpocket.ui.org.AdminScreen
import dev.h1s97x.cnbpocket.ui.org.OrgHubScreen
import dev.h1s97x.cnbpocket.data.repo.PublicRepoRepository
import dev.h1s97x.cnbpocket.ui.explore.ExploreScreen
import dev.h1s97x.cnbpocket.ui.explore.GuestExploreScreen
import dev.h1s97x.cnbpocket.ui.explore.GuestPublicRepoScreen
import dev.h1s97x.cnbpocket.ui.login.LoginScreen
import dev.h1s97x.cnbpocket.ui.pull.PullDetailScreen
import dev.h1s97x.cnbpocket.ui.repository.BuildTriggerScreen
import dev.h1s97x.cnbpocket.ui.repository.GitCommitsScreen
import dev.h1s97x.cnbpocket.ui.repository.RepositoryScreen
import dev.h1s97x.cnbpocket.ui.repository.RepositoryTab
import dev.h1s97x.cnbpocket.ui.release.ReleaseDetailScreen
import dev.h1s97x.cnbpocket.ui.release.ReleaseListScreen
import dev.h1s97x.cnbpocket.ui.settings.AboutScreen
import dev.h1s97x.cnbpocket.ui.settings.AccountInfoScreen
import dev.h1s97x.cnbpocket.ui.settings.SettingsScreen
import dev.h1s97x.cnbpocket.ui.settings.GuestSettingsScreen
import dev.h1s97x.cnbpocket.ui.workspace.WorkspaceScreen
import dev.h1s97x.cnbpocket.ui.work.CreatePullScreen
import dev.h1s97x.cnbpocket.ui.work.IssueCollabScreen
import dev.h1s97x.cnbpocket.ui.work.IssueDetailScreen
import dev.h1s97x.cnbpocket.ui.work.IssueEditorMode
import dev.h1s97x.cnbpocket.ui.work.IssueEditorScreen
import dev.h1s97x.cnbpocket.ui.work.MyIssuesScreen
import dev.h1s97x.cnbpocket.ui.work.WorkType

object Route {
    const val LOGIN = "login"
    const val HOME = "home"
    const val MINE = "mine"
    const val EXPLORE = "explore"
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
    const val ACCOUNT_INFO = "account-info"
    const val WORKSPACES = "workspaces"
    const val ORG_HUB = "org-hub?slug={slug}"
    const val ADMIN = "admin"
    const val ISSUE_COLLAB = "repository/{repo}/collab/{type}/{number}"
    const val CREATE_PULL = "repository/{repo}/create-pull"
    const val GIT_COMMITS = "repository/{repo}/commits"
    const val BUILD_CONTROL = "repository/{repo}/build-control"
    const val LATEST_RELEASE = "repository/{repo}/latest-release"
    const val ABOUT = "about"
    const val PUBLIC_REPO = "public-repo/{repo}"

    fun publicRepo(repo: String) = "public-repo/${Uri.encode(repo)}"

    /** 编辑页保存成功后通知上一页刷新的 savedStateHandle 键。 */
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
    publicRepos: PublicRepoRepository = remember { PublicRepoRepository() },
) {
    val session by container.sessions.session.collectAsStateWithLifecycle()
    val snapshot by container.sessions.snapshotState.collectAsStateWithLifecycle()
    val username = snapshot?.takeIf { it.session == session }?.tokens?.username
    var pendingLoginTarget by rememberSaveable { mutableStateOf<String?>(null) }

    key(session?.generation) {
        val nav = rememberNavController()
        val activeSession = session
        val startDestination = if (activeSession == null) Route.EXPLORE else Route.HOME
        val openLogin: () -> Unit = {
            routeForLoginReturn(nav)?.let { pendingLoginTarget = it }
            nav.navigate(Route.LOGIN) { launchSingleTop = true }
        }
        val openExplore: () -> Unit = {
            nav.navigate(Route.EXPLORE) {
                launchSingleTop = true
                popUpTo(startDestination) { saveState = true }
                restoreState = true
            }
        }
        val uriHandler = LocalUriHandler.current
        val openExternal: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }
        val openUrl: (String) -> Unit = { url ->
            when (val destination = CnbUrlRouter.parse(url)) {
                is CnbDestination.Repo -> nav.navigate(
                    if (activeSession == null) Route.publicRepo(destination.repo)
                    else Route.repository(destination.repo),
                )
                is CnbDestination.Code -> nav.navigate(
                    if (activeSession == null) Route.publicRepo(destination.repo)
                    else Route.code(destination.repo),
                )
                is CnbDestination.WorkList -> if (activeSession == null) openLogin()
                else nav.navigate(Route.workList(destination.repo, destination.type))
                is CnbDestination.Issue -> if (activeSession == null) openLogin()
                else nav.navigate(Route.workDetail(destination.repo, WorkType.ISSUE, destination.number))
                is CnbDestination.Pull -> if (activeSession == null) openLogin()
                else nav.navigate(Route.workDetail(destination.repo, WorkType.PULL, destination.number))
                is CnbDestination.ReleaseList -> if (activeSession == null) openLogin()
                else nav.navigate(Route.releaseList(destination.repo))
                is CnbDestination.ReleaseDetail -> if (activeSession == null) openLogin()
                else nav.navigate(Route.releaseDetail(destination.repo, destination.releaseId))
                is CnbDestination.BuildList -> if (activeSession == null) openLogin()
                else nav.navigate(Route.buildList(destination.repo))
                is CnbDestination.BuildDetail -> if (activeSession == null) openLogin()
                else nav.navigate(Route.buildDetail(destination.repo, destination.sn))
                is CnbDestination.External -> openExternal(url)
                CnbDestination.Blocked -> Unit
            }
        }

        val entry by nav.currentBackStackEntryAsState()
        LaunchedEffect(oauthCallback, entry) {
            if (oauthCallback != null && entry != null && entry?.destination?.route != Route.LOGIN) openLogin()
        }
        LaunchedEffect(activeSession, entry, startDestination) {
            val target = pendingLoginTarget ?: return@LaunchedEffect
            if (activeSession == null || entry == null) return@LaunchedEffect
            if (entry?.destination?.route == Route.LOGIN) return@LaunchedEffect
            pendingLoginTarget = null
            if (target != startDestination) {
                runCatching { nav.navigate(target) { launchSingleTop = true } }
            }
        }

        MainScreen(nav, startDestination = startDestination) {
            composable(Route.LOGIN) {
                LoginScreen(
                    auth = container.auth,
                    onBack = {
                        pendingLoginTarget = null
                        if (!nav.popBackStack()) {
                            nav.navigate(startDestination) { launchSingleTop = true }
                        }
                    },
                    oauthCallback = oauthCallback,
                    onOAuthCallbackHandled = onOAuthCallbackHandled,
                )
            }
            composable(Route.HOME) {
                if (activeSession == null) {
                    SignInPromptScreen(
                        title = "仓库",
                        message = "登录后查看你拥有和关注的仓库。公开项目可以先在探索中浏览。",
                        onSignIn = openLogin,
                        onExplore = openExplore,
                    )
                } else {
                    HomeScreen(
                        session = activeSession,
                        feed = container.feed,
                        auth = container.auth,
                        onOpenRepo = { nav.navigate(Route.repository(it)) },
                        username = username,
                        recentRepos = container.recentRepos,
                    )
                }
            }
            composable(Route.EXPLORE) {
                if (activeSession == null) {
                    GuestExploreScreen(
                        onOpenPage = openUrl,
                        onOpenExample = { repo -> nav.navigate(Route.publicRepo(repo)) },
                        onSignIn = openLogin,
                    )
                } else {
                    ExploreScreen(
                        session = activeSession,
                        feed = container.feed,
                        onOpenRepo = { nav.navigate(Route.repository(it)) },
                    )
                }
            }
            composable(Route.ACTIVITY) { entry ->
                val refresh by entry.savedStateHandle
                    .getStateFlow(Route.KEY_REFRESH, false)
                    .collectAsStateWithLifecycle()
                when {
                    activeSession == null -> SignInPromptScreen(
                        title = "动态",
                        message = "登录后查看关注项目的更新与参与的讨论。你的关注范围和阅读记录只属于当前账号。",
                        onSignIn = openLogin,
                        onExplore = openExplore,
                    )
                    username == null -> IdentityRequiredScreen("动态", container.auth)
                    else -> ActivityScreen(
                        session = activeSession,
                        activity = container.activity,
                        username = username,
                        onOpenRepo = { nav.navigate(Route.repository(it)) },
                        onOpenWork = { repo, type, number ->
                            nav.navigate(Route.workDetail(repo, type, number))
                        },
                        onOpenWatch = { nav.navigate(Route.ACTIVITY_WATCH) },
                        refresh = refresh,
                        onRefreshConsumed = { entry.savedStateHandle[Route.KEY_REFRESH] = false },
                    )
                }
            }
            composable(Route.MINE) {
                if (activeSession == null) {
                    GuestSettingsScreen(
                        onSignIn = openLogin,
                        onExplore = openExplore,
                        onOpenAbout = { nav.navigate(Route.ABOUT) },
                    )
                } else {
                    SettingsScreen(
                        auth = container.auth,
                        onOpenMyIssues = { nav.navigate(Route.MY_ISSUES) },
                        onOpenLogin = openLogin,
                        onOpenDownloads = { nav.navigate(Route.DOWNLOADS) },
                        onOpenAbout = { nav.navigate(Route.ABOUT) },
                        onOpenAccountInfo = { nav.navigate(Route.ACCOUNT_INFO) },
                        onOpenWorkspaces = { nav.navigate(Route.WORKSPACES) },
                        onOpenOrgHub = { slug -> nav.navigate("org-hub?slug=${Uri.encode(slug)}") },
                    )
                }
            }
            composable(Route.ABOUT) {
                AboutScreen(onBack = { nav.popBackStack() })
            }
            composable(
                Route.PUBLIC_REPO,
                arguments = listOf(navArgument("repo") { type = NavType.StringType }),
            ) { entry ->
                GuestPublicRepoScreen(
                    repoPath = entry.arguments?.getString("repo").orEmpty(),
                    publicRepos = publicRepos,
                    onBack = { nav.popBackStack() },
                    onOpenExternal = openExternal,
                )
            }
            if (activeSession != null) {
                composable(Route.ACTIVITY_WATCH) {
                    ActivityWatchScreen(
                        session = activeSession,
                        username = username,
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
                composable(Route.ACCOUNT_INFO) {
                    AccountInfoScreen(
                        session = activeSession,
                        accounts = container.accountInfo,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(Route.WORKSPACES) {
                    WorkspaceScreen(
                        session = activeSession,
                        workspaces = container.workspaces,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Route.ISSUE_COLLAB,
                    arguments = listOf(
                        navArgument("repo") { type = NavType.StringType },
                        navArgument("type") { type = NavType.StringType },
                        navArgument("number") { type = NavType.StringType },
                    ),
                ) { entry ->
                    IssueCollabScreen(
                        session = activeSession,
                        repoPath = entry.arguments?.getString("repo").orEmpty(),
                        number = entry.arguments?.getString("number").orEmpty(),
                        isPull = entry.arguments?.getString("type") == "pull",
                        collab = container.issueCollab,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Route.CREATE_PULL,
                    arguments = listOf(navArgument("repo") { type = NavType.StringType }),
                ) { entry ->
                    CreatePullScreen(
                        session = activeSession,
                        repoPath = entry.arguments?.getString("repo").orEmpty(),
                        collab = container.issueCollab,
                        onBack = { nav.popBackStack() },
                        onCreated = {
                            nav.previousBackStackEntry?.savedStateHandle?.set(Route.KEY_REFRESH, true)
                            nav.popBackStack()
                        },
                    )
                }
                composable(
                    route = Route.GIT_COMMITS,
                    arguments = listOf(navArgument("repo") { type = NavType.StringType }),
                ) { entry ->
                    GitCommitsScreen(
                        session = activeSession,
                        repoPath = entry.arguments?.getString("repo").orEmpty(),
                        platform = container.platform,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Route.BUILD_CONTROL,
                    arguments = listOf(navArgument("repo") { type = NavType.StringType }),
                ) { entry ->
                    BuildTriggerScreen(
                        session = activeSession,
                        repoPath = entry.arguments?.getString("repo").orEmpty(),
                        platform = container.platform,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Route.LATEST_RELEASE,
                    arguments = listOf(navArgument("repo") { type = NavType.StringType }),
                ) { entry ->
                    val repo = entry.arguments?.getString("repo").orEmpty()
                    LaunchedEffect(repo) {
                        runCatching { container.platform.latestRelease(activeSession, repo).id }
                            .onSuccess { id ->
                                if (id != null) {
                                    nav.navigate(Route.releaseDetail(repo, id)) {
                                        popUpTo(Route.LATEST_RELEASE) { inclusive = true }
                                    }
                                } else {
                                    nav.popBackStack()
                                }
                            }
                            .onFailure { nav.popBackStack() }
                    }
                    androidx.compose.foundation.layout.Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) { androidx.compose.material3.CircularProgressIndicator() }
                }
                composable(
                    route = Route.ORG_HUB,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType; defaultValue = "" }),
                ) { entry ->
                    OrgHubScreen(
                        session = activeSession,
                        orgs = container.orgs,
                        insights = container.insights,
                        initialSlug = entry.arguments?.getString("slug").orEmpty(),
                        onOpenAdmin = { nav.navigate(Route.ADMIN) },
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(Route.ADMIN) {
                    AdminScreen(
                        session = activeSession,
                        admin = container.admin,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(Route.DOWNLOADS) {
                    if (username == null) {
                        IdentityRequiredScreen("下载", container.auth, onBack = { nav.popBackStack() })
                    } else {
                        DownloadsScreen(
                            session = activeSession,
                            username = username,
                            downloads = container.downloads,
                            onBack = { nav.popBackStack() },
                        )
                    }
                }
                composable(
                    route = Route.REPOSITORY,
                    arguments = listOf(navArgument("repo") { type = NavType.StringType }),
                ) { entry ->
                    val repo = entry.arguments?.getString("repo").orEmpty()
                    RepositoryRoute(nav, entry, activeSession, repo, container, RepositoryTab.OVERVIEW, username)
                }
                composable(
                    route = Route.CODE,
                    arguments = listOf(navArgument("repo") { type = NavType.StringType }),
                ) { entry ->
                    val repo = entry.arguments?.getString("repo").orEmpty()
                    RepositoryRoute(nav, entry, activeSession, repo, container, RepositoryTab.CODE, username)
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
                        onOpenLatestRelease = { nav.navigate("repository/${Uri.encode(repo)}/latest-release") },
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
                        username = username,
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
                    val tab = if (type == WorkType.ISSUE) RepositoryTab.ISSUES else RepositoryTab.PULLS
                    RepositoryRoute(nav, entry, activeSession, repo, container, tab, username)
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
                        onOpenCollab = { nav.navigate("repository/${Uri.encode(repo)}/collab/issue/${Uri.encode(number)}") },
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

private fun routeForLoginReturn(nav: NavHostController): String? {
    val entry = nav.currentBackStackEntry ?: return null
    val pattern = entry.destination.route ?: return null
    if (pattern == Route.LOGIN) return null
    var route = pattern
    entry.arguments?.keySet()?.forEach { key ->
        route = route.replace("{$key}", Uri.encode(entry.arguments?.getString(key).orEmpty()))
    }
    return route
}

@Composable
private fun RepositoryRoute(
    nav: androidx.navigation.NavHostController,
    entry: androidx.navigation.NavBackStackEntry,
    session: dev.h1s97x.cnbpocket.core.session.CnbSession,
    repo: String,
    container: AppContainer,
    initialTab: RepositoryTab,
    username: String?,
) {
    LaunchedEffect(session.generation, repo, username) {
        if (username != null) container.recentRepos.record(session.host.id, username, repo)
    }
    val refresh by entry.savedStateHandle
        .getStateFlow(Route.KEY_REFRESH, false)
        .collectAsStateWithLifecycle()
    RepositoryScreen(
        session = session,
        repoPath = repo,
        repositories = container.repos,
        onBack = { nav.popBackStack() },
        onOpenBuilds = { nav.navigate(Route.buildList(repo)) },
        onOpenReleases = { nav.navigate(Route.releaseList(repo)) },
            onOpenWorkDetail = { type, number ->
                nav.navigate(Route.workDetail(repo, type, number))
            },
        onCreateIssue = { nav.navigate(Route.issueEditor(repo, IssueEditorMode.CREATE)) },
        onCreatePull = { nav.navigate("repository/${Uri.encode(repo)}/create-pull") },
        onOpenCommits = { nav.navigate("repository/${Uri.encode(repo)}/commits") },
        onOpenBuildControl = { nav.navigate("repository/${Uri.encode(repo)}/build-control") },
        initialTab = initialTab,
        refresh = refresh,
        onRefreshConsumed = { entry.savedStateHandle[Route.KEY_REFRESH] = false },
        username = username,
        readingPositions = container.readingPositions,
    )
}
