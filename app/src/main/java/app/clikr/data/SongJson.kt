package app.clikr.data

import app.clikr.domain.Song
import kotlinx.serialization.json.Json

/** JSON-Format eines Songs, für die Datenbank und später für Export/Import. */
object SongJson {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(song: Song): String = json.encodeToString(Song.serializer(), song)

    fun decode(text: String): Song = json.decodeFromString(Song.serializer(), text)
}
