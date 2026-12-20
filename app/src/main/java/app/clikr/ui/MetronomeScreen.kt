package app.clikr.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.clikr.R
import app.clikr.audio.PlayMode
import app.clikr.audio.SoundSet
import app.clikr.domain.MAX_BPM
import app.clikr.domain.MIN_BPM
import app.clikr.domain.TapTempo
import app.clikr.domain.clampBpm
import app.clikr.domain.defaultAccents
import app.clikr.domain.tempoName
import kotlin.math.roundToInt

@Composable
fun MetronomeScreen() {
    val c = LocalContainer.current
    val player = c.player
    val config by player.metronome.collectAsStateWithLifecycle()
    val state by player.state.collectAsStateWithLifecycle()
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    val playing = state.mode == PlayMode.Metronome
    val tap = remember { TapTempo() }
    var sigDialog by remember { mutableStateOf(false) }

    fun setBpm(v: Int) = player.updateMetronome { it.copy(bpm = clampBpm(v)) }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)

        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                BeatDots(
                    accents = config.accents,
                    current = if (playing) state.position?.beat else null,
                    onBeatClick = { i ->
                        player.updateMetronome { m -> m.copy(accents = m.accents.mapIndexed { j, a -> if (j == i) a.next() else a }) }
                    },
                )
                Text(stringResource(R.string.hint_accents), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(config.bpm.toString(), style = BigNumber)
                Text("BPM · ${tempoName(config.bpm)}", color = Brand.TextMuted)
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val less = stringResource(R.string.decrease, stringResource(R.string.tempo))
                val more = stringResource(R.string.increase, stringResource(R.string.tempo))
                FilledTonalIconButton(onClick = { setBpm(config.bpm - 1) }, Modifier.size(52.dp).semantics { contentDescription = less }) {
                    Text("−", style = MaterialTheme.typography.headlineMedium)
                }
                Slider(
                    value = config.bpm.toFloat(),
                    onValueChange = { setBpm(it.roundToInt()) },
                    valueRange = MIN_BPM.toFloat()..MAX_BPM.toFloat(),
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = Brand.Green, activeTrackColor = Brand.Green),
                )
                FilledTonalIconButton(onClick = { setBpm(config.bpm + 1) }, Modifier.size(52.dp).semantics { contentDescription = more }) {
                    Text("+", style = MaterialTheme.typography.headlineMedium)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile(config.sig.toString(), stringResource(R.string.time_signature), Modifier.weight(1f)) { sigDialog = true }
                Tile(subdivisionLabel(config.subdivision), stringResource(R.string.subdivision), Modifier.weight(1f)) {
                    player.updateMetronome { it.copy(subdivision = it.subdivision.next()) }
                }
                Tile(
                    stringResource(if (settings.soundSet == SoundSet.CLICK) R.string.sound_click else R.string.sound_beep),
                    stringResource(R.string.sound),
                    Modifier.weight(1f),
                ) {
                    c.settings.update { it.copy(soundSet = if (it.soundSet == SoundSet.CLICK) SoundSet.BEEP else SoundSet.CLICK) }
                }
            }
        }

        Box(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            OutlinedButton(
                onClick = { tap.tap(System.currentTimeMillis())?.let { setBpm(it) } },
                modifier = Modifier.size(76.dp).align(Alignment.CenterStart),
                shape = CircleShape,
                border = BorderStroke(2.dp, Brand.Outline),
            ) { Text(stringResource(R.string.tap), fontWeight = FontWeight.SemiBold) }
            Button(
                onClick = { player.toggleMetronome() },
                modifier = Modifier.size(108.dp).align(Alignment.Center),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.Ink),
            ) {
                Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (playing) R.string.stop else R.string.start),
                    modifier = Modifier.size(48.dp),
                )
            }
        }
    }

    if (sigDialog) {
        TimeSignatureDialog(
            initial = config.sig,
            onDismiss = { sigDialog = false },
            onConfirm = { sig ->
                player.updateMetronome { it.copy(sig = sig, accents = defaultAccents(sig)) }
                sigDialog = false
            },
        )
    }
}

/** Große Kachel mit Wert und Bezeichnung. */
@Composable
private fun Tile(value: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.height(76.dp), shape = RoundedCornerShape(16.dp), color = Brand.Surface) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.TextMuted)
        }
    }
}
