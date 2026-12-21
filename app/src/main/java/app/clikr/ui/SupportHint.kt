package app.clikr.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.clikr.R

/**
 * Dezenter Hinweis „clikr unterstützen“ (wie in tikr): erscheint frühestens 30 Tage nach dem ersten
 * Start (bei bestehenden Installationen: nach dem ersten Start einer Version mit diesem Hinweis).
 * „Unterstützen“ und „Später erinnern“ blenden ihn 90 Tage aus, „Nicht mehr anzeigen“ dauerhaft.
 * Der Zustand liegt in einer eigenen Einstellungsdatei auf dem Gerät.
 */
object SupportHint {
    const val FIRST_DELAY_MS = 30L * 24 * 60 * 60 * 1000
    const val SNOOZE_MS = 90L * 24 * 60 * 60 * 1000

    data class State(val firstSeenMs: Long, val snoozeUntilMs: Long, val dismissed: Boolean)

    /** Reine Regel, damit sie ohne Android testbar ist. */
    fun shouldShow(s: State, nowMs: Long): Boolean =
        !s.dismissed && nowMs >= s.firstSeenMs + FIRST_DELAY_MS && nowMs >= s.snoozeUntilMs

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("support_hint", Context.MODE_PRIVATE)

    /** Liest den Zustand; beim allerersten Aufruf wird „erster Start“ auf jetzt gesetzt. */
    fun load(ctx: Context, nowMs: Long): State {
        val p = prefs(ctx)
        val first = p.getLong("first_seen", 0L).takeIf { it > 0 }
            ?: nowMs.also { p.edit().putLong("first_seen", it).apply() }
        return State(first, p.getLong("snooze_until", 0L), p.getBoolean("dismissed", false))
    }

    fun snooze(ctx: Context, nowMs: Long) = prefs(ctx).edit().putLong("snooze_until", nowMs + SNOOZE_MS).apply()
    fun dismiss(ctx: Context) = prefs(ctx).edit().putBoolean("dismissed", true).apply()
}

/** Karte am Ende der Song-Liste; zeigt sich nur, wenn [SupportHint.shouldShow] es erlaubt. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportHintCard(nowMs: () -> Long = System::currentTimeMillis) {
    val ctx = LocalContext.current
    val uri = LocalUriHandler.current
    var visible by remember { mutableStateOf(SupportHint.shouldShow(SupportHint.load(ctx, nowMs()), nowMs())) }
    if (!visible) return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Brand.Surface,
        border = BorderStroke(1.dp, Brand.GreenMedium),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = Brand.Green)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.support_hint_title), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.support_hint_text), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
            FlowRow(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                val muted = ButtonDefaults.textButtonColors(contentColor = Brand.TextMuted)
                TextButton(onClick = { SupportHint.dismiss(ctx); visible = false }, colors = muted) {
                    Text(stringResource(R.string.support_hint_never))
                }
                TextButton(onClick = { SupportHint.snooze(ctx, nowMs()); visible = false }, colors = muted) {
                    Text(stringResource(R.string.support_hint_later))
                }
                Button(
                    onClick = {
                        // Nach dem Tippen nicht gleich wieder nachfragen.
                        SupportHint.snooze(ctx, nowMs()); visible = false
                        runCatching { uri.openUri(KOFI_URL) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.OnGreen),
                ) { Text(stringResource(R.string.support_hint_support)) }
            }
        }
    }
}
