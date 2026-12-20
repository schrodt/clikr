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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.clikr.R
import app.clikr.domain.ArrangementItem
import app.clikr.domain.PART_NAME_SUGGESTIONS
import app.clikr.domain.Part
import app.clikr.domain.Song
import app.clikr.domain.SongPlan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SongEditorScreen(songId: Long, onBack: () -> Unit, onPlay: (Long) -> Unit) {
    val c = LocalContainer.current
    var song by remember { mutableStateOf<Song?>(null) }
    var editingPart by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(songId) { song = c.songs.get(songId) }

    // Automatisch speichern: kurz nach der letzten Änderung und beim Verlassen.
    LaunchedEffect(song) {
        val s = song ?: return@LaunchedEffect
        delay(500)
        c.songs.save(s)
    }
    val latest by rememberUpdatedState(song)
    DisposableEffect(Unit) {
        onDispose { latest?.let { s -> c.scope.launch { c.songs.save(s) } } }
    }

    val s = song ?: return
    fun update(change: (Song) -> Song) { song = change(s) }
    val copyName = stringResource(R.string.copy_of, s.name)
    val numberedPart = stringResource(R.string.part_n, s.parts.size + 1)

    Scaffold(
        topBar = {
            EditorTopBar(
                name = s.name,
                onName = { n -> update { it.copy(name = n) } },
                onBack = onBack,
                onDuplicate = { scope.launch { c.songs.save(s); c.songs.duplicate(s, copyName); onBack() } },
                onDelete = { confirmDelete = true },
            )
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().background(Brand.Surface.copy(alpha = 0.6f)).padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Button(
                    onClick = { scope.launch { c.songs.save(s); onPlay(s.id) } },
                    enabled = s.validArrangement().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.Ink),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.play_song), fontWeight = FontWeight.SemiBold)
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { Summary(s) { n -> update { it.copy(countInBars = n) } } }
            item { ArrangementSection(s, ::update) }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.parts), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        val name = PART_NAME_SUGGESTIONS.firstOrNull { n -> s.parts.none { it.name == n } } ?: numberedPart
                        val last = s.parts.lastOrNull()
                        val part = Part(name = name, bpm = last?.bpm ?: 120)
                        update { it.withPart(part).copy(arrangement = it.arrangement + ArrangementItem(part.id)) }
                        editingPart = part.id
                    }) { Text(stringResource(R.string.new_part), color = Brand.Green) }
                }
            }
            items(s.parts, key = { it.id }) { part -> PartCard(s, part) { editingPart = part.id } }
        }
    }

    editingPart?.let { id ->
        val part = s.part(id)
        if (part == null) editingPart = null else PartEditorSheet(
            part = part,
            uses = s.usesOf(id),
            onChange = { p -> update { it.withPart(p) } },
            onDelete = { update { it.withoutPart(id) }; editingPart = null },
            onDismiss = { editingPart = null },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_song_title)) },
            text = { Text(stringResource(R.string.delete_song_text, s.name)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    song = null
                    scope.launch { c.songs.delete(s.id) }
                    onBack()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun EditorTopBar(name: String, onName: (String) -> Unit, onBack: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        BasicTextField(
            value = name,
            onValueChange = onName,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(color = Brand.Text),
            cursorBrush = SolidColor(Brand.Green),
            modifier = Modifier.weight(1f),
        )
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more_options)) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.duplicate)) }, onClick = { menu = false; onDuplicate() })
                DropdownMenuItem(text = { Text(stringResource(R.string.delete)) }, onClick = { menu = false; onDelete() })
            }
        }
    }
}

