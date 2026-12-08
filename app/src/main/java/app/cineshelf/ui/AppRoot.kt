package app.cineshelf.ui

import android.net.Uri
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavGraph.Companion.findStartDestination
import app.cineshelf.data.CatalogViewModel

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIST = "list"
    const val SOURCES = "sources"
    const val DETAIL = "detail/{id}"
    const val PLAYER = "player/{id}"
    fun detail(id: String) = "detail/${Uri.encode(id)}"
    fun player(id: String) = "player/${Uri.encode(id)}"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Filled.Home),
    Tab(Routes.SEARCH, "Search", Icons.Filled.Search),
    Tab(Routes.LIST, "My List", Icons.Filled.Bookmarks),
    Tab(Routes.SOURCES, "Sources", Icons.Filled.Settings),
)

@Composable
fun AppRoot(vm: CatalogViewModel = viewModel()) {
    val nav = rememberNavController()
    val state by vm.state.collectAsStateWithLifecycle()
    val addState by vm.addState.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val showBar = tabs.any { tab -> entry?.destination?.hierarchy?.any { it.route == tab.route } == true }

    fun goTab(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = entry?.destination?.hierarchy?.any { it.route == tab.route } == true,
                            onClick = { goTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = Amber,
                                selectedTextColor = Amber,
                            ),
                        )
                    }
                }
            }
        },
    ) { inner ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = if (showBar) Modifier.padding(inner) else Modifier.navigationBarsPadding(),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    state = state,
                    onOpen = { nav.navigate(Routes.detail(it)) },
                    onPlay = { nav.navigate(Routes.player(it)) },
                    onToggleList = vm::toggleMyList,
                    onRetry = vm::refresh,
                    onOpenSources = { goTab(Routes.SOURCES) },
                )
            }
            composable(Routes.SEARCH) { SearchScreen(state) { nav.navigate(Routes.detail(it)) } }
            composable(Routes.LIST) { MyListScreen(state) { nav.navigate(Routes.detail(it)) } }
            composable(Routes.SOURCES) {
                SourcesScreen(
                    state = state,
                    addState = addState,
                    onAdd = vm::addSource,
                    onRemove = vm::removeSource,
                    onRefresh = vm::refresh,
                    onResetAdd = vm::resetAddState,
                )
            }
            composable(Routes.DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                DetailScreen(
                    state = state,
                    titleId = e.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onPlay = { nav.navigate(Routes.player(it)) },
                    onToggleList = vm::toggleMyList,
                )
            }
            composable(Routes.PLAYER, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                PlayerScreen(
                    state = state,
                    itemId = e.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onSaveProgress = vm::saveProgress,
                    onPlayNext = { next ->
                        nav.navigate(Routes.player(next)) { popUpTo(Routes.PLAYER) { inclusive = true } }
                    },
                )
            }
        }
    }
}
