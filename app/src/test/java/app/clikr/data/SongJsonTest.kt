package app.clikr.data

import app.clikr.domain.Accent
import app.clikr.domain.ArrangementItem
import app.clikr.domain.Meter
import app.clikr.domain.Part
import app.clikr.domain.Song
import app.clikr.domain.TimeSignature
import app.clikr.domain.exampleSong
import org.junit.Assert.assertEquals
import org.junit.Test

class SongJsonTest {
    @Test
    fun `round trip keeps parts and arrangement`() {
        val song = exampleSong()
        assertEquals(song, SongJson.decode(SongJson.encode(song)))
    }

    @Test
    fun `unknown fields are ignored for forward compatibility`() {
        val text = SongJson.encode(exampleSong()).replaceFirst("{", "{\"future\":1,")
        assertEquals(exampleSong().parts.size, SongJson.decode(text).parts.size)
    }

    @Test
    fun `songs saved before meter sequences still load`() {
        // Format von v0.1.0-rc1: ohne Taktfolge und ohne IDs im Ablauf
        val old = """{"id":3,"name":"Alt","countInBars":1,"parts":[{"id":"p1","name":"Strophe","bars":8,
            "sig":{"beats":7,"unit":8},"bpm":120,"targetBpm":null,"accents":["STRONG","NORMAL","MEDIUM","NORMAL","MEDIUM","NORMAL","NORMAL"],
            "subdivision":"NONE"}],"arrangement":[{"partId":"p1","repeats":2},{"partId":"p1","repeats":1}]}"""
        val song = SongJson.decode(old)
        val part = song.parts.single()
        assertEquals(listOf(TimeSignature(7, 8)), part.meters.map { it.sig })
        assertEquals(Accent.MEDIUM, part.meters[0].accents[2])
        assertEquals(2, song.arrangement.map { it.id }.distinct().size)
    }

    @Test
    fun `meter sequence survives a round trip`() {
        val part = Part(name = "Riff", bars = 6).withMeters(listOf(6, 6, 5).map { Meter(TimeSignature(it, 8)) })
        val song = Song(name = "t", parts = listOf(part), arrangement = listOf(ArrangementItem(part.id)))
        assertEquals(song, SongJson.decode(SongJson.encode(song)))
    }
}