@Composable
private fun Summary(song: Song, onCountIn: (Int) -> Unit) {
    val plan = remember(song) { SongPlan(song) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                pluralStringResource(R.plurals.bars, song.totalBars(), song.totalBars()) + " · " +
                    stringResource(R.string.approx_duration, formatDuration(plan.durationSeconds())),
                color = Brand.TextMuted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = { onCountIn((song.countInBars + 1) % 3) }, border = BorderStroke(1.dp, Brand.Outline)) {
                Text(
                    if (song.countInBars == 0) stringResource(R.string.count_in_none)
                    else stringResource(R.string.count_in, pluralStringResource(R.plurals.bars, song.countInBars, song.countInBars)),
                    color = Brand.Text,
                )
            }
        }
        ArrangementBar(song, Modifier.fillMaxWidth().height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArrangementSection(song: Song, update: ((Song) -> Song) -> Unit) {
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.arrangement), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.arrangement_hint), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
        val reorder = rememberReorderState(song.arrangement.map { it.id }) { from, to ->
            update { it.withArrangementMoved(from, to) }
        }
        ReorderHaptics(reorder)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            song.arrangement.forEachIndexed { index, item ->
                val part = song.part(item.partId) ?: return@forEachIndexed
                key(item.id) {
                    ArrangementChip(song, index, item, part, update, Modifier.reorderable(reorder, item.id), reorder.dragging == item.id)
                }
            }
            AddToArrangement(song, update)
        }
    }
}

@Composable
private fun ArrangementChip(
    song: Song, index: Int, item: ArrangementItem, part: Part, update: ((Song) -> Song) -> Unit,
    modifier: Modifier, dragging: Boolean,
) {
    var menu by remember { mutableStateOf(false) }
    fun setItems(change: (MutableList<ArrangementItem>) -> Unit) =
        update { s -> s.copy(arrangement = s.arrangement.toMutableList().also(change)) }
    Box(modifier) {
        Surface(
            onClick = { menu = true }, shape = RoundedCornerShape(12.dp),
            color = if (dragging) Brand.SurfaceHighest else Brand.Surface,
            border = if (dragging) BorderStroke(1.5.dp, Brand.Green) else null,
        ) {
            Row(Modifier.height(40.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(song.colorOf(part.id)))
                Spacer(Modifier.width(8.dp))
                Text(part.name)
                if (item.repeats > 1) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "×${item.repeats}", color = Brand.Ink, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Brand.Green).padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.repeat_more, item.repeats + 1)) },
                onClick = { setItems { it[index] = item.copy(repeats = item.repeats + 1) } },
            )
            if (item.repeats > 1) DropdownMenuItem(
                text = { Text(stringResource(R.string.repeat_less, item.repeats - 1)) },
                onClick = { setItems { it[index] = item.copy(repeats = item.repeats - 1) } },
            )
            if (index > 0) DropdownMenuItem(
                text = { Text(stringResource(R.string.move_left)) },
                onClick = { setItems { it.add(index - 1, it.removeAt(index)) }; menu = false },
            )
            if (index < song.arrangement.lastIndex) DropdownMenuItem(
                text = { Text(stringResource(R.string.move_right)) },
                onClick = { setItems { it.add(index + 1, it.removeAt(index)) }; menu = false },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.remove_from_arrangement)) },
                onClick = { setItems { it.removeAt(index) }; menu = false },
            )
        }
    }
}

@Composable
private fun AddToArrangement(song: Song, update: ((Song) -> Song) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { menu = true }, shape = RoundedCornerShape(12.dp), color = Brand.Ink,
            border = BorderStroke(1.5.dp, Brand.Outline), enabled = song.parts.isNotEmpty(),
        ) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, stringResource(R.string.add_to_arrangement))
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            song.parts.forEach { part ->
                DropdownMenuItem(
                    text = { Text(part.name) },
                    leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(song.colorOf(part.id))) },
                    onClick = {
                        update { it.copy(arrangement = it.arrangement + ArrangementItem(part.id)) }
                        menu = false
                    },
                )
            }
        }
    }
}

@Composable
private fun PartCard(song: Song, part: Part, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = Brand.Surface, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(song.colorOf(part.id)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(part.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    pluralStringResource(R.plurals.bars, part.bars, part.bars) + " · " +
                        stringResource(R.string.uses_in_arrangement, song.usesOf(part.id)),
                    color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall,
                )
                if (part.hasMeterChanges) {
                    Text(
                        stringResource(R.string.meter_sequence_short, part.meterLabel()),
                        color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(part.meters.map { it.sig }.distinct().joinToString(" · "), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (part.targetBpm != null) "${part.bpm} → ${part.targetBpm} BPM" else "${part.bpm} BPM",
                    color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
