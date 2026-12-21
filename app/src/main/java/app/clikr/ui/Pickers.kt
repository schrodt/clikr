package app.clikr.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.clikr.R
import app.clikr.domain.Subdivision
import app.clikr.domain.TimeSignature

/** Auswahl der Taktart: gängige Taktarten als Chips, darunter frei einstellbar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeSignatureChips(value: TimeSignature, onChange: (TimeSignature) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TimeSignature.PRESETS.forEach { sig ->
                FilterChip(
                    selected = sig == value,
                    onClick = { onChange(sig) },
                    label = { Text(sig.toString(), fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Brand.Green,
                        selectedLabelColor = Brand.OnGreen,
                    ),
                )
            }
        }
        // Eigene Taktart: Zähler und Nenner untereinander, damit es auch im schmalen Dialog passt.
        Text(stringResource(R.string.custom_sig, value.toString()), color = Brand.TextMuted, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.beats_per_bar), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Stepper(value.beats, 1..32, onChange = { onChange(TimeSignature(it, value.unit)) }, label = stringResource(R.string.beats_per_bar))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.note_value), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            val units = listOf(2, 4, 8, 16, 32)
            Stepper(
                value.unit, 2..32,
                onChange = { n ->
                    val i = units.indexOf(value.unit)
                    val next = if (n > value.unit) units.getOrElse(i + 1) { value.unit } else units.getOrElse(i - 1) { value.unit }
                    onChange(TimeSignature(value.beats, next))
                },
                label = stringResource(R.string.note_value),
                text = "1/${value.unit}",
            )
        }
    }
}

@Composable
fun TimeSignatureDialog(initial: TimeSignature, onDismiss: () -> Unit, onConfirm: (TimeSignature) -> Unit) {
    var sig by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.time_signature)) },
        // Quer am Handy ist der Dialog höher als der Bildschirm: dann scrollen.
        text = { TimeSignatureChips(sig, { sig = it }, Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { onConfirm(sig) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun subdivisionLabel(s: Subdivision): String = when (s) {
    Subdivision.NONE -> stringResource(R.string.subdivision_none)
    Subdivision.TWO -> stringResource(R.string.subdivision_two)
    Subdivision.THREE -> stringResource(R.string.subdivision_three)
    Subdivision.FOUR -> stringResource(R.string.subdivision_four)
}

/** − Wert + mit großen Tasten. */
@Composable
fun Stepper(
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    text: String = value.toString(),
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        val less = stringResource(R.string.decrease, label)
        val more = stringResource(R.string.increase, label)
        androidx.compose.material3.FilledTonalIconButton(
            onClick = { onChange((value - step).coerceIn(range)) },
            enabled = value > range.first,
            modifier = Modifier.semantics { contentDescription = less },
        ) { Text("−", style = MaterialTheme.typography.titleLarge) }
        Text(
            text, Modifier.width(52.dp), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
        )
        androidx.compose.material3.FilledTonalIconButton(
            onClick = { onChange((value + step).coerceIn(range)) },
            enabled = value < range.last,
            modifier = Modifier.semantics { contentDescription = more },
        ) { Text("+", style = MaterialTheme.typography.titleLarge) }
    }
}
