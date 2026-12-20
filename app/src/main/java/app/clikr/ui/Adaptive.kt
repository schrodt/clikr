package app.clikr.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Grobe Einteilung des Fensters, nach der sich die Layouts richten:
 * - [Phone]: Handy hochkant, wie bisher mit Leiste unten.
 * - [PhoneLandscape]: Handy quer (wenig Höhe), Navigation links, Inhalte nebeneinander.
 * - [Tablet]: ab 600 dp Breite, Navigation links, sonst die Handy-Ansichten.
 * - [TabletWide]: ab 840 dp Breite, Liste und Detail nebeneinander.
 */
enum class FormFactor {
    Phone, PhoneLandscape, Tablet, TabletWide;

    /** Navigation als Leiste links statt unten. */
    val hasRail: Boolean get() = this != Phone

    /** Genug Breite, um Inhalte nebeneinander zu zeigen. */
    val isWide: Boolean get() = this == PhoneLandscape || this == TabletWide
}

fun formFactorOf(widthDp: Int, heightDp: Int): FormFactor = when {
    heightDp < 480 && widthDp > heightDp -> FormFactor.PhoneLandscape
    widthDp >= 840 -> FormFactor.TabletWide
    widthDp >= 600 -> FormFactor.Tablet
    else -> FormFactor.Phone
}

val LocalFormFactor = compositionLocalOf { FormFactor.Phone }

@Composable
fun currentFormFactor(): FormFactor {
    val c = LocalConfiguration.current
    return formFactorOf(c.screenWidthDp, c.screenHeightDp)
}
