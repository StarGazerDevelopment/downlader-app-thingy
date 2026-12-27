package com.stargazer.silo.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.stargazer.silo.AppGraph
import com.stargazer.silo.ui.components.MiniPlayer
import com.stargazer.silo.ui.screens.HomeScreen
import com.stargazer.silo.ui.screens.LibraryScreen
import com.stargazer.silo.ui.screens.PlaylistDetailScreen
import com.stargazer.silo.ui.screens.PlaylistsScreen
import com.stargazer.silo.ui.screens.PlayerScreen
import com.stargazer.silo.ui.screens.SettingsScreen
import com.stargazer.silo.ui.theme.Background
import com.stargazer.silo.ui.theme.Pure
import com.stargazer.silo.ui.theme.TextTertiary

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val PLAYLISTS = "playlists"
    const val SETTINGS = "settings"
    const val PLAYER = "player"
    const val PLAYLIST_DETAIL = "playlist/{playlistId}"
    fun playlistDetail(id: String) = "playlist/$id"
}

private data class Dest(val route: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    Dest(Routes.HOME, "Fetch", Icons.Rounded.Download),
    Dest(Routes.LIBRARY, "Library", Icons.Rounded.LibraryMusic),
    Dest(Routes.PLAYLISTS, "Playlists", Icons.Rounded.QueueMusic),
    Dest(Routes.SETTINGS, "Settings", Icons.Rounded.Settings),
)

@Composable
fun SiloRoot(initialUrl: String? = null) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showChrome = currentRoute != Routes.PLAYER

    val playback = AppGraph.playback
    val current by playback.current.collectAsStateWithLifecycle()
    val isPlaying by playback.isPlaying.collectAsStateWithLifecycle()

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box(Modifier.fillMaxSize().background(Background)) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                if (showChrome) {
                    Column {
                        AnimatedVisibility(
                            visible = current != null,
                            enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                        ) {
                            MiniPlayer(
                                onOpen = { navController.navigate(Routes.PLAYER) },
                            )
                        }
                        NavigationBar(containerColor = Background, tonalElevation = 0.dp) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Background,
                                        selectedTextColor = Pure,
                                        indicatorColor = Pure,
                                        unselectedIconColor = TextTertiary,
                                        unselectedTextColor = TextTertiary,
                                    ),
                                )
                            }
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        initialUrl = initialUrl,
                        onOpenPlayer = { navController.navigate(Routes.PLAYER) },
                    )
                }
                composable(Routes.LIBRARY) {
                    LibraryScreen(onOpenPlayer = { navController.navigate(Routes.PLAYER) })
                }
                composable(Routes.PLAYLISTS) {
                    PlaylistsScreen(
                        onOpenPlaylist = { id -> navController.navigate(Routes.playlistDetail(id)) },
                        onOpenPlayer = { navController.navigate(Routes.PLAYER) },
                    )
                }
                composable(
                    route = Routes.PLAYLIST_DETAIL,
                    arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
                ) { entry ->
                    PlaylistDetailScreen(
                        playlistId = entry.arguments?.getString("playlistId").orEmpty(),
                        onBack = { navController.popBackStack() },
                        onOpenPlayer = { navController.navigate(Routes.PLAYER) },
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen()
                }
                composable(Routes.PLAYER) {
                    PlayerScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
