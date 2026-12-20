package app.clikr.domain

import kotlinx.serialization.Serializable
import java.util.UUID

const val MIN_BPM = 20
const val MAX_BPM = 300

fun clampBpm(bpm: Int): Int = bpm.coerceIn(MIN_BPM, MAX_BPM)

/** Taktart, z. B. 7/8: [beats] Schläge vom Notenwert 1/[unit]. */
@Serializable
data class TimeSignature(val beats: Int, val unit: Int) {
    init {
        require(beats in 1..32) { "beats: $beats" }
        require(unit in VALID_UNITS) { "unit: $unit" }
    }

    override fun toString() = "$beats/$unit"

    companion object {
        val VALID_UNITS = setOf(1, 2, 4, 8, 16, 32)
        val FOUR_FOUR = TimeSignature(4, 4)

        /** Taktarten, die in der Auswahl direkt angeboten werden. */
        val PRESETS = listOf(
            TimeSignature(2, 4), TimeSignature(3, 4), TimeSignature(4, 4), TimeSignature(5, 4),
            TimeSignature(6, 8), TimeSignature(7, 8), TimeSignature(9, 8), TimeSignature(12, 8),
            TimeSignature(5, 8),
        )

        fun parse(text: String): TimeSignature? {
            val (b, u) = text.split('/').takeIf { it.size == 2 } ?: return null
            val beats = b.trim().toIntOrNull() ?: return null
            val unit = u.trim().toIntOrNull() ?: return null
            return if (beats in 1..32 && unit in VALID_UNITS) TimeSignature(beats, unit) else null
        }
    }
}

/** Betonung eines Schlags. */
@Serializable
enum class Accent {
    STRONG, MEDIUM, NORMAL, MUTE;

    /** Reihenfolge beim Antippen: betont → leicht betont → normal → stumm → betont. */
    fun next(): Accent = entries[(ordinal + 1) % entries.size]
}

/** Zusätzliche Klicks zwischen zwei Schlägen. */
@Serializable
enum class Subdivision(val perBeat: Int) {
    NONE(1), TWO(2), THREE(3), FOUR(4);

    fun next(): Subdivision = entries[(ordinal + 1) % entries.size]
}

/**
 * Standard-Betonung für eine Taktart: der erste Schlag betont; leicht betont sind
 * bei 5/4 die 4, bei 6/8, 9/8 und 12/8 jede Dreiergruppe (6/8: die 4),
 * bei 5/8 und 7/8 die Gruppierungen 2+3 bzw. 2+2+3.
 */
fun defaultAccents(sig: TimeSignature): List<Accent> {
    val medium: Set<Int> = when {
        sig == TimeSignature(5, 4) -> setOf(3)
        sig.unit >= 8 && sig.beats > 3 && sig.beats % 3 == 0 -> (3 until sig.beats step 3).toSet()
        sig.unit >= 8 && sig.beats == 5 -> setOf(2)
        sig.unit >= 8 && sig.beats == 7 -> setOf(2, 4)
        else -> emptySet()
    }
    return List(sig.beats) { i ->
        when {
            i == 0 -> Accent.STRONG
            i in medium -> Accent.MEDIUM
            else -> Accent.NORMAL
        }
    }
}

/** Bringt eine Betonungsliste auf die Länge der Taktart (fehlende Schläge nach Standard). */
fun List<Accent>.fittedTo(sig: TimeSignature): List<Accent> =
    if (size == sig.beats) this else List(sig.beats) { i -> getOrNull(i) ?: defaultAccents(sig)[i] }

/**
 * Dauer eines Schlags in Sekunden. Das Tempo zählt immer Viertelnoten (♩ = bpm);
 * ein Schlag ist so lang wie der Notenwert der Taktart, in 7/8 also eine Achtel.
 */
fun beatSeconds(bpm: Double, sig: TimeSignature): Double = 60.0 / bpm * 4.0 / sig.unit

/** Ein Takt einer Taktfolge: Taktart und Betonung je Schlag. */
@Serializable
data class Meter(
    val sig: TimeSignature,
    val accents: List<Accent> = defaultAccents(sig),
) {
    /** Betonungen passend zur Taktart (fehlende Schläge nach Standard). */
    fun fitted(): Meter = if (accents.size == sig.beats) this else copy(accents = accents.fittedTo(sig))

    /** Neue Taktart; Betonungen werden passend neu gesetzt. */
    fun withSig(newSig: TimeSignature): Meter = if (newSig == sig) this else Meter(newSig)
}

