package app.clikr.audio

import app.clikr.domain.ClickLevel
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Verfügbare Klangsets. */
enum class SoundSet { CLICK, BEEP }

/**
 * Die Klänge eines Sets als fertige Samples (Float, -1 … 1, mono). Sie werden einmal
 * synthetisiert und dann nur noch in den Audiopuffer gemischt; es gibt keine Audiodateien.
 */
class SoundBank(val set: SoundSet, val sampleRate: Int) {
    private val samples: Map<ClickLevel, FloatArray> = when (set) {
        SoundSet.CLICK -> mapOf(
            ClickLevel.STRONG to click(2600.0, 1.0f),
            ClickLevel.MEDIUM to click(1900.0, 0.8f),
            ClickLevel.NORMAL to click(1300.0, 0.65f),
            ClickLevel.SUB to click(1300.0, 0.3f),
        )
        SoundSet.BEEP -> mapOf(
            ClickLevel.STRONG to beep(1760.0, 0.7f),
            ClickLevel.MEDIUM to beep(1320.0, 0.6f),
            ClickLevel.NORMAL to beep(880.0, 0.55f),
            ClickLevel.SUB to beep(880.0, 0.25f, lengthMs = 35.0),
        )
    }

    /** Sample für eine Stufe; leer bei [ClickLevel.SILENT]. */
    fun sample(level: ClickLevel): FloatArray = samples[level] ?: EMPTY

    private fun frames(ms: Double) = (sampleRate * ms / 1000.0).toInt()

    /** Kurzer, trockener Klick: schnell abklingender Sinus plus etwas Rauschen im Anschlag. */
    private fun click(freq: Double, gain: Float): FloatArray {
        val n = frames(30.0)
        val noise = Random(freq.toInt())
        val tau = sampleRate * 0.006
        val noiseLen = frames(2.0)
        return FloatArray(n) { i ->
            val env = exp(-i / tau)
            val tone = sin(2 * PI * freq * i / sampleRate)
            val hit = if (i < noiseLen) (noise.nextDouble() * 2 - 1) * (1.0 - i.toDouble() / noiseLen) * 0.5 else 0.0
            ((tone * env + hit) * gain * 0.9).toFloat().coerceIn(-1f, 1f)
        }
    }

    /** Elektronischer Ton mit kurzer Ein- und Ausblendung (ohne Knacken). */
    private fun beep(freq: Double, gain: Float, lengthMs: Double = 60.0): FloatArray {
        val n = frames(lengthMs)
        val fade = frames(4.0)
        return FloatArray(n) { i ->
            val env = min(1.0, min(i.toDouble() / fade, (n - 1 - i).toDouble() / fade))
            (sin(2 * PI * freq * i / sampleRate) * env * gain).toFloat()
        }
    }

    companion object {
        private val EMPTY = FloatArray(0)
    }
}
