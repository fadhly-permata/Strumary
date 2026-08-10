package fp.strumary.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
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
import fp.strumary.ui.components.StrumaryBottomNavigation
import fp.strumary.ui.components.StrumaryTopAppBar
import fp.strumary.ui.screens.*
import fp.strumary.ui.theme.StrumaryTheme
import fp.strumary.ui.viewmodel.SongViewModel

@Composable
fun StrumaryNavApp(
    viewModel: SongViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val rawRoute = navBackStackEntry?.destination?.route ?: "home"
    val currentRoute = rawRoute.substringBefore("?")

    val stageModeEnabled by viewModel.stageModeEnabled.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()

    var showMetronomeDialog by remember { mutableStateOf(false) }
    var showGuitarTunerDialog by remember { mutableStateOf(false) }
    var editorSaveAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    if (showMetronomeDialog) {
        fp.strumary.ui.components.MetronomeDialog(
            onDismiss = { showMetronomeDialog = false }
        )
    }

    if (showGuitarTunerDialog) {
        fp.strumary.ui.components.GuitarTunerDialog(
            onDismiss = { showGuitarTunerDialog = false }
        )
    }

    StrumaryTheme(stageMode = stageModeEnabled) {
        val showBottomBar = currentRoute in listOf("home", "create", "setlists", "profile")
        val isEditorScreen = currentRoute == "create"

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (showBottomBar) {
                    StrumaryTopAppBar(
                        title = "STRUMARY",
                        stageModeEnabled = stageModeEnabled,
                        onToggleStageMode = { viewModel.toggleStageMode() },
                        onMetronomeClick = { showMetronomeDialog = true },
                        isEditorScreen = isEditorScreen,
                        onSaveClick = { editorSaveAction?.invoke() }
                    )
                }
            },
            bottomBar = {
                if (showBottomBar) {
                    StrumaryBottomNavigation(
                        currentRoute = currentRoute,
                        appLanguage = appLanguage,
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
                            },
                            onMetronomeClick = { showMetronomeDialog = true },
                            onGuitarTunerClick = { showGuitarTunerDialog = true }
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
                            onBack = { navController.popBackStack() },
                            onEditSong = { id ->
                                navController.navigate("create?songId=$id")
                            },
                            onMetronomeClick = { showMetronomeDialog = true }
                        )
                    }

                    composable(
                        route = "create?songId={songId}",
                        arguments = listOf(navArgument("songId") { type = NavType.LongType; defaultValue = -1L })
                    ) { backStackEntry ->
                        val editSongId = backStackEntry.arguments?.getLong("songId") ?: -1L
                        CreateSongScreen(
                            songId = editSongId,
                            viewModel = viewModel,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate("home")
                                }
                            },
                            onSongCreated = { newSongId ->
                                navController.navigate("song_reader/$newSongId") {
                                    popUpTo("home")
                                }
                            },
                            onBindSaveAction = { action ->
                                editorSaveAction = action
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
                        ProfileScreen(
                            viewModel = viewModel,
                            onOpenLogs = { navController.navigate("logs") }
                        )
                    }

                    composable("logs") {
                        LogViewerScreen(
                            appLanguage = appLanguage,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
