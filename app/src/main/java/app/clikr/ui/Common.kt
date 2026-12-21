package app.clikr.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.clikr.domain.Accent

fun ClikrPalette.accentColor(accent: Accent): Color = when (accent) {
    Accent.STRONG -> green
    Accent.MEDIUM -> greenMedium
    Accent.NORMAL -> accentNormal
    Accent.MUTE -> surfaceHighest
}

@Composable
@ReadOnlyComposable
fun accentColor(accent: Accent): Color = LocalPalette.current.accentColor(accent)

/**
 * Schlag-Punkte: einer pro Schlag, der aktuelle groß und hell. Nach einer Gruppe
 * (vor jedem betonten Schlag) etwas mehr Abstand, damit 2+2+3 sichtbar wird.
 */
@Composable
fun BeatDots(
    accents: List<Accent>, current: Int?, modifier: Modifier = Modifier, onBeatClick: ((Int) -> Unit)? = null,
    dotSize: Dp = 22.dp,
) {
    // Viele Schläge: kleiner, damit die Reihe auf den Bildschirm passt.
    val small = if (accents.size > 8) dotSize * 0.72f else dotSize
    Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        accents.forEachIndexed { i, accent ->
            val active = i == current
            val size by animateDpAsState(if (active) small * 1.4f else small, label = "dot")
            val base = accentColor(accent)
            val color = when {
                active -> if (accent == Accent.MUTE) Brand.TextMuted else base
                accent == Accent.NORMAL -> Brand.SurfaceHighest
                accent == Accent.MUTE -> Color.Transparent
                else -> base.copy(alpha = 0.35f)
            }
            // Fester Abstand: Die Betonung zeigt sich nur in der Farbe, damit die Punkte beim Ändern nicht verrutschen.
            val gap = 6.dp
            val click = if (onBeatClick != null) Modifier.clip(CircleShape).clickable { onBeatClick(i) } else Modifier
            Box(Modifier.padding(start = if (i == 0) 0.dp else gap).size(small * 1.4f + if (onBeatClick != null) 12.dp else 0.dp).then(click), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(size).clip(CircleShape).background(color)
                        .then(if (accent == Accent.MUTE && !active) Modifier.background(Brand.Surface) else Modifier)
                )
            }
        }
    }
}

fun formatDuration(seconds: Double): String {
    val total = seconds.toInt()
    return "%d:%02d".format(total / 60, total % 60)
}
