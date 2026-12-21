package app.clikr

import android.app.Application
import android.content.Context
import android.net.Uri
import app.clikr.audio.Player
import app.clikr.data.SettingsStore
import app.clikr.data.SongRepository
import app.clikr.data.db.AppDatabase
import app.clikr.domain.exampleSong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import app.clikr.ui.WhatsNew

/** Hält die app-weiten Objekte (einfache manuelle Dependency Injection). */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val settings = SettingsStore(context)
    val songs = SongRepository(AppDatabase.create(context).songs())
    val player = Player(context, settings, scope)
    /** true, solange die Hinweise zur neuen Version angezeigt werden sollen. */
    val whatsNew = MutableStateFlow(false)
    /** Datei mit Songs, die importiert werden soll (aus der Dateiauswahl oder von einer anderen App). */
    val pendingImport = MutableStateFlow<Uri?>(null)
}

class ClikrApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Nach einem Update einmal zeigen, was neu ist; bei einer Neuinstallation nicht.
        val s = container.settings.settings.value
        val version = BuildConfig.VERSION_NAME
        if (WhatsNew.pending(version, s.lastSeenVersion, existingUser = s.exampleCreated)) {
            container.whatsNew.value = true
        } else if (s.lastSeenVersion != version) {
            container.settings.update { it.copy(lastSeenVersion = version) }
        }
        // Beim ersten Start einen Beispielsong anlegen, der die Song-Funktionen zeigt.
        if (!container.settings.settings.value.exampleCreated) {
            container.scope.launch {
                container.songs.save(exampleSong())
                container.settings.update { it.copy(exampleCreated = true) }
            }
        }
    }
}
