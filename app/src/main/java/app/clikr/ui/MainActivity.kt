package app.clikr.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.clikr.AppContainer
import app.clikr.ClikrApp
import app.clikr.R

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("kein AppContainer") }

private enum class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    METRONOME("metronome", R.string.tab_metronome, Icons.Filled.Timer),
    SONGS("songs", R.string.tab_songs, Icons.AutoMirrored.Filled.QueueMusic),
    SETTINGS("settings", R.string.tab_settings, Icons.Filled.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ink = Brand.Ink.toArgb()
        enableEdgeToEdge(SystemBarStyle.dark(ink), SystemBarStyle.dark(ink))
        val container = (application as ClikrApp).container
        setContent {
            CompositionLocalProvider(LocalContainer provides container) {
                ClikrTheme { KeepScreenOn(); ClikrNav() }
            }
        }
    }

    /** Bildschirm während der Wiedergabe anlassen, wenn so eingestellt. */
    @Composable
    private fun KeepScreenOn() {
        val c = LocalContainer.current
        val playing by c.player.state.collectAsStateWithLifecycle()
        val settings by c.settings.settings.collectAsStateWithLifecycle()
        val on = playing.isPlaying && settings.keepScreenOn
        LaunchedEffect(on) {
            if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

@Composable
private fun ClikrNav() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = Tab.entries.any { it.route == route }
    Scaffold(
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = Brand.Ink.copy(alpha = 1f)) {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Brand.Green,
                                selectedTextColor = Brand.Green,
                                indicatorColor = Brand.GreenContainer,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Tab.METRONOME.route, modifier = Modifier.padding(padding)) {
            composable(Tab.METRONOME.route) { MetronomeScreen() }
            composable(Tab.SONGS.route) {
                SongsScreen(onOpen = { id -> nav.navigate("song/$id") })
            }
            composable(Tab.SETTINGS.route) { SettingsScreen() }
            composable("song/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                SongEditorScreen(
                    songId = e.arguments!!.getLong("id"),
                    onBack = { nav.popBackStack() },
                    onPlay = { id -> nav.navigate("play/$id") },
                )
            }
            composable("play/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                SongPlayScreen(songId = e.arguments!!.getLong("id"), onBack = { nav.popBackStack() })
            }
        }
    }
}
