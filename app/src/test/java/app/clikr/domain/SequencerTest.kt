package app.clikr.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SequencerTest {
    private fun take(source: ClickSource, n: Int) = List(n) { source.next() }

    @Test
    fun `beat length follows quarter note tempo and time signature unit`() {
        assertEquals(0.5, beatSeconds(120.0, TimeSignature(4, 4)), 1e-9)
        assertEquals(0.25, beatSeconds(120.0, TimeSignature(7, 8)), 1e-9)
    }

    @Test
    fun `metronome clicks are evenly spaced with accent on one`() {
        val clicks = take(MetronomeSource { MetronomeConfig(bpm = 120) }, 8).map { it!! }
        assertEquals(listOf(0.0, 0.5, 1.0, 1.5, 2.0), clicks.take(5).map { it.time })
        assertEquals(ClickLevel.STRONG, clicks[0].level)
        assertEquals(ClickLevel.NORMAL, clicks[1].level)
        assertEquals(ClickLevel.STRONG, clicks[4].level)
        assertEquals(3, clicks[3].position!!.beat)
    }

    @Test
    fun `subdivision adds quiet clicks between beats`() {
        val clicks = take(MetronomeSource { MetronomeConfig(bpm = 60, subdivision = Subdivision.THREE) }, 4).map { it!! }
        assertEquals(1.0 / 3, clicks[1].time, 1e-9)
        assertEquals(ClickLevel.SUB, clicks[1].level)
        assertNull(clicks[1].position)
        assertEquals(1.0, clicks[3].time, 1e-9)
        assertEquals(1, clicks[3].position!!.beat)
    }

    @Test
    fun `metronome picks up tempo change at the next beat`() {
        var config = MetronomeConfig(bpm = 60)
        val source = MetronomeSource { config }
        source.next()
        config = config.copy(bpm = 120)
        val second = source.next()!!
        val third = source.next()!!
        assertEquals(1.0, second.time, 1e-9)
        assertEquals(1.5, third.time, 1e-9)
    }

    @Test
    fun `default accents group odd meters`() {
        val a = Accent.STRONG; val m = Accent.MEDIUM; val n = Accent.NORMAL
        assertEquals(listOf(a, n, m, n, m, n, n), defaultAccents(TimeSignature(7, 8)))
        assertEquals(listOf(a, n, n, m, n, n), defaultAccents(TimeSignature(6, 8)))
        assertEquals(listOf(a, n, n, m, n), defaultAccents(TimeSignature(5, 4)))
        assertEquals(listOf(a, n, n, m, n, n, m, n, n), defaultAccents(TimeSignature(9, 8)))
        assertEquals(listOf(a, n, n, n), defaultAccents(TimeSignature(4, 4)))
    }

    @Test
    fun `plan expands arrangement with repeats and count-in`() {
        val song = exampleSong()
        val plan = SongPlan(song)
        // Vorzähler + 8 Einträge, Refrain ×2 → 10 Abschnitte
        assertEquals(10, plan.segments.size)
        assertTrue(plan.segments[0].isCountIn)
        assertEquals("Intro", plan.segments[1].name)
        val chorusTwice = plan.segments.filter { it.itemIndex == 6 }
        assertEquals(listOf(0, 1), chorusTwice.map { it.repeat })
        assertEquals(66, song.totalBars())
    }

    @Test
    fun `song source plays every beat once and ends`() {
        val part = Part(name = "A", bars = 2, sig = TimeSignature(3, 4), bpm = 60)
        val song = Song(name = "t", countInBars = 0, parts = listOf(part), arrangement = listOf(ArrangementItem(part.id, repeats = 2)))
        val source = SongPlan(song).source()
        val clicks = generateSequence { source.next() }.toList()
        assertEquals(12, clicks.size)
        assertEquals(11.0, clicks.last().time, 1e-9)
        assertEquals(BeatPosition(segment = 1, bar = 1, bars = 2, beat = 2, beats = 3, bpm = 60.0), clicks.last().position)
    }

    @Test
    fun `tempo ramp reaches target on last beat`() {
        val part = Part(name = "R", bars = 2, bpm = 100, targetBpm = 140)
        val seg = SongPlan(Song(name = "t", countInBars = 0, parts = listOf(part), arrangement = listOf(ArrangementItem(part.id)))).segments[0]
        assertEquals(100.0, seg.bpmAt(0), 1e-9)
        assertEquals(140.0, seg.bpmAt(7), 1e-9)
        assertEquals(120.0, seg.bpmAt(3) + (seg.bpmAt(4) - seg.bpmAt(3)) / 2, 1e-9)
    }

    @Test
    fun `loop repeats the current segment`() {
        val a = Part(name = "A", bars = 1, sig = TimeSignature(2, 4), bpm = 120)
        val b = Part(name = "B", bars = 1, sig = TimeSignature(2, 4), bpm = 120)
        val plan = SongPlan(Song(name = "t", countInBars = 0, parts = listOf(a, b), arrangement = listOf(ArrangementItem(a.id), ArrangementItem(b.id))))
        val source = plan.source(loop = true)
        assertTrue(List(10) { source.next()!!.position!!.segment }.all { it == 0 })
        source.loop = false
        val rest = generateSequence { source.next() }.toList()
        assertEquals(1, rest.last().position!!.segment)
    }

    @Test
    fun `navigation between arrangement items`() {
        val plan = SongPlan(exampleSong())
        // Abschnitte: 0 Vorzähler, 1 Intro, 2 Strophe, … 7/8 Refrain ×2, 9 Outro
        assertEquals(2, plan.nextItemStart(1))
        assertEquals(9, plan.nextItemStart(7))
        assertEquals(null, plan.nextItemStart(9))
        assertEquals(7, plan.previousItemStart(8, 2))
        assertEquals(6, plan.previousItemStart(7, 0))
        assertEquals(7, plan.previousItemStart(7, 1))
    }

    @Test
    fun `song without arrangement has no segments`() {
        assertTrue(SongPlan(Song(name = "leer")).segments.isEmpty())
    }

    @Test
    fun `meter sequence changes time signature bar by bar`() {
        val eighths = listOf(6, 6, 5, 6, 5, 5).map { Meter(TimeSignature(it, 8)) }
        val part = Part(name = "Riff", bars = 6, bpm = 120).withMeters(eighths)
        val song = Song(name = "t", countInBars = 0, parts = listOf(part), arrangement = listOf(ArrangementItem(part.id)))
        val clicks = generateSequence(SongPlan(song).source()::next).toList()
        assertEquals(33, clicks.size)
        // Achtel bei ♩ = 120: 0,25 s, ohne Lücken oder Sprünge zwischen den Takten
        clicks.forEachIndexed { i, c -> assertEquals(i * 0.25, c.time, 1e-9) }
        val barStarts = clicks.filter { it.position!!.beat == 0 }
        assertEquals(listOf(6, 6, 5, 6, 5, 5), barStarts.map { it.position!!.beats })
        assertTrue(barStarts.all { it.level == ClickLevel.STRONG })
        // 5/8 als 2+3: leicht betont auf der 3. Achtel
        assertEquals(ClickLevel.MEDIUM, clicks[12 + 2].level)
        assertEquals(8.25, SongPlan(song).durationSeconds(), 1e-9)
    }

    @Test
    fun `meter sequence repeats over all bars of the part`() {
        val part = Part(name = "A", bars = 5, bpm = 60).withMeters(listOf(Meter(TimeSignature(3, 4)), Meter(TimeSignature(2, 4))))
        val seg = SongPlan(Song(name = "t", countInBars = 0, parts = listOf(part), arrangement = listOf(ArrangementItem(part.id)))).segments[0]
        assertEquals(listOf(3, 2, 3, 2, 3), (0 until 5).map { seg.meterOf(it).sig.beats })
        assertEquals(13, seg.beatsTotal)
        assertEquals(8, seg.beatsBefore(3))
        assertEquals(8.0, seg.secondsUntil(3, 0), 1e-9)
        assertEquals(13.0, seg.durationSeconds(), 1e-9)
        assertEquals("3/4 2/4", part.meterLabel())
    }

    @Test
    fun `tempo ramp runs across changing meters`() {
        val part = Part(name = "R", bars = 2, bpm = 100, targetBpm = 120)
            .withMeters(listOf(Meter(TimeSignature(4, 4)), Meter(TimeSignature(7, 8))))
        val song = Song(name = "t", countInBars = 0, parts = listOf(part), arrangement = listOf(ArrangementItem(part.id)))
        val clicks = generateSequence(SongPlan(song).source()::next).toList()
        assertEquals(11, clicks.size)
        assertEquals(100.0, clicks.first().position!!.bpm, 1e-9)
        assertEquals(120.0, clicks.last().position!!.bpm, 1e-9)
    }

    @Test
    fun `count-in uses the first bar of the first part`() {
        val part = Part(name = "A", bars = 2, sig = TimeSignature(6, 8)).withMeters(listOf(Meter(TimeSignature(6, 8)), Meter(TimeSignature(5, 8))))
        val plan = SongPlan(Song(name = "t", countInBars = 1, parts = listOf(part), arrangement = listOf(ArrangementItem(part.id))))
        assertEquals(listOf(TimeSignature(6, 8)), plan.segments[0].meters.map { it.sig })
    }

    @Test
    fun `arrangement entries can be moved`() {
        val song = exampleSong()
        val moved = song.withArrangementMoved(0, 3)
        assertEquals(song.arrangement[0], moved.arrangement[3])
        assertEquals(song.arrangement[1], moved.arrangement[0])
        assertEquals(song.arrangement.toSet(), moved.arrangement.toSet())
        assertEquals(song, song.withArrangementMoved(0, 99))
    }
}
