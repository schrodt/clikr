package app.clikr.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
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

    val form = LocalFormFactor.current
    val bar = pos?.bar ?: 0
    // Taktart des nächsten Takts, auch über das Ende des Teils hinaus.
    val nextMeter = if (bar + 1 < seg.bars) seg.meterOf(bar + 1) else next?.meterOf(0)

    fun startAt(segment: Int) { if (playing) player.jumpTo(segment) else lastSegment = segment }

    val time = "${formatDuration(elapsed)} / ${formatDuration(plan.durationSeconds())}"
    val header = @Composable { modifier: Modifier, withTime: Boolean ->
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.back)) }
            Text(s.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 2)
            if (withTime) Text(time, color = Brand.TextMuted)
        }
    }
    val timeline = @Composable { height: Dp ->
        ArrangementBar(s, Modifier.fillMaxWidth().height(height), highlight = seg.itemIndex.coerceAtLeast(0).takeIf { !seg.isCountIn } ?: -1)
    }
    val sectionLabel = if (seg.isCountIn) stringResource(R.string.count_in_label).uppercase()
    else stringResource(R.string.section_x_of_y, seg.itemIndex + 1, s.arrangement.size).uppercase()
    val counter = @Composable { size: TextUnit ->
        Text(
            buildAnnotatedString {
                append((bar + 1).toString())
                withStyle(SpanStyle(fontSize = size * 0.36f, color = Brand.TextMuted)) { append("/${seg.bars}") }
            },
            style = BigNumber.copy(fontSize = size, lineHeight = size),
        )
    }
    val chips = @Composable {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip(meter.sig.toString())
            Chip("${(pos?.bpm ?: seg.startBpm.toDouble()).roundToInt()} BPM")
        }
    }
    val upNext = @Composable { modifier: Modifier -> next?.let { NextCard(it, modifier) } }
    val controls = @Composable { playSize: Dp, gap: Arrangement.Horizontal ->
        Transport(
            playing = playing, loop = mode?.loop == true, playSize = playSize, arrangement = gap,
            onLoop = { player.setLoop(it) },
            onPrevious = { player.jumpTo(plan.previousItemStart(segIndex, bar)) },
            onPlay = { if (playing) player.stop() else player.playSong(s, lastSegment) },
            onNext = { plan.nextItemStart(segIndex)?.let { player.jumpTo(it) } },
            hasNext = plan.nextItemStart(segIndex) != null,
            onRestart = { lastSegment = 0; if (playing) player.playSong(s) },
        )
    }

    when (form) {
        FormFactor.PhoneLandscape -> Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                header(Modifier.weight(1f), true)
            }
            timeline(8.dp)
            Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (seg.isCountIn) sectionLabel else "$sectionLabel · ${seg.name.uppercase()}" +
                            (if (seg.repeats > 1) " · ${seg.repeat + 1}/${seg.repeats}" else ""),
                        color = Brand.TextMuted, letterSpacing = 2.sp, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                    )
                    counter(104.sp)
                    BeatDots(meter.accents, pos?.beat, dotSize = 18.dp)
                }
                Column(Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    chips()
                    upNext(Modifier.fillMaxWidth())
                    controls(76.dp, Arrangement.SpaceBetween)
                }
            }
        }

        FormFactor.TabletWide -> Row(Modifier.fillMaxSize()) {
            // Der ganze Ablauf, antippen springt zu einem Teil.
            Column(Modifier.width(300.dp).fillMaxHeight().background(Brand.Surface.copy(alpha = 0.5f)).padding(12.dp)) {
                header(Modifier.fillMaxWidth(), false)
                Text(
                    stringResource(R.string.arrangement_jump).uppercase(), color = Brand.TextMuted,
                    style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(s.arrangement) { i, item ->
                        val part = s.part(item.partId) ?: return@itemsIndexed
                        val current = !seg.isCountIn && i == seg.itemIndex
                        val progress = if (current) (seg.repeat * seg.bars + bar).toFloat() / (seg.bars * seg.repeats) else 0f
                        ArrangementJumpRow(
                            name = part.name, repeats = item.repeats, color = s.colorOf(part.id),
                            info = "${pluralStringResource(R.plurals.bars, part.bars, part.bars)} · " +
                                part.meters.map { it.sig }.distinct().joinToString(" · ") + " · ${part.bpm}",
                            current = current, done = !seg.isCountIn && i < seg.itemIndex, progress = progress,
                        ) { plan.segments.indexOfFirst { it.itemIndex == i }.takeIf { it >= 0 }?.let(::startAt) }
                    }
                }
            }
            VerticalDivider(color = Brand.SurfaceHigh)
            Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 32.dp, vertical = 24.dp)) {
                timeline(12.dp)
                Text(time, color = Brand.TextMuted, modifier = Modifier.align(Alignment.End).padding(top = 6.dp))
                Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(sectionLabel, color = Brand.TextMuted, letterSpacing = 3.sp, style = MaterialTheme.typography.titleSmall)
                        Text(if (seg.isCountIn) "" else seg.name, style = MaterialTheme.typography.displaySmall)
                        if (seg.repeats > 1) Text(stringResource(R.string.repetition_x_of_y, seg.repeat + 1, seg.repeats), color = Brand.Green)
                        counter(200.sp)
                        BeatDots(meter.accents, pos?.beat, dotSize = 30.dp)
                        chips()
                    }
                    Column(Modifier.width(280.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        nextMeter?.let { m ->
                            Surface(shape = RoundedCornerShape(16.dp), color = Brand.Surface, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(stringResource(R.string.next_bar), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                                    Text(m.sig.toString(), style = MaterialTheme.typography.headlineMedium)
                                }
                            }
                        }
                        upNext(Modifier.fillMaxWidth())
                    }
                }
                controls(108.dp, Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally))
            }
        }

        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.fillMaxHeight().widthIn(max = 640.dp).padding(horizontal = 20.dp, vertical = 12.dp)) {
                header(Modifier.fillMaxWidth(), true)
                Spacer(Modifier.height(8.dp))
                timeline(10.dp)

                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(sectionLabel, color = Brand.TextMuted, letterSpacing = 2.sp, style = MaterialTheme.typography.labelLarge)
                    Text(if (seg.isCountIn) "" else seg.name, style = MaterialTheme.typography.headlineMedium)
                    if (seg.repeats > 1) {
                        Text(stringResource(R.string.repetition_x_of_y, seg.repeat + 1, seg.repeats), color = Brand.Green)
                    }
                    Spacer(Modifier.height(8.dp))
                    counter(BigNumber.fontSize)
                    Text(stringResource(R.string.bar), color = Brand.TextMuted)
                    Spacer(Modifier.height(20.dp))
                    BeatDots(meter.accents, pos?.beat)
                    Spacer(Modifier.height(20.dp))
                    chips()
                }

                if (next != null) {
                    upNext(Modifier.fillMaxWidth())
                    Spacer(Modifier.height(16.dp))
                }
                Box(Modifier.padding(bottom = 8.dp)) { controls(88.dp, Arrangement.SpaceBetween) }
            }
        }
    }
}

