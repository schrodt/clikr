package app.clikr.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.clikr.R
import app.clikr.audio.PlayMode
import app.clikr.audio.SoundSet
import app.clikr.domain.MAX_BPM
import app.clikr.domain.MIN_BPM
import app.clikr.domain.Subdivision
import app.clikr.domain.TapTempo
import app.clikr.domain.TimeSignature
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
    val form = LocalFormFactor.current

    fun setBpm(v: Int) = player.updateMetronome { it.copy(bpm = clampBpm(v)) }
    fun setSig(sig: TimeSignature) = player.updateMetronome { if (it.sig == sig) it else it.copy(sig = sig, accents = defaultAccents(sig)) }
    fun toggleAccent(i: Int) =
        player.updateMetronome { m -> m.copy(accents = m.accents.mapIndexed { j, a -> if (j == i) a.next() else a }) }
    fun nextSound() = c.settings.update { it.copy(soundSet = if (it.soundSet == SoundSet.CLICK) SoundSet.BEEP else SoundSet.CLICK) }
    val soundLabel = stringResource(if (settings.soundSet == SoundSet.CLICK) R.string.sound_click else R.string.sound_beep)

    val dots = @Composable { size: Dp ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BeatDots(
                accents = config.accents,
                current = if (playing) state.position?.beat else null,
                onBeatClick = ::toggleAccent,
                dotSize = size,
            )
            Text(stringResource(R.string.hint_accents), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
    val bpm = @Composable { style: TextStyle ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(config.bpm.toString(), style = style)
            Text("BPM · ${tempoName(config.bpm)}", color = Brand.TextMuted)
        }
    }
    val tempoRow = @Composable { TempoRow(config.bpm, ::setBpm) }
    val tiles = @Composable { height: Dp ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(config.sig.toString(), stringResource(R.string.time_signature), Modifier.weight(1f), height) { sigDialog = true }
            Tile(subdivisionLabel(config.subdivision), stringResource(R.string.subdivision), Modifier.weight(1f), height) {
                player.updateMetronome { it.copy(subdivision = it.subdivision.next()) }
            }
            Tile(soundLabel, stringResource(R.string.sound), Modifier.weight(1f), height) { nextSound() }
        }
    }
    val transport = @Composable { playSize: Dp, tapSize: Dp ->
        Box(Modifier.fillMaxWidth()) {
            TapButton(tapSize, Modifier.align(Alignment.CenterStart)) { tap.tap(System.currentTimeMillis())?.let { setBpm(it) } }
            PlayButton(playing, playSize, Modifier.align(Alignment.Center)) { player.toggleMetronome() }
        }
    }

    when (form) {
        FormFactor.PhoneLandscape -> Row(
            Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                dots(20.dp)
                bpm(BigNumber.copy(fontSize = 104.sp, lineHeight = 104.sp))
            }
            Column(Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tempoRow()
                tiles(60.dp)
                transport(80.dp, 60.dp)
            }
        }

        FormFactor.TabletWide -> Row(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxHeight().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically),
            ) {
                dots(30.dp)
                bpm(BigNumber.copy(fontSize = 200.sp, lineHeight = 200.sp, letterSpacing = (-8).sp))
                Box(Modifier.width(360.dp)) {
                    TapButton(84.dp, Modifier.align(Alignment.CenterStart)) { tap.tap(System.currentTimeMillis())?.let { setBpm(it) } }
                    PlayButton(playing, 128.dp, Modifier.align(Alignment.Center)) { player.toggleMetronome() }
                }
            }
            VerticalDivider(color = Brand.SurfaceHigh)
            // Alles, was am Handy in Dialogen steckt, direkt im Panel.
            Column(
                Modifier.width(400.dp).fillMaxHeight().background(Brand.Surface.copy(alpha = 0.5f))
                    .verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                PanelSection(stringResource(R.string.tempo)) { tempoRow() }
                PanelSection(stringResource(R.string.time_signature)) { TimeSignatureChips(config.sig, ::setSig) }
                PanelSection(stringResource(R.string.accents)) { AccentBars(config.accents, ::toggleAccent) }
                PanelSection(stringResource(R.string.subdivision)) {
                    ChoiceRow(Subdivision.entries, config.subdivision, { subdivisionLabel(it) }) { sub ->
                        player.updateMetronome { it.copy(subdivision = sub) }
                    }
                }
                PanelSection(stringResource(R.string.sound)) {
                    ChoiceRow(SoundSet.entries, settings.soundSet, {
                        stringResource(if (it == SoundSet.CLICK) R.string.sound_click else R.string.sound_beep)
                    }) { set -> c.settings.update { it.copy(soundSet = set) } }
                }
            }
        }

        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.fillMaxHeight().widthIn(max = 560.dp).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                if (!form.hasRail) Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge) else Spacer(Modifier.height(1.dp))
                Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { dots(22.dp) }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { bpm(BigNumber) }
                    tempoRow()
                    tiles(76.dp)
                }
                Box(Modifier.padding(bottom = 8.dp)) { transport(108.dp, 76.dp) }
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

@Composable
private fun TempoRow(bpm: Int, setBpm: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val less = stringResource(R.string.decrease, stringResource(R.string.tempo))
        val more = stringResource(R.string.increase, stringResource(R.string.tempo))
        FilledTonalIconButton(onClick = { setBpm(bpm - 1) }, Modifier.size(52.dp).semantics { contentDescription = less }) {
            Text("−", style = MaterialTheme.typography.headlineMedium)
        }
        Slider(
            value = bpm.toFloat(),
            onValueChange = { setBpm(it.roundToInt()) },
            valueRange = MIN_BPM.toFloat()..MAX_BPM.toFloat(),
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = Brand.Green, activeTrackColor = Brand.Green),
        )
        FilledTonalIconButton(onClick = { setBpm(bpm + 1) }, Modifier.size(52.dp).semantics { contentDescription = more }) {
            Text("+", style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun TapButton(size: Dp, modifier: Modifier, onTap: () -> Unit) {
    OutlinedButton(
        onClick = onTap,
        modifier = modifier.size(size),
        shape = CircleShape,
        border = BorderStroke(2.dp, Brand.Outline),
        contentPadding = PaddingValues(0.dp),
    ) { Text(stringResource(R.string.tap), fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun PlayButton(playing: Boolean, size: Dp, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.size(size),
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.OnGreen),
    ) {
        Icon(
            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = stringResource(if (playing) R.string.stop else R.string.start),
            modifier = Modifier.size(size * 0.44f),
        )
    }
}

@Composable
private fun PanelSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title.uppercase(), color = Brand.TextMuted, style = MaterialTheme.typography.labelLarge)
        content()
    }
}

/** Auswahl als Reihe von Chips, die gewählte grün. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceRow(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { o ->
            FilterChip(
                selected = o == selected,
                onClick = { onSelect(o) },
                label = { Text(label(o), fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Brand.Green, selectedLabelColor = Brand.OnGreen),
            )
        }
    }
}

/** Große Kachel mit Wert und Bezeichnung. */
@Composable
private fun Tile(value: String, label: String, modifier: Modifier = Modifier, height: Dp = 76.dp, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.height(height), shape = RoundedCornerShape(16.dp), color = Brand.Surface) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.TextMuted)
        }
    }
}
