package app.clikr.domain

/** Lautstärkestufe eines Klicks; welcher Klang dazu gehört, entscheidet das Klangset. */
enum class ClickLevel { STRONG, MEDIUM, NORMAL, SUB, SILENT }

fun Accent.toLevel(): ClickLevel = when (this) {
    Accent.STRONG -> ClickLevel.STRONG
    Accent.MEDIUM -> ClickLevel.MEDIUM
    Accent.NORMAL -> ClickLevel.NORMAL
    Accent.MUTE -> ClickLevel.SILENT
}

/** Wo die Wiedergabe gerade steht (für die Anzeige). */
data class BeatPosition(
    /** Index im [SongPlan] (Vorzähler eingeschlossen); im Metronom-Modus immer 0. */
    val segment: Int,
    val bar: Int,
    val bars: Int,
    val beat: Int,
    val beats: Int,
    val bpm: Double,
)

/** Ein Klick zu einem Zeitpunkt (Sekunden ab Start der Quelle). */
data class Click(
    val time: Double,
    val level: ClickLevel,
    /** Nur bei Hauptschlägen gesetzt, nicht bei Unterteilungen. */
    val position: BeatPosition? = null,
)

/** Liefert Klicks in zeitlicher Reihenfolge; null = Ende. */
fun interface ClickSource {
    fun next(): Click?
}

/** Ein Abschnitt der Wiedergabe: ein Ablauf-Eintrag (eine Wiederholung davon) oder der Vorzähler. */
data class Segment(
    /** Index im Ablauf; -1 beim Vorzähler. */
    val itemIndex: Int,
    /** Die wievielte Wiederholung (0-basiert). */
    val repeat: Int,
    val repeats: Int,
    val partId: String?,
    val name: String,
    val bars: Int,
    val sig: TimeSignature,
    val accents: List<Accent>,
    val subdivision: Subdivision,
    val startBpm: Int,
    val endBpm: Int?,
) {
    val isCountIn get() = itemIndex < 0
    val beatsTotal get() = bars * sig.beats

    /** Tempo am Schlag [index] (0 … [beatsTotal]-1), mit linearem Übergang zu [endBpm]. */
    fun bpmAt(index: Int): Double {
        val end = endBpm ?: return startBpm.toDouble()
        if (beatsTotal <= 1) return startBpm.toDouble()
        val t = index.coerceIn(0, beatsTotal - 1).toDouble() / (beatsTotal - 1)
        return startBpm + (end - startBpm) * t
    }

    fun durationSeconds(): Double = (0 until beatsTotal).sumOf { beatSeconds(bpmAt(it), sig) }
}

/** Ein Song, aufgelöst in die Folge der zu spielenden Abschnitte. */
class SongPlan(val song: Song) {
    val segments: List<Segment> = buildList {
        val items = song.validArrangement()
        val first = items.firstOrNull()?.second
        if (first != null && song.countInBars > 0) {
            add(
                Segment(
                    itemIndex = -1, repeat = 0, repeats = 1, partId = null, name = "",
                    bars = song.countInBars, sig = first.sig, accents = first.accents.fittedTo(first.sig),
                    subdivision = Subdivision.NONE, startBpm = first.bpm, endBpm = null,
                )
            )
        }
        song.arrangement.forEachIndexed { index, item ->
            val part = song.part(item.partId) ?: return@forEachIndexed
            repeat(item.repeats.coerceAtLeast(1)) { r ->
                add(
                    Segment(
                        itemIndex = index, repeat = r, repeats = item.repeats.coerceAtLeast(1),
                        partId = part.id, name = part.name, bars = part.bars.coerceAtLeast(1), sig = part.sig,
                        accents = part.accents.fittedTo(part.sig), subdivision = part.subdivision,
                        startBpm = part.bpm, endBpm = part.targetBpm,
                    )
                )
            }
        }
    }

    val startTimes: List<Double> = segments.runningFold(0.0) { t, s -> t + s.durationSeconds() }.dropLast(1)

