package app.clikr.audio

import android.content.Context
import app.clikr.data.SettingsStore
import app.clikr.domain.BeatPosition
import app.clikr.domain.Click
import app.clikr.domain.ClickLevel
import app.clikr.domain.ClickSource
import app.clikr.domain.MetronomeConfig
import app.clikr.domain.MetronomeSource
import app.clikr.domain.Song
import app.clikr.domain.SongPlan
import app.clikr.domain.SongSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Was gerade gespielt wird. */
sealed interface PlayMode {
    data object Idle : PlayMode
    data object Metronome : PlayMode
    data class SongMode(val plan: SongPlan, val loop: Boolean) : PlayMode
}

data class PlayerState(val mode: PlayMode = PlayMode.Idle, val position: BeatPosition? = null) {
    val isPlaying get() = mode != PlayMode.Idle
}

/**
 * Steuert die Wiedergabe für die ganze App: Metronom, Song und Klangvorschau. Hält während
 * der Wiedergabe einen Vordergrund-Dienst, damit sie bei gesperrtem Bildschirm weiterläuft.
 */
class Player(
    private val context: Context,
    private val settingsStore: SettingsStore,
    private val scope: CoroutineScope,
) {
    private val engine = ClickEngine(scope)
    private val mode = MutableStateFlow<PlayMode>(PlayMode.Idle)
    private var songSource: SongSource? = null

    private val _metronome = MutableStateFlow(settingsStore.readMetronome())
    val metronome: StateFlow<MetronomeConfig> = _metronome.asStateFlow()

    val state: StateFlow<PlayerState> = combine(mode, engine.position) { m, p -> PlayerState(m, p) }
        .stateIn(scope, SharingStarted.Eagerly, PlayerState())

    init {
        engine.onFinished = {
            mode.value = PlayMode.Idle
            PlaybackService.stop(context)
        }
        scope.launch {
            settingsStore.settings.collect { s ->
                engine.volume = s.volume
                if (engine.sounds?.set != s.soundSet) engine.sounds = SoundBank(s.soundSet, engine.sampleRate)
            }
        }
    }

    fun updateMetronome(change: (MetronomeConfig) -> MetronomeConfig) {
        val c = change(_metronome.value)
        _metronome.value = c
        settingsStore.saveMetronome(c)
    }

    fun toggleMetronome() {
        if (mode.value == PlayMode.Metronome) stop() else {
            mode.value = PlayMode.Metronome
            engine.play(MetronomeSource { _metronome.value })
            PlaybackService.start(context)
        }
    }

    fun playSong(song: Song, startSegment: Int = 0, loop: Boolean = false) {
        val plan = SongPlan(song)
        if (plan.segments.isEmpty()) return
        startPlan(plan, startSegment, loop)
        PlaybackService.start(context)
    }

    private fun startPlan(plan: SongPlan, startSegment: Int, loop: Boolean) {
        val source = plan.source(startSegment.coerceIn(0, plan.segments.lastIndex), loop)
        songSource = source
        mode.value = PlayMode.SongMode(plan, loop)
        engine.play(source)
    }

    /** Springt im laufenden Song zum Abschnitt [segment]. */
    fun jumpTo(segment: Int) {
        val m = mode.value as? PlayMode.SongMode ?: return
        startPlan(m.plan, segment, m.loop)
    }

    fun setLoop(loop: Boolean) {
        val m = mode.value as? PlayMode.SongMode ?: return
        songSource?.loop = loop
        mode.value = m.copy(loop = loop)
    }

    /** Spielt einen einzelnen Klang zum Anhören, wenn gerade nichts läuft. */
    fun preview(level: ClickLevel) {
        if (mode.value != PlayMode.Idle) return
        var done = false
        engine.play(ClickSource { if (done) null else Click(0.0, level).also { done = true } })
    }

    fun stop() {
        engine.stop()
        songSource = null
        mode.value = PlayMode.Idle
        PlaybackService.stop(context)
    }
}
