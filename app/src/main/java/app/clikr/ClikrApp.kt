package app.clikr

import android.app.Application
import android.content.Context
import app.clikr.audio.Player
import app.clikr.data.SettingsStore
import app.clikr.data.SongRepository
import app.clikr.data.db.AppDatabase
import app.clikr.domain.exampleSong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Hält die app-weiten Objekte (einfache manuelle Dependency Injection). */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val settings = SettingsStore(context)
    val songs = SongRepository(AppDatabase.create(context).songs())
    val player = Player(context, settings, scope)
}

class ClikrApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Beim ersten Start einen Beispielsong anlegen, der die Song-Funktionen zeigt.
        if (!container.settings.settings.value.exampleCreated) {
            container.scope.launch {
                container.songs.save(exampleSong())
                container.settings.update { it.copy(exampleCreated = true) }
            }
        }
    }
}
