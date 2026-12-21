package app.clikr.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.clikr.R

/** Kurze Hinweise, die nach einem Update einmal erscheinen. */
object WhatsNew {
    /** Hinweise je Version (ohne Zusatz wie „-rc1“). Für eine neue Version hier und in strings.xml ergänzen. */
    val notes: Map<String, Int> = mapOf(
        "0.4.0" to R.array.whats_new_0_4_0,
        "0.5.0" to R.array.whats_new_0_5_0,
    )

    /** 0.4.0-rc1 → 0.4.0: Vorabversionen zeigen die Hinweise ihrer Version. */
    fun baseVersion(version: String): String = version.substringBefore('-')

    fun notesFor(version: String): Int? = notes[baseVersion(version)]

    /**
     * Hinweise zeigen? Nur wenn es welche gibt, die App schon vorher benutzt wurde ([existingUser])
     * und sie für diese Version noch nicht gezeigt wurden.
     */
    fun pending(current: String, lastSeen: String?, existingUser: Boolean): Boolean =
        existingUser && notesFor(current) != null && lastSeen?.let(::baseVersion) != baseVersion(current)
}

@Composable
fun WhatsNewDialog(version: String, onDismiss: () -> Unit) {
    val res = WhatsNew.notesFor(version) ?: return
    val items = stringArrayResource(res)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.whats_new_title, WhatsNew.baseVersion(version))) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEach { item ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("•", color = Brand.Green, fontWeight = FontWeight.Bold)
                        Text(item)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.whats_new_ok), color = Brand.Green) } },
        containerColor = Brand.Surface,
    )
}
