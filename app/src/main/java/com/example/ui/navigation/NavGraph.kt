package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.StrumaryBottomNavigation
import com.example.ui.components.StrumaryTopAppBar
import com.example.ui.screens.*
import com.example.ui.theme.StrumaryTheme
import com.example.ui.viewmodel.SongViewModel

@Composable
fun StrumaryNavApp(
    viewModel: SongViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "home"

    val stageModeEnabled by viewModel.stageModeEnabled.collectAsState()

    StrumaryTheme(stageMode = stageModeEnabled) {
        val showBottomBar = currentRoute in listOf("home", "create", "setlists", "profile")

        Scaffold(
            topBar = {
                if (showBottomBar) {
                    StrumaryTopAppBar(
                        title = "STRUMARY",
                        stageModeEnabled = stageModeEnabled,
                        onToggleStageMode = { viewModel.toggleStageMode() },
                        onSettingsClick = { navController.navigate("profile") }
                    )
                }
            },
            bottomBar = {
                if (showBottomBar) {
                    StrumaryBottomNavigation(
                        currentRoute = currentRoute,
                        onNavigate = { route ->
                            if (currentRoute != route) {
                                navController.navigate(route) {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                NavHost(
                    navController = navController,
                    startDestination = "home"
                ) {
                    composable("home") {
                        HomeScreen(
                            viewModel = viewModel,
                            onOpenSong = { songId ->
                                navController.navigate("song_reader/$songId")
                            }
                        )
                    }

                    composable(
                        route = "song_reader/{songId}",
                        arguments = listOf(navArgument("songId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val songId = backStackEntry.arguments?.getLong("songId") ?: 1L
                        SongReaderScreen(
                            songId = songId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("create") {
                        CreateSongScreen(
                            viewModel = viewModel,
                            onSongCreated = { newSongId ->
                                navController.navigate("song_reader/$newSongId")
                            }
                        )
                    }

                    composable("setlists") {
                        SetlistScreen(
                            viewModel = viewModel,
                            onOpenSong = { songId ->
                                navController.navigate("song_reader/$songId")
                            }
                        )
                    }

                    composable("profile") {
                        ProfileScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
