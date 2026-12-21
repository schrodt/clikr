package app.clikr.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
/**
 * Song-Editor. [embedded]: als rechte Spalte neben der Song-Liste (Tablet quer), ohne Zurück-Pfeil.
 * Ab 720 dp Breite stehen Ablauf und Teile nebeneinander, „Teil bearbeiten“ öffnet als Panel daneben.
 */
fun SongEditorScreen(songId: Long, onBack: () -> Unit, onPlay: (Long) -> Unit, embedded: Boolean = false) {
    val c = LocalContainer.current
    var song by remember { mutableStateOf<Song?>(null) }
    var editingPart by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(EditorTab.Arrangement) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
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

    /** Neuen Teil anlegen, auf Wunsch gleich ans Ende des Ablaufs, und zum Bearbeiten öffnen. */
    fun newPart(toArrangement: Boolean) {
        val name = PART_NAME_SUGGESTIONS.firstOrNull { n -> s.parts.none { it.name == n } } ?: numberedPart
        val part = Part(name = name, bpm = s.parts.lastOrNull()?.bpm ?: 120)
        update {
            val withPart = it.withPart(part)
            if (toArrangement) withPart.copy(arrangement = withPart.arrangement + ArrangementItem(part.id)) else withPart
        }
        editingPart = part.id
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
    val twoColumns = maxWidth >= 720.dp
    // Quer am Handy ist wenig Höhe: „Abspielen“ wandert nach oben in die Titelzeile.
    val lowHeight = maxHeight < 480.dp
    val canPlay = s.validArrangement().isNotEmpty()
    fun play() { scope.launch { c.songs.save(s); onPlay(s.id) } }

    Scaffold(
        topBar = {
            EditorTopBar(
                name = s.name,
                onName = { n -> update { it.copy(name = n) } },
                onBack = if (embedded) null else onBack,
                onDuplicate = { scope.launch { c.songs.save(s); c.songs.duplicate(s, copyName); onBack() } },
                onDelete = { confirmDelete = true },
                onPlay = if (lowHeight && canPlay) ({ play() }) else null,
            )
        },
        bottomBar = {
            if (!lowHeight) Row(
                Modifier.fillMaxWidth().background(Brand.Surface.copy(alpha = 0.6f)).padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Button(
                    onClick = { play() },
                    enabled = canPlay,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.OnGreen),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.play_song), fontWeight = FontWeight.SemiBold)
                }
            }
        },
    ) { padding ->
        if (twoColumns) {
            Column(Modifier.padding(padding).padding(horizontal = 20.dp)) {
                Summary(s, compact = lowHeight) { n -> update { it.copy(countInBars = n) } }
                Spacer(Modifier.height(if (lowHeight) 4.dp else 12.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    LazyColumn(
                        Modifier.weight(1.2f).fillMaxHeight(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item { ColumnHeader(stringResource(R.string.tab_arrangement, s.arrangement.size), stringResource(R.string.arrangement_hint_short)) }
                        if (s.arrangement.isEmpty()) item {
                            Text(stringResource(R.string.arrangement_empty), color = Brand.TextMuted, modifier = Modifier.padding(vertical = 12.dp))
                        }
                        item {
                            ArrangementList(
                                song = s, update = ::update, onEdit = { editingPart = it }, onMenu = { menuFor = it },
                                highlightPart = editingPart,
                            )
                        }
                        item {
                            DashedButton("+ " + stringResource(R.string.add_to_arrangement)) {
                                if (s.parts.isEmpty()) newPart(true) else adding = true
                            }
                        }
                    }
                    val editing = editingPart?.let { s.part(it) }
                    if (editing != null) {
                        PartEditorPanel(
                            part = editing,
                            uses = s.usesOf(editing.id),
                            onChange = { p -> update { it.withPart(p) } },
                            onDelete = { update { it.withoutPart(editing.id) }; editingPart = null },
                            onDismiss = { editingPart = null },
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(bottom = 16.dp),
                        )
                    } else {
                        LazyColumn(
                            Modifier.weight(1f).fillMaxHeight(),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item { ColumnHeader(stringResource(R.string.tab_parts, s.parts.size), null) }
                            items(s.parts, key = { it.id }) { part -> PartRow(s, part) { editingPart = part.id } }
                            item { DashedButton(stringResource(R.string.new_part)) { newPart(false) } }
                        }
                    }
                }
            }
        } else {
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { Summary(s) { n -> update { it.copy(countInBars = n) } } }
            item { EditorTabs(tab, s, Modifier.padding(top = 8.dp)) { tab = it } }
            when (tab) {
                EditorTab.Arrangement -> {
                    item {
                        Text(stringResource(R.string.arrangement_hint), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    if (s.arrangement.isEmpty()) item {
                        Text(stringResource(R.string.arrangement_empty), color = Brand.TextMuted, modifier = Modifier.padding(vertical = 12.dp))
                    }
                    item {
                        ArrangementList(song = s, update = ::update, onEdit = { editingPart = it }, onMenu = { menuFor = it })
                    }
                    item {
                        DashedButton("+ " + stringResource(R.string.add_to_arrangement)) {
                            if (s.parts.isEmpty()) newPart(true) else adding = true
                        }
                    }
                }
                EditorTab.Parts -> {
                    items(s.parts, key = { it.id }) { part -> PartRow(s, part) { editingPart = part.id } }
                    item { DashedButton(stringResource(R.string.new_part)) { newPart(false) } }
                }
            }
        }
        }
    }

    if (!twoColumns) editingPart?.let { id ->
        val part = s.part(id)
        if (part == null) editingPart = null else PartEditorSheet(
            part = part,
            uses = s.usesOf(id),
            onChange = { p -> update { it.withPart(p) } },
            onDelete = { update { it.withoutPart(id) }; editingPart = null },
            onDismiss = { editingPart = null },
        )
    }

    menuFor?.let { id ->
        val index = s.arrangement.indexOfFirst { it.id == id }
        val item = s.arrangement.getOrNull(index)
        val part = item?.let { s.part(it.partId) }
        if (item == null || part == null) menuFor = null else EntryMenuSheet(
            song = s, index = index, item = item, part = part,
            setItems = { change -> update { it.copy(arrangement = it.arrangement.toMutableList().also(change)) } },
            onEdit = { menuFor = null; editingPart = part.id },
            onDismiss = { menuFor = null },
        )
    }

    if (adding) AddPartSheet(
        song = s,
        onPick = { partId -> update { it.copy(arrangement = it.arrangement + ArrangementItem(partId)) }; adding = false },
        onNew = { adding = false; newPart(true) },
        onDismiss = { adding = false },
    )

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
}

@Composable
private fun EditorTopBar(
    name: String, onName: (String) -> Unit, onBack: (() -> Unit)?, onDuplicate: () -> Unit, onDelete: () -> Unit,
    onPlay: (() -> Unit)? = null,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = if (onBack == null) 20.dp else 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        BasicTextField(
            value = name,
            onValueChange = onName,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(color = Brand.Text),
            cursorBrush = SolidColor(Brand.Green),
            modifier = Modifier.weight(1f),
        )
        if (onPlay != null) {
            Button(
                onClick = onPlay, shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Green, contentColor = Brand.OnGreen),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.play_song), fontWeight = FontWeight.SemiBold)
            }
        }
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
private fun Summary(song: Song, compact: Boolean = false, onCountIn: (Int) -> Unit) {
    val plan = remember(song) { SongPlan(song) }
    // compact: quer am Handy, damit vom Ablauf möglichst viel zu sehen ist.
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                pluralStringResource(R.plurals.bars, song.totalBars(), song.totalBars()) + " · " +
                    stringResource(R.string.approx_duration, formatDuration(plan.durationSeconds())),
                color = Brand.TextMuted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = { onCountIn((song.countInBars + 1) % 3) }, border = BorderStroke(1.dp, Brand.Outline),
                modifier = if (compact) Modifier.height(36.dp) else Modifier,
            ) {
                Text(
                    if (song.countInBars == 0) stringResource(R.string.count_in_none)
                    else stringResource(R.string.count_in, pluralStringResource(R.plurals.bars, song.countInBars, song.countInBars)),
                    color = Brand.Text,
                )
            }
        }
        ArrangementBar(song, Modifier.fillMaxWidth().height(if (compact) 8.dp else 12.dp))
    }
}

