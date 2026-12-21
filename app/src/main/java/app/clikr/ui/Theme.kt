package app.clikr.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.clikr.data.ThemeMode

/**
 * Alle Farben der App. Es gibt eine dunkle (Schwarz-Grün wie tikr) und eine helle Palette;
 * ein weiteres Theme ist eine weitere Palette.
 */
@Immutable
data class ClikrPalette(
    val dark: Boolean,
    /** Akzent: starke Betonung, aktive Elemente, Knöpfe. */
    val green: Color,
    /** Mittlere Betonung; unterscheidet sich in der Helligkeit vom Akzent. */
    val greenMedium: Color,
    val greenContainer: Color,
    val onGreenContainer: Color,
    /** Schrift und Symbole auf dem Akzent. */
    val onGreen: Color,
    /** Schrift auf der mittleren Betonung. */
    val onGreenMedium: Color,
    /** Hintergrund. */
    val ink: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val text: Color,
    val textMuted: Color,
    val outline: Color,
    /** Unbetonte Schläge. */
    val accentNormal: Color,
    /** Bereits gespielte Teile in der Zeitleiste. */
    val done: Color,
    /** Farben der Teile in Zeitleisten (verschieden hell, nicht nur Farbton). */
    val parts: List<Color>,
)

val DarkPalette = ClikrPalette(
    dark = true,
    green = Color(0xFF5FFF00),
    greenMedium = Color(0xFF3DA300),
    greenContainer = Color(0xFF1F3A0A),
    onGreenContainer = Color(0xFFD4FFB8),
    onGreen = Color(0xFF0E0E0E),
    onGreenMedium = Color(0xFF0E0E0E),
    ink = Color(0xFF0E0E0E),
    surface = Color(0xFF1B1B1B),
    surfaceHigh = Color(0xFF242424),
    surfaceHighest = Color(0xFF2E2E2E),
    text = Color(0xFFF2F2F2),
    textMuted = Color(0xFFA8A8A8),
    outline = Color(0xFF3A3A3A),
    accentNormal = Color(0xFFC4C4C4),
    done = Color(0xFF5A5A5A),
    parts = listOf(
        Color(0xFF8E8E8E), Color(0xFFC4C4C4), Color(0xFF5FFF00), Color(0xFF3DA300), Color(0xFF5A5A5A), Color(0xFFE4FFD1),
    ),
)

/** Hell: #5FFF00 hat auf Weiß zu wenig Kontrast, deshalb das dunklere Grün von tikr. */
val LightPalette = ClikrPalette(
    dark = false,
    green = Color(0xFF2E8A00),
    greenMedium = Color(0xFF7CCB45),
    greenContainer = Color(0xFFE4FFD1),
    onGreenContainer = Color(0xFF1F3A0A),
    onGreen = Color(0xFFFFFFFF),
    onGreenMedium = Color(0xFF141414),
    ink = Color(0xFFFAFAFA),
    surface = Color(0xFFF0F0F0),
    surfaceHigh = Color(0xFFE6E6E6),
    surfaceHighest = Color(0xFFD9D9D9),
    text = Color(0xFF141414),
    textMuted = Color(0xFF5C5C5C),
    outline = Color(0xFFC4C4C4),
    accentNormal = Color(0xFF8E8E8E),
    done = Color(0xFFB5B5B5),
    parts = listOf(
        Color(0xFF757575), Color(0xFFB5B5B5), Color(0xFF2E8A00), Color(0xFF7CCB45), Color(0xFF3F3F3F), Color(0xFFBFE8A0),
    ),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** Kurzer Zugriff auf die aktuelle Palette, z. B. `Brand.Green`. */
object Brand {
    val Green: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.green
    val GreenMedium: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.greenMedium
    val GreenContainer: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.greenContainer
    val OnGreenContainer: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.onGreenContainer
    val OnGreen: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.onGreen
    val OnGreenMedium: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.onGreenMedium
    val Ink: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.ink
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface
    val SurfaceHigh: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surfaceHigh
    val SurfaceHighest: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surfaceHighest
    val Text: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.text
    val TextMuted: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.textMuted
    val Outline: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.outline
}

private fun colorScheme(p: ClikrPalette) = (if (p.dark) darkColorScheme() else lightColorScheme()).copy(
    primary = p.green,
    onPrimary = p.onGreen,
    primaryContainer = p.greenContainer,
    onPrimaryContainer = p.onGreenContainer,
    secondary = if (p.dark) Color(0xFFC4C4C4) else Color(0xFF4A4A4A),
    onSecondary = p.onGreen,
    secondaryContainer = if (p.dark) Color(0xFF26331C) else Color(0xFFE4FFD1),
    onSecondaryContainer = if (p.dark) Color(0xFFE4FFD1) else Color(0xFF1F3A0A),
    tertiary = if (p.dark) Color(0xFFFFB95C) else Color(0xFF9A5B00),
    onTertiary = if (p.dark) Color(0xFF2E1A00) else Color(0xFFFFFFFF),
    background = p.ink,
    onBackground = p.text,
    surface = p.ink,
    onSurface = p.text,
    surfaceVariant = p.surfaceHighest,
    onSurfaceVariant = if (p.dark) Color(0xFFC4C4C4) else Color(0xFF4A4A4A),
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = if (p.dark) Color(0xFF080808) else Color(0xFFFFFFFF),
    surfaceContainerLow = if (p.dark) Color(0xFF141414) else Color(0xFFF4F4F4),
    surfaceContainer = p.surface,
    surfaceContainerHigh = p.surfaceHigh,
    surfaceContainerHighest = p.surfaceHighest,
    inverseSurface = if (p.dark) Color(0xFFF2F2F2) else Color(0xFF2A2A2A),
    inverseOnSurface = if (p.dark) Color(0xFF141414) else Color(0xFFF2F2F2),
    outline = if (p.dark) Color(0xFF8E8E8E) else Color(0xFF757575),
    outlineVariant = p.outline,
    error = if (p.dark) Color(0xFFFFB4AB) else Color(0xFFBA1A1A),
    onError = if (p.dark) Color(0xFF690005) else Color(0xFFFFFFFF),
)

private val DarkScheme = colorScheme(DarkPalette)
private val LightScheme = colorScheme(LightPalette)

private val base = Typography()

private val Type = base.copy(
    displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-2).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
)

/** Große Ziffern (BPM, Taktzähler): aus einem Meter Abstand lesbar. */
val BigNumber = TextStyle(fontSize = 112.sp, fontWeight = FontWeight.Bold, letterSpacing = (-4).sp, lineHeight = 112.sp)

/** Ob dunkel dargestellt wird: nach Einstellung, bei „Wie im System“ nach dem Gerät. */
@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun ClikrTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, typography = Type, content = content)
    }
}
