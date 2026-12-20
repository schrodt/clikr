package app.clikr.audio

import app.clikr.domain.BeatPosition
import app.clikr.domain.Click
import app.clikr.domain.ClickSource
import kotlin.math.roundToLong

/**
 * Mischt die Klicks einer [ClickSource] sample-genau in Audioblöcke. Kein Timer entscheidet,
 * wann ein Klick klingt: seine Position im Puffer ergibt sich aus seiner Zeit, daher gibt es
 * keine Drift, auch nicht bei Tempo- und Taktwechseln.
 *
 * Reine Rechenlogik ohne Android-Abhängigkeit, damit sie in Unit-Tests prüfbar ist.
 */
class ClickRenderer(val sampleRate: Int) {
    /** Ein Hauptschlag, der beim Frame [frame] (absolut, ab Start) zu hören ist. */
    data class Scheduled(val frame: Long, val position: BeatPosition)

    private class Voice(val sample: FloatArray, var offset: Int)

    private var source: ClickSource? = null
    private var sourceStartFrame = 0L
    private var pending: Click? = null
    private val voices = ArrayList<Voice>()

    /** Frames, die bisher gerendert wurden. */
    var framesRendered = 0L
        private set

    /** Frame, an dem der letzte Klick der Quelle ausgeklungen ist; null, solange die Quelle läuft. */
    var endFrame: Long? = null
        private set

    @Volatile var sounds: SoundBank? = null
    @Volatile var volume: Float = 1f

    /** Neue Quelle; ihr erster Klick klingt am Anfang des nächsten Blocks. Laufende Klänge klingen aus. */
    fun setSource(newSource: ClickSource?) {
        source = newSource
        sourceStartFrame = framesRendered
        pending = newSource?.next()
        endFrame = if (newSource == null) framesRendered else null
    }

    private fun frameOf(click: Click) = sourceStartFrame + (click.time * sampleRate).roundToLong()

    /**
     * Rendert [out].size Frames und liefert die Hauptschläge, die in diesem Block beginnen.
     */
    fun render(out: FloatArray, scheduled: MutableList<Scheduled>) {
        out.fill(0f)
        val blockStart = framesRendered
        val blockEnd = blockStart + out.size
        val bank = sounds

        // Laufende Klänge fortsetzen
        val it = voices.iterator()
        while (it.hasNext()) {
            val v = it.next()
            v.offset = mix(v.sample, v.offset, out, 0)
            if (v.offset >= v.sample.size) it.remove()
        }

        // Neue Klicks, die in diesen Block fallen
        while (true) {
            val click = pending ?: break
            val frame = frameOf(click)
            if (frame >= blockEnd) break
            val start = (frame - blockStart).coerceAtLeast(0).toInt()
            click.position?.let { scheduled.add(Scheduled(maxOf(frame, blockStart), it)) }
            val sample = bank?.sample(click.level)
            if (sample != null && sample.isNotEmpty()) {
                val offset = mix(sample, 0, out, start)
                if (offset < sample.size) voices.add(Voice(sample, offset))
            }
            pending = source?.next()
            if (pending == null) {
                // Ende: noch ausklingen lassen (Länge des letzten Klangs bzw. ein kurzer Rest)
                endFrame = maxOf(frame, blockStart) + sampleRate / 2
            }
        }

        val vol = volume
        if (vol != 1f) for (i in out.indices) out[i] *= vol
        framesRendered = blockEnd
    }

    /** Mischt [sample] ab [from] in [out] ab [at]; liefert den neuen Offset im Sample. */
    private fun mix(sample: FloatArray, from: Int, out: FloatArray, at: Int): Int {
        val count = minOf(sample.size - from, out.size - at)
        for (i in 0 until count) {
            out[at + i] = (out[at + i] + sample[from + i]).coerceIn(-1f, 1f)
        }
        return from + count
    }
}
