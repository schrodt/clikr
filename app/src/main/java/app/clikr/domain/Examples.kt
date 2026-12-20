package app.clikr.domain

/** Beispielsong für den ersten Start: zeigt Teile, Ablauf mit Wiederholungen und Taktwechsel. */
fun exampleSong(): Song {
    val intro = Part(name = "Intro", bars = 4, bpm = 96)
    val verse = Part(name = "Strophe", bars = 8, bpm = 120)
    val chorus = Part(name = "Refrain", bars = 8, sig = TimeSignature(6, 8), bpm = 132)
    val bridge = Part(name = "Bridge", bars = 6, sig = TimeSignature(7, 8), bpm = 120)
    val outro = Part(name = "Outro", bars = 2, bpm = 96)
    return Song(
        name = "Beispiel: Prog-Nummer",
        countInBars = 1,
        parts = listOf(intro, verse, chorus, bridge, outro),
        arrangement = listOf(
            ArrangementItem(intro.id), ArrangementItem(verse.id), ArrangementItem(chorus.id),
            ArrangementItem(verse.id), ArrangementItem(chorus.id), ArrangementItem(bridge.id),
            ArrangementItem(chorus.id, repeats = 2), ArrangementItem(outro.id),
        ),
    )
}

/** Vorschläge für neue Teile, in dieser Reihenfolge. */
val PART_NAME_SUGGESTIONS = listOf("Intro", "Strophe", "Refrain", "Bridge", "Solo", "Outro")
