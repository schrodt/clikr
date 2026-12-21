package app.clikr.data

import app.clikr.data.db.SongDao
import app.clikr.data.db.SongEntity
import app.clikr.domain.ArrangementItem
import app.clikr.domain.Part
import app.clikr.domain.Song
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class SongRepository(private val dao: SongDao, private val now: () -> Long = System::currentTimeMillis) {

    fun observeAll(): Flow<List<Song>> = dao.observeAll().map { list -> list.map { it.toSong() } }

    fun observe(id: Long): Flow<Song?> = dao.observe(id).map { it?.toSong() }

    suspend fun get(id: Long): Song? = dao.get(id)?.toSong()

    /** Speichert den Song; ein neuer Song (id 0) bekommt eine id, die zurückgegeben wird. */
    suspend fun save(song: Song): Long {
        val entity = SongEntity(id = song.id, name = song.name, updatedAt = now(), data = SongJson.encode(song.copy(id = 0)))
        return if (song.id == 0L) dao.insert(entity) else song.id.also { dao.update(entity) }
    }

    /** Neuer Song mit einem ersten Teil, damit gleich etwas abspielbar ist. */
    suspend fun create(name: String, firstPartName: String): Long {
        val part = Part(name = firstPartName)
        return save(Song(name = name, parts = listOf(part), arrangement = listOf(ArrangementItem(part.id))))
    }

    suspend fun duplicate(song: Song, name: String): Long = save(song.copy(id = 0, name = name))

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun all(): List<Song> = observeAll().first()

    /** Importierte Songs als neue Songs speichern; bei gleichem Namen wird „(2)“ angehängt. */
    suspend fun import(songs: List<Song>): Int {
        val taken = all().map { it.name }.toMutableList()
        songs.forEach { song ->
            val name = SongExchange.uniqueName(song.name, taken)
            taken += name
            save(song.copy(id = 0, name = name))
        }
        return songs.size
    }

    private fun SongEntity.toSong(): Song = SongJson.decode(data).copy(id = id, name = name)
}
