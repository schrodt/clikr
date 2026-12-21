package app.clikr.ui

import androidx.compose.foundation.BorderStroke
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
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
import androidx.compose.runtime.ReadOnlyComposable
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

/** Farbe eines Teils in Zeitleisten (siehe [ClikrPalette.parts]). */
@Composable
@ReadOnlyComposable
fun Song.colorOf(partId: String?): Color {
    val p = LocalPalette.current
    val i = parts.indexOfFirst { it.id == partId }
    return if (i < 0) p.surfaceHighest else p.parts[i % p.parts.size]
}

@Composable
fun SongsScreen(onOpen: (Long) -> Unit, modifier: Modifier = Modifier, selected: Long? = null) {
    val c = LocalContainer.current
    val songs by remember { c.songs.observeAll() }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val newName = stringResource(R.string.new_song_name)
    val firstPart = stringResource(R.string.default_part_name)
    // Auswahl für den Export; null = normale Liste.
    var selection by remember { mutableStateOf<Set<Long>?>(null) }
    val export = rememberSongExport(onDone = { selection = null })
    val pickImport = rememberImportPicker()
    val chosen = songs.filter { selection?.contains(it.id) == true }

    BackHandler(enabled = selection != null) { selection = null }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            // Auf breiten Bildschirmen nicht über die ganze Breite ziehen.
            Modifier.align(Alignment.TopCenter).widthIn(max = 720.dp).fillMaxHeight(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                val sel = selection
                if (sel == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.tab_songs), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                        SongsMenu(
                            canExport = songs.isNotEmpty(),
                            onExport = { selection = songs.map { it.id }.toSet() },
                            onImport = pickImport,
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selection = null }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.export_close))
                        }
                        Text(
                            pluralStringResource(R.plurals.export_selected, sel.size, sel.size),
                            style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                        )
                        val all = sel.size == songs.size
                        TextButton(onClick = { selection = if (all) emptySet() else songs.map { it.id }.toSet() }) {
                            Text(stringResource(if (all) R.string.export_select_none else R.string.export_select_all))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (songs.isEmpty()) {
                item { Text(stringResource(R.string.songs_empty), color = Brand.TextMuted) }
            }
            items(songs, key = { it.id }) { song ->
                val sel = selection
                if (sel == null) {
                    SongCard(song, selected = song.id == selected) { onOpen(song.id) }
                } else {
                    SongCard(song, checked = song.id in sel) {
                        selection = if (song.id in sel) sel - song.id else sel + song.id
                    }
                }
            }
            if (selection == null) item(key = "support_hint") { SupportHintCard() }
        }
        if (selection == null) {
            ExtendedFloatingActionButton(
                onClick = { scope.launch { onOpen(c.songs.create(newName, firstPart)) } },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.new_song)) },
                containerColor = Brand.Green,
                contentColor = Brand.OnGreen,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            )
        } else {
            Row(
                Modifier.align(Alignment.BottomCenter).widthIn(max = 720.dp).fillMaxWidth()
                    .background(Brand.Ink).padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { export.share(chosen) }, enabled = chosen.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.export_share), maxLines = 1)
                }
                Button(
                    onClick = { export.save(chosen) }, enabled = chosen.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.OnGreen),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.export_save), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SongsMenu(canExport: Boolean, onExport: () -> Unit, onImport: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.songs_menu))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export_songs)) },
                leadingIcon = { Icon(Icons.Filled.Upload, contentDescription = null) },
                enabled = canExport,
                onClick = { open = false; onExport() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.import_songs)) },
                leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null) },
                onClick = { open = false; onImport() },
            )
        }
    }
}

@Composable
private fun SongCard(song: Song, selected: Boolean = false, checked: Boolean? = null, onClick: () -> Unit) {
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
        modifier = Modifier.fillMaxWidth().semantics {
            if (checked != null) { role = Role.Checkbox; toggleableState = ToggleableState(checked) } else this.selected = selected
        },
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (checked != null) {
                    Checkbox(
                        checked = checked, onCheckedChange = null,
                        colors = CheckboxDefaults.colors(checkedColor = Brand.Green, checkmarkColor = Brand.OnGreen),
                        modifier = Modifier.padding(end = 12.dp),
                    )
                }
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
                i < highlight -> LocalPalette.current.done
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