/**
 * Ein wiederverwendbarer Teil eines Songs (Intro, Strophe, Refrain …).
 *
 * Die Taktart kann sich innerhalb des Teils ändern: [sig] und [accents] gelten für den ersten Takt der
 * Taktfolge, [moreMeters] für die folgenden (z. B. 6/8 6/8 5/8 6/8 5/8 5/8). Die Folge wiederholt sich
 * über alle [bars] Takte des Teils. Ohne [moreMeters] hat jeder Takt die Taktart [sig].
 */
@Serializable
data class Part(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val bars: Int = 4,
    val sig: TimeSignature = TimeSignature.FOUR_FOUR,
    val bpm: Int = 120,
    /** Tempo am Ende des Teils; null = kein Tempo-Übergang. */
    val targetBpm: Int? = null,
    val accents: List<Accent> = defaultAccents(sig),
    val subdivision: Subdivision = Subdivision.NONE,
    /** Weitere Takte der Taktfolge nach dem ersten; leer = jeder Takt wie der erste. */
    val moreMeters: List<Meter> = emptyList(),
) {
    /** Die Taktfolge, mindestens ein Takt. */
    val meters: List<Meter> get() = listOf(Meter(sig, accents).fitted()) + moreMeters.map { it.fitted() }

    /** Ändert sich die Taktart innerhalb des Teils? */
    val hasMeterChanges: Boolean get() = moreMeters.isNotEmpty()

    /** Taktart und Betonung von Takt [bar] (0-basiert) dieses Teils. */
    fun meterOf(bar: Int): Meter = meters.let { it[Math.floorMod(bar, it.size)] }

    /** Neue Taktfolge (mindestens ein Takt). */
    fun withMeters(list: List<Meter>): Part {
        require(list.isNotEmpty())
        return copy(sig = list[0].sig, accents = list[0].accents, moreMeters = list.drop(1))
    }

    /** Neue Taktart für den ersten Takt; Betonungen werden passend neu gesetzt. */
    fun withSig(newSig: TimeSignature): Part =
        if (newSig == sig) this else copy(sig = newSig, accents = defaultAccents(newSig))

    /** Kurzform für Listen: „4/4“ oder bei Taktwechseln die Folge, z. B. „6/8 6/8 5/8“. */
    fun meterLabel(): String = meters.joinToString(" ") { it.sig.toString() }
}

/** Ein Eintrag im Ablauf: welcher Teil, wie oft hintereinander. */
@Serializable
data class ArrangementItem(
    val partId: String,
    val repeats: Int = 1,
    /** Eindeutig im Ablauf, damit sich Einträge auch bei gleichen Teilen verschieben lassen. */
    val id: String = UUID.randomUUID().toString(),
)

@Serializable
data class Song(
    val id: Long = 0,
    val name: String,
    val countInBars: Int = 1,
    val parts: List<Part> = emptyList(),
    val arrangement: List<ArrangementItem> = emptyList(),
) {
    fun part(id: String): Part? = parts.firstOrNull { it.id == id }

    /** Wie oft ein Teil (inkl. Wiederholungen) im Ablauf vorkommt. */
    fun usesOf(partId: String): Int = arrangement.filter { it.partId == partId }.sumOf { it.repeats }

    /** Ablauf ohne Einträge, deren Teil fehlt. */
    fun validArrangement(): List<Pair<ArrangementItem, Part>> =
        arrangement.mapNotNull { item -> part(item.partId)?.let { item to it } }

    fun totalBars(): Int = validArrangement().sumOf { (item, part) -> item.repeats * part.bars }

    /** Teil löschen, samt aller Einträge im Ablauf. */
    fun withoutPart(partId: String): Song =
        copy(parts = parts.filterNot { it.id == partId }, arrangement = arrangement.filterNot { it.partId == partId })

    /** Verschiebt den Ablauf-Eintrag von [from] an die Stelle [to]. */
    fun withArrangementMoved(from: Int, to: Int): Song {
        if (from == to || from !in arrangement.indices || to !in arrangement.indices) return this
        return copy(arrangement = arrangement.toMutableList().apply { add(to, removeAt(from)) })
    }

    fun withPart(part: Part): Song =
        if (parts.any { it.id == part.id }) copy(parts = parts.map { if (it.id == part.id) part else it })
        else copy(parts = parts + part)
}
