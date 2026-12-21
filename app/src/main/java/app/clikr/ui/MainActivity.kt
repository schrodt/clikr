package app.clikr.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.IntentCompat
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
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
import app.clikr.BuildConfig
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
        val container = (application as ClikrApp).container
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle()
            val dark = settings.themeMode.isDark()
            // Statusleiste und Navigationsleiste passend zum gewählten Design, nicht nur zum System.
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(DarkPalette.ink.toArgb())
                else SystemBarStyle.light(LightPalette.ink.toArgb(), DarkPalette.ink.toArgb())
                enableEdgeToEdge(style, style)
            }
            CompositionLocalProvider(LocalContainer provides container) {
                ClikrTheme(dark = dark) {
                    KeepScreenOn()
                    ClikrNav()
                    ImportHost()
                    val whatsNew by container.whatsNew.collectAsStateWithLifecycle()
                    if (whatsNew) WhatsNewDialog(BuildConfig.VERSION_NAME) {
                        container.whatsNew.value = false
                        container.settings.update { it.copy(lastSeenVersion = BuildConfig.VERSION_NAME) }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Eine Song-Datei, die eine andere App an clikr schickt (Öffnen mit / Teilen), zum Import vormerken. */
    private fun handleIntent(intent: Intent?) {
        val uri = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        } ?: return
        (application as ClikrApp).container.pendingImport.value = uri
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
    val showNav = Tab.entries.any { it.route == route }
    val form = currentFormFactor()

    fun go(tab: Tab) = nav.navigate(tab.route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    CompositionLocalProvider(LocalFormFactor provides form) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showNav && !form.hasRail) {
                    NavigationBar(containerColor = Brand.Ink) {
                        Tab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = route == tab.route,
                                onClick = { go(tab) },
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
            Row(Modifier.padding(padding).consumeWindowInsets(padding)) {
                if (showNav && form.hasRail) {
                    NavigationRail(
                        containerColor = Brand.Ink,
                        header = { Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp)) },
                    ) {
                        Tab.entries.forEach { tab ->
                            // Quer am Handy ist wenig Höhe: nur Symbole, der Name steckt dann in der Beschreibung.
                            val iconsOnly = form == FormFactor.PhoneLandscape
                            NavigationRailItem(
                                selected = route == tab.route,
                                onClick = { go(tab) },
                                icon = { Icon(tab.icon, contentDescription = if (iconsOnly) stringResource(tab.label) else null) },
                                label = if (iconsOnly) null else ({ Text(stringResource(tab.label)) }),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Brand.Green,
                                    selectedTextColor = Brand.Green,
                                    indicatorColor = Brand.GreenContainer,
                                ),
                            )
                        }
                    }
                    VerticalDivider(color = Brand.SurfaceHigh)
                }
                NavHost(nav, startDestination = Tab.METRONOME.route, modifier = Modifier.weight(1f)) {
                    composable(Tab.METRONOME.route) { MetronomeScreen() }
                    composable(Tab.SONGS.route) {
                        if (form == FormFactor.TabletWide) {
                            SongsWithEditor(onPlay = { id -> nav.navigate("play/$id") })
                        } else {
                            SongsScreen(onOpen = { id -> nav.navigate("song/$id") })
                        }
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
    }
}

/** Tablet quer: Song-Liste links, der gewählte Song rechts im Editor. */
@Composable
private fun SongsWithEditor(onPlay: (Long) -> Unit) {
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    Row(Modifier.fillMaxSize()) {
        SongsScreen(onOpen = { selected = it }, selected = selected, modifier = Modifier.width(340.dp).fillMaxHeight())
        VerticalDivider(color = Brand.SurfaceHigh)
        Box(Modifier.weight(1f).fillMaxHeight()) {
            val id = selected
            if (id == null) {
                Text(
                    stringResource(R.string.select_song_hint), color = Brand.TextMuted,
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                )
            } else {
                key(id) { SongEditorScreen(songId = id, onBack = { selected = null }, onPlay = onPlay, embedded = true) }
            }
        }
    }
}
