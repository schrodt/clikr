package app.clikr.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Farben, übernommen von tikr: Schwarz-Grün. */
object Brand {
    val Green = Color(0xFF5FFF00)
    /** Dunkleres Grün für „leicht betont“; unterscheidet sich in der Helligkeit vom Grün. */
    val GreenMedium = Color(0xFF3DA300)
    val GreenContainer = Color(0xFF1F3A0A)
    val OnGreenContainer = Color(0xFFD4FFB8)
    val Ink = Color(0xFF0E0E0E)
    val Surface = Color(0xFF1B1B1B)
    val SurfaceHigh = Color(0xFF242424)
    val SurfaceHighest = Color(0xFF2E2E2E)
    val Text = Color(0xFFF2F2F2)
    val TextMuted = Color(0xFFA8A8A8)
    val Outline = Color(0xFF3A3A3A)
}

private val Colors = darkColorScheme(
    primary = Brand.Green,
    onPrimary = Brand.Ink,
    primaryContainer = Brand.GreenContainer,
    onPrimaryContainer = Brand.OnGreenContainer,
    secondary = Color(0xFFC4C4C4),
    onSecondary = Brand.Ink,
    secondaryContainer = Color(0xFF26331C),
    onSecondaryContainer = Color(0xFFE4FFD1),
    tertiary = Color(0xFFFFB95C),
    onTertiary = Color(0xFF2E1A00),
    background = Brand.Ink,
    onBackground = Brand.Text,
    surface = Brand.Ink,
    onSurface = Brand.Text,
    surfaceVariant = Brand.SurfaceHighest,
    onSurfaceVariant = Color(0xFFC4C4C4),
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color(0xFF080808),
    surfaceContainerLow = Color(0xFF141414),
    surfaceContainer = Brand.Surface,
    surfaceContainerHigh = Brand.SurfaceHigh,
    surfaceContainerHighest = Brand.SurfaceHighest,
    outline = Color(0xFF8E8E8E),
    outlineVariant = Brand.Outline,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val base = Typography()

private val Type = base.copy(
    displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-2).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
)

/** Große Ziffern (BPM, Taktzähler): aus einem Meter Abstand lesbar. */
val BigNumber = TextStyle(fontSize = 112.sp, fontWeight = FontWeight.Bold, letterSpacing = (-4).sp, lineHeight = 112.sp)

@Composable
fun ClikrTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Type, content = content)
}