    fun durationSeconds(): Double = segments.sumOf { it.durationSeconds() }

    /** Erster Abschnitt nach dem Vorzähler. */
    val firstMusicSegment: Int get() = segments.indexOfFirst { !it.isCountIn }.coerceAtLeast(0)

    /** Abschnitt, mit dem der nächste Ablauf-Eintrag beginnt (für „nächster Teil“). */
    fun nextItemStart(segment: Int): Int? {
        val current = segments.getOrNull(segment) ?: return null
        val idx = (segment + 1 until segments.size).firstOrNull { segments[it].itemIndex != current.itemIndex }
        return idx
    }

    /** Anfang des aktuellen Ablauf-Eintrags, oder des vorherigen, wenn man schon am Anfang steht. */
    fun previousItemStart(segment: Int, barInSegment: Int): Int {
        val current = segments.getOrNull(segment) ?: return 0
        val itemStart = (segment downTo 0).last { segments[it].itemIndex == current.itemIndex }
        if (segment != itemStart || barInSegment > 0 || itemStart == 0) return itemStart
        val prev = segments[itemStart - 1]
        return (itemStart - 1 downTo 0).last { segments[it].itemIndex == prev.itemIndex }
    }

    fun source(startSegment: Int = 0, loop: Boolean = false): SongSource = SongSource(this, startSegment, loop)
}

/**
 * Spielt einen [SongPlan] ab [startSegment]. Ist [loop] gesetzt, wird der laufende Abschnitt
 * wiederholt, statt zum nächsten zu gehen; das lässt sich während der Wiedergabe umschalten.
 */
class SongSource(private val plan: SongPlan, startSegment: Int, @Volatile var loop: Boolean) : ClickSource {
    private var seg = startSegment
    private var bar = 0
    private var beat = 0
    private var sub = 0
    private var time = 0.0

    override fun next(): Click? {
        val s = plan.segments.getOrNull(seg) ?: return null
        val index = bar * s.sig.beats + beat
        val bpm = s.bpmAt(index)
        val perBeat = s.subdivision.perBeat
        val click = if (sub == 0) {
            Click(time, s.accents[beat].toLevel(), BeatPosition(seg, bar, s.bars, beat, s.sig.beats, bpm))
        } else {
            Click(time, ClickLevel.SUB)
        }
        time += beatSeconds(bpm, s.sig) / perBeat
        if (++sub == perBeat) {
            sub = 0
            if (++beat == s.sig.beats) {
                beat = 0
                if (++bar == s.bars) {
                    bar = 0
                    if (!loop) seg++
                }
            }
        }
        return click
    }
}

/** Einstellungen des einfachen Metronoms. */
data class MetronomeConfig(
    val bpm: Int = 120,
    val sig: TimeSignature = TimeSignature.FOUR_FOUR,
    val accents: List<Accent> = defaultAccents(sig),
    val subdivision: Subdivision = Subdivision.NONE,
)

/**
 * Endlose Klickfolge für das Metronom. [config] wird bei jedem Schlag neu gelesen, damit
 * Tempo- und Taktartwechsel während der Wiedergabe sofort greifen.
 */
class MetronomeSource(private val config: () -> MetronomeConfig) : ClickSource {
    private var beat = 0
    private var sub = 0
    private var time = 0.0
    private var current = config()

    override fun next(): Click {
        if (sub == 0) {
            current = config()
            if (beat >= current.sig.beats) beat = 0
        }
        val c = current
        val bpm = clampBpm(c.bpm).toDouble()
        val click = if (sub == 0) {
            val accent = c.accents.getOrNull(beat) ?: defaultAccents(c.sig)[beat]
            Click(time, accent.toLevel(), BeatPosition(0, 0, 1, beat, c.sig.beats, bpm))
        } else {
            Click(time, ClickLevel.SUB)
        }
        time += beatSeconds(bpm, c.sig) / c.subdivision.perBeat
        if (++sub >= c.subdivision.perBeat) {
            sub = 0
            beat = (beat + 1) % c.sig.beats
        }
        return click
    }
}
