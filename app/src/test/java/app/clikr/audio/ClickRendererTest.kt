package app.clikr.audio

import app.clikr.domain.ClickLevel
import app.clikr.domain.MetronomeConfig
import app.clikr.domain.MetronomeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClickRendererTest {
    private val rate = 48_000

    @Test
    fun `clicks land on exact frames without drift`() {
        val r = ClickRenderer(rate).apply { sounds = SoundBank(SoundSet.CLICK, rate) }
        r.setSource(MetronomeSource { MetronomeConfig(bpm = 137) })
        val block = FloatArray(256)
        val scheduled = ArrayList<ClickRenderer.Scheduled>()
        // gut eine Minute rendern
        repeat(rate * 61 / 256) { r.render(block, scheduled) }
        val frames = scheduled.map { it.frame }
        val expectedInterval = rate * 60.0 / 137
        frames.forEachIndexed { i, f -> assertEquals(Math.round(i * expectedInterval), f) }
        assertTrue(frames.size >= 137)
    }

    @Test
    fun `sound starts exactly at the click frame`() {
        val r = ClickRenderer(rate).apply { sounds = SoundBank(SoundSet.BEEP, rate) }
        r.setSource(MetronomeSource { MetronomeConfig(bpm = 120) })
        val block = FloatArray(rate) // 1 s: Klicks bei 0 und 0,5 s
        r.render(block, ArrayList())
        assertTrue(block.slice(1 until 200).any { it != 0f })
        assertTrue(block.slice(rate / 2 - 100 until rate / 2).all { it == 0f })
        assertTrue(block.slice(rate / 2 + 1 until rate / 2 + 200).any { it != 0f })
    }

    @Test
    fun `finite source reports an end frame`() {
        val r = ClickRenderer(rate).apply { sounds = SoundBank(SoundSet.CLICK, rate) }
        var done = false
        r.setSource { if (done) null else app.clikr.domain.Click(0.0, ClickLevel.STRONG).also { done = true } }
        r.render(FloatArray(256), ArrayList())
        assertNotNull(r.endFrame)
    }

    @Test
    fun `sound sets have distinct, non-silent variants`() {
        for (set in SoundSet.entries) {
            val bank = SoundBank(set, rate)
            val levels = listOf(ClickLevel.STRONG, ClickLevel.MEDIUM, ClickLevel.NORMAL, ClickLevel.SUB)
            levels.forEach { l -> assertTrue("$set $l", bank.sample(l).any { it != 0f }) }
            assertEquals(0, bank.sample(ClickLevel.SILENT).size)
            assertTrue(bank.sample(ClickLevel.STRONG).max() > bank.sample(ClickLevel.SUB).max())
        }
    }
}
