package app.clikr.ui

import androidx.compose.foundation.background
import androidx.compose.ui.semantics.selected
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.BorderStroke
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
import app.clikr.domain.Meter

/** Bearbeiten eines Teils; Änderungen gelten sofort, auch überall im Ablauf. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartEditorSheet(part: Part, uses: Int, onChange: (Part) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Brand.Surface,
    ) {
        PartEditorContent(part, uses, onChange, onDelete, onDismiss, Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp))
    }
}

/** Auf breiten Bildschirmen: derselbe Editor als Panel neben dem Ablauf. */
@Composable
fun PartEditorPanel(part: Part, uses: Int, onChange: (Part) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(20.dp), color = Brand.Surface, modifier = modifier) {
        PartEditorContent(part, uses, onChange, onDelete, onDismiss, Modifier.padding(20.dp), showClose = true)
    }
}

@Composable
private fun PartEditorContent(
    part: Part, uses: Int, onChange: (Part) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit,
    modifier: Modifier, showClose: Boolean = false,
) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).then(modifier),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.edit_part), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.edit_part_hint, uses), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, stringResource(R.string.delete_part)) }
                if (showClose) IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, stringResource(R.string.close)) }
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

            MeterSequenceEditor(part, onChange)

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
                            colors = SwitchDefaults.colors(checkedTrackColor = Brand.Green, checkedThumbColor = Brand.OnGreen),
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
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.OnGreen),
            ) { Text(stringResource(R.string.done), fontWeight = FontWeight.SemiBold) }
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

/**
 * Taktfolge eines Teils: eine Reihe von Takten mit eigener Taktart und Betonung (z. B. 6/8 6/8 5/8).
 * Ein Takt ist ausgewählt; Taktart und Betonung darunter gelten für ihn.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeterSequenceEditor(part: Part, onChange: (Part) -> Unit) {
    val meters = part.meters
    var selected by remember(part.id) { mutableIntStateOf(0) }
    val sel = selected.coerceIn(0, meters.lastIndex)
    fun setMeters(list: List<Meter>) {
        // Der Teil soll mindestens einmal die ganze Folge spielen.
        val p = part.withMeters(list)
        onChange(if (p.bars < list.size) p.copy(bars = list.size) else p)
    }

    Labeled(stringResource(R.string.meter_sequence)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            meters.forEachIndexed { i, m ->
                val active = i == sel
                val label = stringResource(R.string.meter_bar_n, i + 1, m.sig.toString())
                Surface(
                    onClick = { selected = i },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) Brand.GreenContainer else Brand.SurfaceHigh,
                    border = if (active) BorderStroke(1.5.dp, Brand.Green) else null,
                    modifier = Modifier.semantics { contentDescription = label; this.selected = active },
                ) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${i + 1}", color = Brand.TextMuted, style = MaterialTheme.typography.labelSmall)
                        Text(m.sig.toString(), fontWeight = FontWeight.Bold, color = if (active) Brand.Green else Brand.Text)
                    }
                }
            }
            Surface(
                onClick = {
                    setMeters(meters + meters[sel])
                    selected = meters.size
                },
                shape = RoundedCornerShape(10.dp),
                color = Brand.Ink,
                border = BorderStroke(1.5.dp, Brand.Outline),
                enabled = meters.size < MAX_METERS,
            ) {
                Row(Modifier.height(44.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.meter_add))
                }
            }
        }
        Text(
            if (meters.size == 1) stringResource(R.string.meter_sequence_hint_single)
            else stringResource(R.string.meter_sequence_hint, meters.size, part.bars) +
                (if (part.bars % meters.size != 0) " " + stringResource(R.string.meter_sequence_partial) else ""),
            color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall,
        )
    }

    val meter = meters[sel]
    Labeled(
        if (meters.size == 1) stringResource(R.string.time_signature)
        else stringResource(R.string.time_signature_of_bar, sel + 1),
    ) {
        TimeSignatureChips(meter.sig, { sig -> setMeters(meters.toMutableList().also { it[sel] = meter.withSig(sig) }) })
    }

    Labeled(stringResource(R.string.accents)) {
        AccentBars(meter.accents) { i ->
            val accents = meter.accents.toMutableList().also { it[i] = it[i].next() }
            setMeters(meters.toMutableList().also { it[sel] = meter.copy(accents = accents) })
        }
    }

    if (meters.size > 1) {
        TextButton(onClick = {
            setMeters(meters.toMutableList().also { it.removeAt(sel) })
            selected = (sel - 1).coerceAtLeast(0)
        }) { Text(stringResource(R.string.meter_remove, sel + 1), color = Brand.TextMuted) }
    }
}

/** Höchstens so viele Takte in einer Taktfolge. */
private const val MAX_METERS = 32