@Composable
private fun NextCard(n: Segment, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = Brand.Surface, modifier = modifier) {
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
}

@Composable
private fun Transport(
    playing: Boolean, loop: Boolean, playSize: Dp, arrangement: Arrangement.Horizontal,
    onLoop: (Boolean) -> Unit, onPrevious: () -> Unit, onPlay: () -> Unit, onNext: () -> Unit, hasNext: Boolean, onRestart: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = arrangement, verticalAlignment = Alignment.CenterVertically) {
        FilledIconToggleButton(
            checked = loop,
            onCheckedChange = onLoop,
            enabled = playing,
            colors = IconButtonDefaults.filledIconToggleButtonColors(checkedContainerColor = Brand.GreenContainer, checkedContentColor = Brand.Green),
            modifier = Modifier.size(52.dp),
        ) { Icon(Icons.Filled.Repeat, stringResource(R.string.loop_section)) }
        IconButton(onClick = onPrevious, enabled = playing, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Filled.SkipPrevious, stringResource(R.string.previous_section), Modifier.size(32.dp))
        }
        Button(
            onClick = onPlay,
            shape = CircleShape,
            modifier = Modifier.size(playSize),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.OnGreen),
        ) {
            Icon(
                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                stringResource(if (playing) R.string.stop else R.string.start),
                Modifier.size(playSize * 0.45f),
            )
        }
        IconButton(onClick = onNext, enabled = playing && hasNext, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Filled.SkipNext, stringResource(R.string.next_section), Modifier.size(32.dp))
        }
        IconButton(onClick = onRestart, modifier = Modifier.size(52.dp)) { Icon(Icons.Filled.Replay, stringResource(R.string.from_start)) }
    }
}

/** Eintrag in der Ablauf-Spalte der Bühnenansicht. */
@Composable
private fun ArrangementJumpRow(
    name: String, repeats: Int, color: Color, info: String, current: Boolean, done: Boolean, progress: Float, onClick: () -> Unit,
) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(12.dp),
        color = if (current) Brand.SurfaceHigh else Color.Transparent,
        border = if (current) BorderStroke(1.5.dp, Brand.Green) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.height(IntrinsicSize.Min).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(5.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(if (done) color.copy(alpha = 0.4f) else color))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name + if (repeats > 1) " ×$repeats" else "",
                    style = MaterialTheme.typography.titleSmall, color = if (done) Brand.TextMuted else Brand.Text, maxLines = 1,
                )
                Text(info, color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                if (current) {
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Brand.SurfaceHighest)) {
                        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(Brand.Green))
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String) {
    Surface(shape = RoundedCornerShape(50), color = Brand.Surface) {
        Text(text, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.titleSmall)
    }
}