private enum class EditorTab { Arrangement, Parts }

/** Überschrift einer Spalte, wenn Ablauf und Teile nebeneinander stehen. */
@Composable
private fun ColumnHeader(title: String, hint: String?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (hint != null) Text(hint, color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
    }
}

/** Umschalter zwischen Ablauf und Teilen, mit der Anzahl der Einträge. */
@Composable
private fun EditorTabs(tab: EditorTab, song: Song, modifier: Modifier = Modifier, onTab: (EditorTab) -> Unit) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Surface).padding(4.dp)
            .selectableGroup(),
    ) {
        listOf(
            EditorTab.Arrangement to stringResource(R.string.tab_arrangement, song.arrangement.size),
            EditorTab.Parts to stringResource(R.string.tab_parts, song.parts.size),
        ).forEach { (t, label) ->
            val selected = t == tab
            Box(
                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (selected) Brand.Green else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onTab(t) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, color = if (selected) Brand.OnGreen else Brand.TextMuted,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

/** Ablauf als Liste; Einträge lassen sich gedrückt halten und verschieben. */
@Composable
private fun ArrangementList(
    song: Song, update: ((Song) -> Song) -> Unit, onEdit: (String) -> Unit, onMenu: (String) -> Unit,
    highlightPart: String? = null,
) {
    val reorder = rememberReorderState(song.arrangement.map { it.id }) { from, to ->
        update { it.withArrangementMoved(from, to) }
    }
    ReorderHaptics(reorder)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        song.arrangement.forEachIndexed { index, item ->
            val part = song.part(item.partId) ?: return@forEachIndexed
            key(item.id) {
                ArrangementRow(
                    song, index, item, part,
                    dragging = reorder.dragging == item.id,
                    selected = part.id == highlightPart,
                    onClick = { onEdit(part.id) },
                    onMenu = { onMenu(item.id) },
                    modifier = Modifier.reorderable(reorder, item.id),
                )
            }
        }
    }
}

@Composable
private fun ArrangementRow(
    song: Song, index: Int, item: ArrangementItem, part: Part,
    dragging: Boolean, onClick: () -> Unit, onMenu: () -> Unit, modifier: Modifier, selected: Boolean = false,
) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(14.dp),
        color = if (dragging) Brand.SurfaceHighest else if (selected) Brand.SurfaceHigh else Brand.Surface,
        border = if (dragging || selected) BorderStroke(1.5.dp, Brand.Green) else null,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(song.colorOf(part.id)))
            Text(
                "${index + 1}", color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center, modifier = Modifier.width(32.dp),
            )
            Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        part.name, style = MaterialTheme.typography.titleMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.repeats > 1) {
                        Spacer(Modifier.width(8.dp))
                        RepeatBadge(item.repeats)
                    }
                }
                Text(
                    partInfo(part), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onMenu) {
                Icon(Icons.Filled.MoreVert, stringResource(R.string.entry_options, part.name), tint = Brand.TextMuted)
            }
        }
    }
}

