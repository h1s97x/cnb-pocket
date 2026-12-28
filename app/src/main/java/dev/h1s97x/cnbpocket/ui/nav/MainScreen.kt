package dev.h1s97x.cnbpocket.ui.nav

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState

internal enum class MainTab(val route: String, val label: String, val icon: ImageVector) {
    REPOSITORIES(Route.HOME, "仓库", Icons.Default.Home),
    ACTIVITY(Route.ACTIVITY, "动态", Icons.Default.Notifications),
    EXPLORE(Route.EXPLORE, "探索", Icons.Default.Search),
    MINE(Route.MINE, "我的", Icons.Default.Person),
}

@Composable
internal fun MainScreen(
    nav: NavHostController,
    startDestination: String,
    builder: NavGraphBuilder.() -> Unit,
) {
    val entry by nav.currentBackStackEntryAsState()
    val selected = MainTab.entries.firstOrNull { it.route == entry?.destination?.route }
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (selected != null) {
                NavigationBar {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == selected,
                            onClick = {
                                if (tab != selected) {
                                    nav.navigate(tab.route) {
                                        launchSingleTop = true
                                        restoreState = true
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                selectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                indicatorColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            startDestination = startDestination,
            builder = builder,
        )
    }
}
