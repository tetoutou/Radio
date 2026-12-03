package com.tetoutou.ondes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tetoutou.ondes.AppContainer
import com.tetoutou.ondes.ui.library.LibraryScreen
import com.tetoutou.ondes.ui.player.FullPlayer
import com.tetoutou.ondes.ui.player.MiniPlayer
import com.tetoutou.ondes.ui.player.PlayerActions
import com.tetoutou.ondes.ui.podcast.PodcastDetailScreen
import com.tetoutou.ondes.ui.podcast.PodcastsScreen
import com.tetoutou.ondes.ui.radio.RadioScreen

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Radio("radio", "Radio", Icons.Rounded.Radio),
    Podcasts("podcasts", "Podcasts", Icons.Rounded.Podcasts),
    Library("library", "Bibliothèque", Icons.Rounded.LibraryMusic),
}

@Composable
fun OndesRoot(container: AppContainer) {
    val nav = rememberNavController()
    val player by container.player.state.collectAsStateWithLifecycle()
    val favorites by container.library.favorites.collectAsStateWithLifecycle()
    var expanded by rememberSaveable { mutableStateOf(false) }

    val actions = PlayerActions(
        togglePlay = container.player::togglePlay,
        seekTo = container.player::seekTo,
        seekBy = container.player::seekBy,
        cycleSpeed = container.player::cycleSpeed,
        setSleepTimer = container.player::setSleepTimer,
        stop = {
            expanded = false
            container.player.stop()
        },
    )

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Column {
                    AnimatedVisibility(
                        visible = player.item != null,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                    ) {
                        MiniPlayer(
                            state = player,
                            onExpand = { expanded = true },
                            onTogglePlay = container.player::togglePlay,
                            onClose = container.player::stop,
                        )
                    }
                    BottomBar(nav)
                }
            },
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = Tab.Radio.route,
                modifier = Modifier.padding(padding),
                enterTransition = { fadeIn(tween(220)) },
                exitTransition = { fadeOut(tween(160)) },
            ) {
                composable(Tab.Radio.route) { RadioScreen(container) }
                composable(Tab.Podcasts.route) {
                    PodcastsScreen(container, onOpenPodcast = { nav.navigate("podcast/${it.id}") })
                }
                composable(Tab.Library.route) {
                    LibraryScreen(container, onOpenPodcast = { nav.navigate("podcast/${it.id}") })
                }
                composable(
                    "podcast/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { entry ->
                    PodcastDetailScreen(
                        container = container,
                        podcastId = entry.arguments?.getLong("id") ?: 0L,
                        onBack = { nav.popBackStack() },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded && player.item != null,
            enter = slideInVertically(tween(380)) { it } + fadeIn(tween(250)),
            exit = slideOutVertically(tween(320)) { it } + fadeOut(tween(250)),
        ) {
            val station = player.item?.station
            FullPlayer(
                state = player,
                isFavorite = station != null && favorites.any { it.stationuuid == station.stationuuid },
                onToggleFavorite = station?.let { s -> { container.library.toggleFavorite(s) } },
                actions = actions,
                onCollapse = { expanded = false },
            )
        }
    }

    BackHandler(enabled = expanded) { expanded = false }
}

@Composable
private fun BottomBar(nav: NavHostController) {
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Tab.entries.forEach { tab ->
            val selected = destination?.hierarchy?.any { it.route == tab.route } == true ||
                (tab == Tab.Podcasts && destination?.route?.startsWith("podcast/") == true)
            NavigationBarItem(
                selected = selected,
                onClick = {
                    nav.navigate(tab.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
