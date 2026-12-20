package app.clikr.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.clikr.R
import app.clikr.domain.Song
import app.clikr.domain.SongPlan
import kotlinx.coroutines.launch

/** Farben, mit denen Teile in Zeitleisten unterschieden werden (verschieden hell, nicht nur Farbton). */
val PartColors = listOf(
    Color(0xFF8E8E8E), Color(0xFFC4C4C4), Brand.Green, Brand.GreenMedium, Color(0xFF5A5A5A), Color(0xFFE4FFD1),
)

fun Song.colorOf(partId: String?): Color {
    val i = parts.indexOfFirst { it.id == partId }
    return if (i < 0) Brand.SurfaceHighest else PartColors[i % PartColors.size]
}

@Composable
fun SongsScreen(onOpen: (Long) -> Unit, modifier: Modifier = Modifier, selected: Long? = null) {
    val c = LocalContainer.current
    val songs by remember { c.songs.observeAll() }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val newName = stringResource(R.string.new_song_name)
    val firstPart = stringResource(R.string.default_part_name)

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            // Auf breiten Bildschirmen nicht über die ganze Breite ziehen.
            Modifier.align(Alignment.TopCenter).widthIn(max = 720.dp).fillMaxHeight(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(stringResource(R.string.tab_songs), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
            }
            if (songs.isEmpty()) {
                item { Text(stringResource(R.string.songs_empty), color = Brand.TextMuted) }
            }
            items(songs, key = { it.id }) { song -> SongCard(song, selected = song.id == selected) { onOpen(song.id) } }
            item(key = "support_hint") { SupportHintCard() }
        }
        ExtendedFloatingActionButton(
            onClick = { scope.launch { onOpen(c.songs.create(newName, firstPart)) } },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.new_song)) },
            containerColor = Brand.Green,
            contentColor = Brand.Ink,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }
}

@Composable
private fun SongCard(song: Song, selected: Boolean = false, onClick: () -> Unit) {
    val plan = remember(song) { SongPlan(song) }
    val bpms = song.validArrangement().flatMap { (_, p) -> listOfNotNull(p.bpm, p.targetBpm) }
    val bpmText = when {
        bpms.isEmpty() -> ""
        bpms.min() == bpms.max() -> "${bpms.min()} BPM"
        else -> "${bpms.min()}–${bpms.max()} BPM"
    }
    Surface(
        onClick = onClick, shape = RoundedCornerShape(16.dp),
        color = if (selected) Brand.SurfaceHigh else Brand.Surface,
        border = if (selected) BorderStroke(1.5.dp, Brand.Green) else null,
        modifier = Modifier.fillMaxWidth().semantics { this.selected = selected },
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(song.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1)
                Text(bpmText, color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
            }
            ArrangementBar(song, Modifier.fillMaxWidth().height(6.dp))
            val sigs = song.validArrangement().flatMap { it.second.meters }.map { it.sig.toString() }.distinct().joinToString(" · ")
            Text(
                pluralStringResource(R.plurals.parts, song.parts.size, song.parts.size) + " · " +
                    pluralStringResource(R.plurals.sections, song.arrangement.size, song.arrangement.size) +
                    (if (sigs.isNotEmpty()) " · $sigs" else "") + " · " + formatDuration(plan.durationSeconds()),
                color = Brand.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** Zeitleiste des Ablaufs: ein Balken je Eintrag, Breite nach Takten. */
@Composable
fun ArrangementBar(song: Song, modifier: Modifier = Modifier, highlight: Int? = null) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        song.arrangement.forEachIndexed { i, item ->
            val part = song.part(item.partId) ?: return@forEachIndexed
            val color = when {
                highlight == null -> song.colorOf(part.id)
                i < highlight -> Color(0xFF5A5A5A)
                i == highlight -> Brand.Green
                else -> Brand.SurfaceHighest
            }
            Box(
                Modifier.weight((part.bars * item.repeats).toFloat().coerceAtLeast(1f)).fillMaxSize()
                    .clip(RoundedCornerShape(3.dp)).background(color)
            )
        }
    }
}
