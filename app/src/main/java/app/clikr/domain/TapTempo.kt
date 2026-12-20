package app.clikr.domain

import kotlin.math.roundToInt

/**
 * Tap-Tempo: aus den Abständen der letzten Taps (höchstens [maxTaps]) wird das Tempo gemittelt.
 * Eine Pause länger als [resetAfterMs] beginnt eine neue Messung.
 */
class TapTempo(private val maxTaps: Int = 6, private val resetAfterMs: Long = 2000) {
    private val taps = ArrayDeque<Long>()

    /** Neuer Tap zum Zeitpunkt [nowMs]; liefert das Tempo, sobald zwei Taps vorliegen. */
    fun tap(nowMs: Long): Int? {
        if (taps.isNotEmpty() && nowMs - taps.last() > resetAfterMs) taps.clear()
        taps.addLast(nowMs)
        while (taps.size > maxTaps) taps.removeFirst()
        if (taps.size < 2) return null
        val interval = (taps.last() - taps.first()).toDouble() / (taps.size - 1)
        if (interval <= 0) return null
        return clampBpm((60_000.0 / interval).roundToInt())
    }

    fun reset() = taps.clear()
}

/** Übliche italienische Tempobezeichnung für die Anzeige. */
fun tempoName(bpm: Int): String = when {
    bpm < 60 -> "Largo"
    bpm < 76 -> "Adagio"
    bpm < 108 -> "Andante"
    bpm < 120 -> "Moderato"
    bpm < 168 -> "Allegro"
    else -> "Presto"
}
