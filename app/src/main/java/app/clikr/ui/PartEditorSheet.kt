package app.clikr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.clikr.R
import app.clikr.domain.Accent
import app.clikr.domain.MAX_BPM
import app.clikr.domain.MIN_BPM
import app.clikr.domain.Part
import app.clikr.domain.fittedTo

/** Bearbeiten eines Teils; Änderungen gelten sofort, auch überall im Ablauf. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartEditorSheet(part: Part, uses: Int, onChange: (Part) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Brand.Surface,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.edit_part), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.edit_part_hint, uses), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, stringResource(R.string.delete_part)) }
            }

            OutlinedTextField(
                value = part.name,
                onValueChange = { onChange(part.copy(name = it)) },
                label = { Text(stringResource(R.string.name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Labeled(stringResource(R.string.bars), Modifier.weight(1f)) {
                    Stepper(part.bars, 1..256, { onChange(part.copy(bars = it)) }, stringResource(R.string.bars))
                }
                Labeled(stringResource(R.string.tempo_bpm), Modifier.weight(1f)) {
                    Stepper(part.bpm, MIN_BPM..MAX_BPM, { onChange(part.copy(bpm = it)) }, stringResource(R.string.tempo))
                }
            }

            Labeled(stringResource(R.string.time_signature)) {
                TimeSignatureChips(part.sig, { onChange(part.withSig(it)) })
            }

            Labeled(stringResource(R.string.accents)) {
                AccentBars(part.accents.fittedTo(part.sig)) { i ->
                    val list = part.accents.fittedTo(part.sig).toMutableList()
                    list[i] = list[i].next()
                    onChange(part.copy(accents = list))
                }
            }

            Surface(onClick = { onChange(part.copy(subdivision = part.subdivision.next())) }, shape = RoundedCornerShape(14.dp), color = Brand.SurfaceHigh) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.subdivision), modifier = Modifier.weight(1f))
                    Text(subdivisionLabel(part.subdivision), fontWeight = FontWeight.Bold)
                }
            }

            Surface(shape = RoundedCornerShape(14.dp), color = Brand.SurfaceHigh) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.tempo_ramp))
                            Text(stringResource(R.string.tempo_ramp_hint), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = part.targetBpm != null,
                            onCheckedChange = { on -> onChange(part.copy(targetBpm = if (on) part.bpm + 10 else null)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = Brand.Green, checkedThumbColor = Brand.Ink),
                        )
                    }
                    part.targetBpm?.let { target ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.target_tempo), modifier = Modifier.weight(1f), color = Brand.TextMuted)
                            Stepper(target, MIN_BPM..MAX_BPM, { onChange(part.copy(targetBpm = it)) }, stringResource(R.string.target_tempo))
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.Ink),
            ) { Text(stringResource(R.string.done), fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun Labeled(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
        content()
    }
}

/** Betonung als Balken: hoch = betont, mittel = leicht betont, niedrig = normal, leer = stumm. Antippen wechselt. */
@Composable
fun AccentBars(accents: List<Accent>, onToggle: (Int) -> Unit) {
    val names = mapOf(
        Accent.STRONG to stringResource(R.string.accent_strong),
        Accent.MEDIUM to stringResource(R.string.accent_medium),
        Accent.NORMAL to stringResource(R.string.accent_normal),
        Accent.MUTE to stringResource(R.string.accent_mute),
    )
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.SurfaceHigh).height(72.dp).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        accents.forEachIndexed { i, a ->
            val h = when (a) { Accent.STRONG -> 52.dp; Accent.MEDIUM -> 36.dp; Accent.NORMAL -> 20.dp; Accent.MUTE -> 6.dp }
            val label = stringResource(R.string.beat_accent, i + 1, names.getValue(a))
            Surface(
                onClick = { onToggle(i) },
                color = androidx.compose.ui.graphics.Color.Transparent,
                modifier = Modifier.weight(1f).height(56.dp).semantics { contentDescription = label },
            ) {
                Box(contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(6.dp)).background(accentColor(a).let { if (a == Accent.NORMAL) it.copy(alpha = 0.7f) else it }))
                }
            }
        }
    }
}
