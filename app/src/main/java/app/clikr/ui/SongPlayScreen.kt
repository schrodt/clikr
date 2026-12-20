package app.clikr.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.clikr.R
import app.clikr.audio.PlayMode
import app.clikr.domain.Segment
import app.clikr.domain.Song
import app.clikr.domain.SongPlan
import kotlin.math.roundToInt

@Composable
fun SongPlayScreen(songId: Long, onBack: () -> Unit) {
    val c = LocalContainer.current
    val player = c.player
    var song by remember { mutableStateOf<Song?>(null) }
    val state by player.state.collectAsStateWithLifecycle()
    var lastSegment by remember { mutableIntStateOf(0) }

    LaunchedEffect(songId) {
        song = c.songs.get(songId)?.also { player.playSong(it) }
    }
    DisposableEffect(Unit) {
        onDispose { if (player.state.value.mode is PlayMode.SongMode) player.stop() }
    }

    val s = song ?: return
    val plan = remember(s) { SongPlan(s) }
    val mode = state.mode as? PlayMode.SongMode
    val playing = mode != null
    val pos = if (playing) state.position else null
    val segIndex = pos?.segment ?: lastSegment
    LaunchedEffect(pos?.segment) { pos?.segment?.let { lastSegment = it } }
    val seg: Segment = plan.segments.getOrNull(segIndex) ?: plan.segments.firstOrNull() ?: return
    val next = plan.segments.getOrNull(segIndex + 1)
    val elapsed = plan.startTimes.getOrElse(segIndex) { 0.0 } +
        (pos?.let { p -> seg.secondsUntil(p.bar, p.beat) } ?: 0.0)
    val meter = seg.meterOf(pos?.bar ?: 0)

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.back)) }
            Text(s.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1)
            Text("${formatDuration(elapsed)} / ${formatDuration(plan.durationSeconds())}", color = Brand.TextMuted)
        }
        Spacer(Modifier.height(8.dp))
        ArrangementBar(s, Modifier.fillMaxWidth().height(10.dp), highlight = seg.itemIndex.coerceAtLeast(0).takeIf { !seg.isCountIn } ?: -1)

        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                if (seg.isCountIn) stringResource(R.string.count_in_label).uppercase()
                else stringResource(R.string.section_x_of_y, seg.itemIndex + 1, s.arrangement.size).uppercase(),
                color = Brand.TextMuted, letterSpacing = 2.sp, style = MaterialTheme.typography.labelLarge,
            )
            Text(if (seg.isCountIn) "" else seg.name, style = MaterialTheme.typography.headlineMedium)
            if (seg.repeats > 1) {
                Text(stringResource(R.string.repetition_x_of_y, seg.repeat + 1, seg.repeats), color = Brand.Green)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                buildAnnotatedString {
                    append(((pos?.bar ?: 0) + 1).toString())
                    withStyle(SpanStyle(fontSize = 44.sp, color = Brand.TextMuted)) { append("/${seg.bars}") }
                },
                style = BigNumber,
            )
            Text(stringResource(R.string.bar), color = Brand.TextMuted)
            Spacer(Modifier.height(20.dp))
            BeatDots(meter.accents, pos?.beat)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip(meter.sig.toString())
                Chip("${(pos?.bpm ?: seg.startBpm.toDouble()).roundToInt()} BPM")
            }
        }

        next?.let { n ->
            Surface(shape = RoundedCornerShape(16.dp), color = Brand.Surface, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.up_next), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                        Text(
                            n.name + (if (n.repeats > 1) " ${n.repeat + 1}/${n.repeats}" else "") + " · " +
                                pluralStringResource(R.plurals.bars, n.bars, n.bars),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        n.meters.map { it.sig }.distinct().joinToString(" · ") + "\n${n.startBpm}" + (n.endBpm?.let { " → $it" } ?: "") + " BPM",
                        color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            FilledIconToggleButton(
                checked = mode?.loop == true,
                onCheckedChange = { player.setLoop(it) },
                enabled = playing,
                colors = IconButtonDefaults.filledIconToggleButtonColors(checkedContainerColor = Brand.GreenContainer, checkedContentColor = Brand.Green),
                modifier = Modifier.size(52.dp),
            ) { Icon(Icons.Filled.Repeat, stringResource(R.string.loop_section)) }
            IconButton(
                onClick = { player.jumpTo(plan.previousItemStart(segIndex, pos?.bar ?: 0)) },
                enabled = playing, modifier = Modifier.size(52.dp),
            ) { Icon(Icons.Filled.SkipPrevious, stringResource(R.string.previous_section), Modifier.size(32.dp)) }
            Button(
                onClick = { if (playing) player.stop() else player.playSong(s, lastSegment) },
                shape = CircleShape,
                modifier = Modifier.size(88.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.Ink),
            ) {
                Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    stringResource(if (playing) R.string.stop else R.string.start),
                    Modifier.size(40.dp),
                )
            }
            IconButton(
                onClick = { plan.nextItemStart(segIndex)?.let { player.jumpTo(it) } },
                enabled = playing && plan.nextItemStart(segIndex) != null, modifier = Modifier.size(52.dp),
            ) { Icon(Icons.Filled.SkipNext, stringResource(R.string.next_section), Modifier.size(32.dp)) }
            IconButton(
                onClick = { lastSegment = 0; if (playing) player.playSong(s) },
                modifier = Modifier.size(52.dp),
            ) { Icon(Icons.Filled.Replay, stringResource(R.string.from_start)) }
        }
    }
}

@Composable
private fun Chip(text: String) {
    Surface(shape = RoundedCornerShape(50), color = Brand.Surface) {
        Text(text, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.titleSmall)
    }
}