@Composable
private fun RepeatBadge(repeats: Int) {
    Text(
        "×$repeats", color = Brand.OnGreen, fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Brand.Green).padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

/** „8 Takte · 6/8 · 5/8 · 132 BPM“ */
@Composable
private fun partInfo(part: Part): String =
    pluralStringResource(R.plurals.bars, part.bars, part.bars) + " · " +
        part.meters.map { it.sig }.distinct().joinToString(" · ") + " · " +
        (if (part.targetBpm != null) "${part.bpm} → ${part.targetBpm} BPM" else "${part.bpm} BPM")

/** Teil in der Liste der Teile: gleiche Zeile wie im Ablauf, rechts wie oft er im Ablauf vorkommt. */
@Composable
private fun PartRow(song: Song, part: Part, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = Brand.Surface, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(song.colorOf(part.id)))
            Column(Modifier.weight(1f).padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 8.dp)) {
                Text(part.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    partInfo(part), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (part.hasMeterChanges) {
                    Text(
                        stringResource(R.string.meter_sequence_short, part.meterLabel()),
                        color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val uses = song.usesOf(part.id)
            Text(
                if (uses > 0) stringResource(R.string.uses_in_arrangement, uses) else stringResource(R.string.not_in_arrangement),
                color = if (uses > 0) Brand.OnGreenContainer else Brand.TextMuted,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(end = 14.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (uses > 0) Brand.GreenContainer else Brand.SurfaceHigh)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun DashedButton(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(14.dp), color = Color.Transparent,
        border = BorderStroke(1.5.dp, Brand.Outline), modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    ) {
        Row(Modifier.height(52.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Brand.Green, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Menü zu einem Eintrag im Ablauf: wiederholen, nochmal einfügen, bearbeiten, entfernen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryMenuSheet(
    song: Song, index: Int, item: ArrangementItem, part: Part,
    setItems: ((MutableList<ArrangementItem>) -> Unit) -> Unit,
    onEdit: () -> Unit, onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Brand.Surface,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Row(Modifier.padding(horizontal = 8.dp).padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(song.colorOf(part.id)))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(part.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.entry_position, index + 1, song.arrangement.size) + " · " + partInfo(part),
                        color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.repeat), modifier = Modifier.weight(1f))
                Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(Brand.SurfaceHigh),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { setItems { it[index] = item.copy(repeats = item.repeats - 1) } },
                        enabled = item.repeats > 1,
                    ) { Icon(Icons.Filled.Remove, stringResource(R.string.repeat_less)) }
                    Text(
                        "×${item.repeats}", color = Brand.Green, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, modifier = Modifier.width(40.dp),
                    )
                    IconButton(
                        onClick = { setItems { it[index] = item.copy(repeats = item.repeats + 1) } },
                        enabled = item.repeats < MAX_REPEATS,
                    ) { Icon(Icons.Filled.Add, stringResource(R.string.repeat_more)) }
                }
            }
            MenuAction(Icons.Filled.ContentCopy, stringResource(R.string.insert_again)) {
                setItems { it.add(index + 1, ArrangementItem(item.partId)) }
                onDismiss()
            }
            MenuAction(Icons.Filled.Edit, stringResource(R.string.edit_part), onClick = onEdit)
            MenuAction(Icons.Filled.Delete, stringResource(R.string.remove_from_arrangement), color = MaterialTheme.colorScheme.error) {
                setItems { it.removeAt(index) }
                onDismiss()
            }
        }
    }
}

private const val MAX_REPEATS = 99

@Composable
private fun MenuAction(icon: ImageVector, label: String, color: Color = Brand.Text, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Spacer(Modifier.width(16.dp))
        Text(label, color = color)
    }
}

/** Vorhandenen Teil an den Ablauf anhängen oder einen neuen anlegen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPartSheet(song: Song, onPick: (String) -> Unit, onNew: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Brand.Surface,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(R.string.add_part_title), style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 8.dp).padding(bottom = 6.dp),
            )
            song.parts.forEach { part ->
                Surface(
                    onClick = { onPick(part.id) }, shape = RoundedCornerShape(12.dp), color = Brand.SurfaceHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(5.dp).fillMaxHeight().background(song.colorOf(part.id)))
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(part.name, style = MaterialTheme.typography.titleMedium)
                            Text(partInfo(part), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Brand.Green, modifier = Modifier.padding(end = 14.dp))
                    }
                }
            }
            DashedButton("+ " + stringResource(R.string.create_new_part), onNew)
        }
    }
}
