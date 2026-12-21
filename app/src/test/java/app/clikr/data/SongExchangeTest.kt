package app.clikr.data

import app.clikr.domain.ArrangementItem
import app.clikr.domain.Part
import app.clikr.domain.Song
import app.clikr.domain.exampleSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SongExchangeTest {
    private fun reasonOf(text: String): ImportException.Reason? = try {
        SongExchange.decode(text); null
    } catch (e: ImportException) {
        e.reason
    }

    @Test
    fun `export and import keep the songs`() {
        val songs = listOf(exampleSong().copy(id = 7), Song(name = "Leer"))
        val back = SongExchange.decode(SongExchange.encode(songs, "0.5.0"))
        assertEquals(songs.map { it.copy(id = 0) }, back)
    }

    @Test
    fun `file names the format and version`() {
        val text = SongExchange.encode(listOf(exampleSong()))
        assertTrue(text.contains("\"format\": \"clikr-songs\""))
        assertTrue(text.contains("\"version\": 1"))
    }

    @Test
    fun `a single song without wrapper is accepted`() {
        val song = exampleSong()
        val back = SongExchange.decode(SongJson.encode(song))
        assertEquals(listOf(song.copy(id = 0)), back)
    }

    @Test
    fun `foreign and broken files are rejected`() {
        assertEquals(ImportException.Reason.NOT_CLIKR, reasonOf("hallo"))
        assertEquals(ImportException.Reason.NOT_CLIKR, reasonOf("""{"foo": 1}"""))
        assertEquals(ImportException.Reason.NOT_CLIKR, reasonOf("[1, 2]"))
        // ungültige Taktart
        assertEquals(
            ImportException.Reason.NOT_CLIKR,
            reasonOf("""{"format":"clikr-songs","version":1,"songs":[{"name":"x","parts":[{"id":"a","name":"A","sig":{"beats":4,"unit":3}}]}]}"""),
        )
    }

    @Test
    fun `newer versions and empty files are reported`() {
        assertEquals(ImportException.Reason.NEWER_VERSION, reasonOf("""{"format":"clikr-songs","version":2,"songs":[]}"""))
        assertEquals(ImportException.Reason.EMPTY, reasonOf("""{"format":"clikr-songs","version":1,"songs":[]}"""))
    }

    @Test
    fun `imported values are brought into range`() {
        val part = Part(id = "a", name = "A", bars = 0, bpm = 999, targetBpm = 1)
        val song = Song(
            name = " ", countInBars = 9, parts = listOf(part),
            arrangement = listOf(ArrangementItem("a", repeats = 500), ArrangementItem("fehlt")),
        )
        val back = SongExchange.decode(SongExchange.encode(listOf(song))).single()
        val p = back.parts.single()
        assertEquals(1, p.bars)
        assertEquals(300, p.bpm)
        assertEquals(20, p.targetBpm)
        assertEquals(2, back.countInBars)
        assertEquals(listOf(99), back.arrangement.map { it.repeats })
        assertEquals("Song", back.name)
    }

    @Test
    fun `names get a number when taken`() {
        assertEquals("Neu", SongExchange.uniqueName("Neu", listOf("Alt")))
        assertEquals("Alt (2)", SongExchange.uniqueName("Alt", listOf("alt")))
        assertEquals("Alt (3)", SongExchange.uniqueName("Alt", listOf("Alt", "Alt (2)")))
    }

    @Test
    fun `file name uses the song name or the date`() {
        assertEquals("clikr-A_B.json", SongExchange.fileName(listOf(Song(name = "A/B")), "2026-12-21"))
        assertEquals("clikr-songs-2026-12-21.json", SongExchange.fileName(listOf(Song(name = "A"), Song(name = "B")), "2026-12-21"))
        if (SongExchange.fileName(emptyList(), "d").isEmpty()) fail()
    }
}
