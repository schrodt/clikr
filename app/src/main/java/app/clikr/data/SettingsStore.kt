package app.clikr.data

import android.content.Context
import app.clikr.audio.SoundSet
import app.clikr.domain.Accent
import app.clikr.domain.MetronomeConfig
import app.clikr.domain.Subdivision
import app.clikr.domain.TimeSignature
import app.clikr.domain.clampBpm
import app.clikr.domain.defaultAccents
import app.clikr.domain.fittedTo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Hell, dunkel oder wie im System eingestellt. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val soundSet: SoundSet = SoundSet.CLICK,
    val volume: Float = 0.8f,
    val keepScreenOn: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val exampleCreated: Boolean = false,
    /** Version, deren Hinweise zuletzt gezeigt wurden (oder in der die App neu installiert wurde). */
    val lastSeenVersion: String? = null,
)

/** Einstellungen und das zuletzt benutzte Metronom, gespeichert in SharedPreferences. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("clikr", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    fun update(change: (Settings) -> Settings) {
        val s = change(_settings.value)
        _settings.value = s
        prefs.edit()
            .putString("soundSet", s.soundSet.name)
            .putFloat("volume", s.volume)
            .putBoolean("keepScreenOn", s.keepScreenOn)
            .putString("themeMode", s.themeMode.name)
            .putBoolean("exampleCreated", s.exampleCreated)
            .putString("lastSeenVersion", s.lastSeenVersion)
            .apply()
    }

    private fun readSettings() = Settings(
        soundSet = runCatching { SoundSet.valueOf(prefs.getString("soundSet", null)!!) }.getOrDefault(SoundSet.CLICK),
        volume = prefs.getFloat("volume", 0.8f),
        keepScreenOn = prefs.getBoolean("keepScreenOn", true),
        themeMode = runCatching { ThemeMode.valueOf(prefs.getString("themeMode", null)!!) }.getOrDefault(ThemeMode.SYSTEM),
        exampleCreated = prefs.getBoolean("exampleCreated", false),
        lastSeenVersion = prefs.getString("lastSeenVersion", null),
    )

    fun readMetronome(): MetronomeConfig {
        val sig = TimeSignature.parse(prefs.getString("m.sig", "") ?: "") ?: TimeSignature.FOUR_FOUR
        val accents = prefs.getString("m.accents", null)
            ?.split(',')?.mapNotNull { runCatching { Accent.valueOf(it) }.getOrNull() }
            ?.fittedTo(sig) ?: defaultAccents(sig)
        return MetronomeConfig(
            bpm = clampBpm(prefs.getInt("m.bpm", 120)),
            sig = sig,
            accents = accents,
            subdivision = runCatching { Subdivision.valueOf(prefs.getString("m.sub", null)!!) }.getOrDefault(Subdivision.NONE),
        )
    }

    fun saveMetronome(c: MetronomeConfig) {
        prefs.edit()
            .putInt("m.bpm", c.bpm)
            .putString("m.sig", c.sig.toString())
            .putString("m.accents", c.accents.joinToString(",") { it.name })
            .putString("m.sub", c.subdivision.name)
            .apply()
    }
}
