package dev.h1s97x.cnbpocket.ui.nav

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.h1s97x.cnbpocket.AppContainer
import dev.h1s97x.cnbpocket.ui.activity.ActivityScreen
import dev.h1s97x.cnbpocket.ui.build.BuildDetailScreen
import dev.h1s97x.cnbpocket.ui.build.BuildListScreen
import dev.h1s97x.cnbpocket.ui.home.HomeScreen
import dev.h1s97x.cnbpocket.ui.login.LoginScreen
import dev.h1s97x.cnbpocket.ui.repository.RepositoryDetailScreen
import dev.h1s97x.cnbpocket.ui.settings.SettingsScreen
import dev.h1s97x.cnbpocket.ui.work.WorkDetailScreen
import dev.h1s97x.cnbpocket.ui.work.WorkListScreen
import dev.h1s97x.cnbpocket.ui.work.WorkType

object Route {
    const val LOGIN = "login"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val ACTIVITY = "activity"
    const val REPOSITORY = "repository/{repo}"
    const val WORK_LIST = "repository/{repo}/work/{type}"
    const val WORK_DETAIL = "repository/{repo}/work/{type}/{number}"
    const val BUILD_LIST = "repository/{repo}/builds"
    const val BUILD_DETAIL = "repository/{repo}/builds/{sn}"

    fun repository(repo: String) = "repository/${Uri.encode(repo)}"

    fun workList(repo: String, type: WorkType) =
        "repository/${Uri.encode(repo)}/work/${type.name}"

    fun workDetail(repo: String, type: WorkType, number: String) =
        "repository/${Uri.encode(repo)}/work/${type.name}/${Uri.encode(number)}"

    fun buildList(repo: String) = "repository/${Uri.encode(repo)}/builds"

    fun buildDetail(repo: String, sn: String) =
        "repository/${Uri.encode(repo)}/builds/${Uri.encode(sn)}"
}

@Composable
fun AppNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val start = if (container.auth.hasToken()) Route.HOME else Route.LOGIN

    NavHost(navController = nav, startDestination = start) {
        composable(Route.LOGIN) {
            LoginScreen(
                auth = container.auth,
                onSignedIn = {
                    nav.navigate(Route.HOME) {
                        popUpTo(Route.LOGIN) { inclusive = true }
                    }
                },
            )
        }
        composable(Route.HOME) {
            HomeScreen(
                feed = container.feed,
                auth = container.auth,
                onOpenSettings = { nav.navigate(Route.SETTINGS) },
                onOpenRepo = { nav.navigate(Route.repository(it)) },
                onOpenActivity = { nav.navigate(Route.ACTIVITY) },
            )
        }
        composable(Route.ACTIVITY) {
            ActivityScreen(
                activity = container.activity,
                reads = container.activityReads,
                settings = container.settings,
                onBack = { nav.popBackStack() },
                onOpenRepo = { nav.navigate(Route.repository(it)) },
                onOpenWork = { repo, type, number ->
                    nav.navigate(Route.workDetail(repo, type, number))
                },
            )
        }
        composable(Route.SETTINGS) {
            SettingsScreen(
                auth = container.auth,
                onBack = { nav.popBackStack() },
                onSignedOut = {
                    nav.navigate(Route.LOGIN) { popUpTo(0) { inclusive = true } }
                },
            )
        }
        composable(
            route = Route.REPOSITORY,
            arguments = listOf(navArgument("repo") { type = NavType.StringType }),
        ) { entry ->
            val repo = entry.arguments?.getString("repo").orEmpty()
            RepositoryDetailScreen(
                repoPath = repo,
                repositories = container.repos,
                onBack = { nav.popBackStack() },
                onOpenIssues = { nav.navigate(Route.workList(repo, WorkType.ISSUE)) },
                onOpenPulls = { nav.navigate(Route.workList(repo, WorkType.PULL)) },
                onOpenBuilds = { nav.navigate(Route.buildList(repo)) },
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
            WorkListScreen(
                repoPath = repo,
                type = type,
                repositories = container.repos,
                onBack = { nav.popBackStack() },
                onOpenDetail = { nav.navigate(Route.workDetail(repo, type, it)) },
            )
        }
        composable(
            route = Route.WORK_DETAIL,
            arguments = listOf(
                navArgument("repo") { type = NavType.StringType },
                navArgument("type") { type = NavType.StringType },
                navArgument("number") { type = NavType.StringType },
            ),
        ) { entry ->
            val repo = entry.arguments?.getString("repo").orEmpty()
            val type = WorkType.valueOf(entry.arguments?.getString("type").orEmpty())
            val number = entry.arguments?.getString("number").orEmpty()
            WorkDetailScreen(
                repoPath = repo,
                type = type,
                number = number,
                repositories = container.repos,
                onBack = { nav.popBackStack() },
            )
        }
        composable(
            route = Route.BUILD_LIST,
            arguments = listOf(navArgument("repo") { type = NavType.StringType }),
        ) { entry ->
            val repo = entry.arguments?.getString("repo").orEmpty()
            BuildListScreen(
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
                repoPath = repo,
                sn = sn,
                repositories = container.repos,
                onBack = { nav.popBackStack() },
            )
        }
    }
}
