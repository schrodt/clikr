package app.clikr.data

import app.clikr.domain.ArrangementItem
import app.clikr.domain.Song
import app.clikr.domain.clampBpm
import app.clikr.domain.fittedTo
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * Datei-Format für Export und Import von Songs (Backup und Teilen):
 * `{"format":"clikr-songs","version":1,"songs":[…]}`, jeder Song im selben Format wie in der Datenbank.
 */
@Serializable
data class SongFile(
    val format: String = SongExchange.FORMAT,
    val version: Int = SongExchange.VERSION,
    /** clikr-Version, die die Datei geschrieben hat; nur zur Information. */
    val app: String? = null,
    val songs: List<Song> = emptyList(),
)

/** Warum eine Datei nicht importiert werden kann. */
class ImportException(val reason: Reason) : Exception(reason.name) {
    enum class Reason { NOT_CLIKR, NEWER_VERSION, EMPTY }
}

object SongExchange {
    const val FORMAT = "clikr-songs"
    const val VERSION = 1

    /** Größere Dateien sind sicher keine Song-Sammlung. */
    const val MAX_BYTES = 5 * 1024 * 1024

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(songs: List<Song>, appVersion: String? = null): String =
        json.encodeToString(SongFile.serializer(), SongFile(app = appVersion, songs = songs.map { it.copy(id = 0) }))

    /**
     * Liest eine Export-Datei. Ein einzelner Song (ohne Hülle) wird auch angenommen.
     * Die Songs kommen bereinigt und ohne id zurück, bereit zum Speichern.
     */
    fun decode(text: String): List<Song> {
        val root = try {
            json.parseToJsonElement(text).jsonObject
        } catch (e: SerializationException) {
            throw ImportException(ImportException.Reason.NOT_CLIKR)
        } catch (e: IllegalArgumentException) {
            throw ImportException(ImportException.Reason.NOT_CLIKR)
        }
        val songs = try {
            when {
                root.isSongFile() -> {
                    val file = json.decodeFromJsonElement(SongFile.serializer(), root)
                    if (file.version > VERSION) throw ImportException(ImportException.Reason.NEWER_VERSION)
                    file.songs
                }
                root.isSong() -> listOf(json.decodeFromJsonElement(Song.serializer(), root))
                else -> throw ImportException(ImportException.Reason.NOT_CLIKR)
            }
        } catch (e: SerializationException) {
            throw ImportException(ImportException.Reason.NOT_CLIKR)
        } catch (e: IllegalArgumentException) {
            // z. B. eine ungültige Taktart
            throw ImportException(ImportException.Reason.NOT_CLIKR)
        }
        if (songs.isEmpty()) throw ImportException(ImportException.Reason.EMPTY)
        return songs.map { it.sanitized() }
    }

    private fun JsonObject.isSongFile() = this["format"]?.toString()?.trim('"') == FORMAT
    private fun JsonObject.isSong() = containsKey("name") && containsKey("parts")

    /** Werte in die Grenzen bringen, die die App selbst erlaubt; Einträge ohne Teil entfernen. */
    fun Song.sanitized(): Song {
        val parts = parts.distinctBy { it.id }.map { p ->
            p.copy(
                name = p.name.take(80),
                bars = p.bars.coerceIn(1, 999),
                bpm = clampBpm(p.bpm),
                targetBpm = p.targetBpm?.let(::clampBpm),
                accents = p.accents.fittedTo(p.sig),
                moreMeters = p.moreMeters.take(64),
            )
        }
        val ids = parts.map { it.id }.toSet()
        return copy(
            id = 0,
            name = name.take(80).ifBlank { "Song" },
            countInBars = countInBars.coerceIn(0, 2),
            parts = parts,
            arrangement = arrangement.filter { it.partId in ids }
                .map { it.copy(repeats = it.repeats.coerceIn(1, 99)) }
                .distinctBy(ArrangementItem::id),
        )
    }

    /** Name, der unter [taken] noch frei ist: „Name“, sonst „Name (2)“, „Name (3)“ … */
    fun uniqueName(name: String, taken: Collection<String>): String {
        val lower = taken.map { it.lowercase() }.toSet()
        if (name.lowercase() !in lower) return name
        var n = 2
        while ("$name ($n)".lowercase() in lower) n++
        return "$name ($n)"
    }

    /** Dateiname für den Export, z. B. „clikr-Mein Song.json“ oder „clikr-songs-2026-12-21.json“. */
    fun fileName(songs: List<Song>, date: String): String {
        val base = songs.singleOrNull()?.name?.replace(Regex("[\\\\/:*?\"<>|]"), "_")?.take(60)
        return if (base != null) "clikr-$base.json" else "clikr-songs-$date.json"
    }
}
