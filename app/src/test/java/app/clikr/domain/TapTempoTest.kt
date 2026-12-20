package app.clikr.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TapTempoTest {
    @Test
    fun `averages intervals and resets after a pause`() {
        val t = TapTempo()
        assertNull(t.tap(0))
        assertEquals(120, t.tap(500))
        assertEquals(120, t.tap(1000))
        assertNull(t.tap(5000))
        assertEquals(60, t.tap(6000))
    }

    @Test
    fun `result is clamped to the supported range`() {
        val t = TapTempo()
        t.tap(0)
        assertEquals(MAX_BPM, t.tap(10))
    }

    @Test
    fun `time signature parsing`() {
        assertEquals(TimeSignature(7, 8), TimeSignature.parse("7/8"))
        assertNull(TimeSignature.parse("7/7"))
        assertEquals(TimeSignature(9, 32), TimeSignature.parse("9/32"))
        assertNull(TimeSignature.parse("4/64"))
        assertNull(TimeSignature.parse("abc"))
    }
}
