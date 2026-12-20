package app.clikr.data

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
}
