package app.clikr.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.clikr.BuildConfig
import app.clikr.R
import app.clikr.data.ImportException
import app.clikr.data.SongExchange
import app.clikr.domain.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** Songs als Datei speichern oder mit einer anderen App teilen. */
class SongExport internal constructor(
    val save: (List<Song>) -> Unit,
    val share: (List<Song>) -> Unit,
)

@Composable
fun rememberSongExport(onDone: () -> Unit = {}): SongExport {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<List<Song>>(emptyList()) }
    val saved = stringResource(R.string.export_saved)
    val failed = stringResource(R.string.export_failed)
    val chooserTitle = stringResource(R.string.export_share_title)

    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME)) { uri ->
        val songs = pending
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")!!.use {
                        it.write(SongExchange.encode(songs, BuildConfig.VERSION_NAME).toByteArray())
                    }
                }.isSuccess
            }
            Toast.makeText(context, if (ok) saved else failed, Toast.LENGTH_SHORT).show()
            if (ok) onDone()
        }
    }
    return remember(context) {
        SongExport(
            save = { songs ->
                pending = songs
                create.launch(SongExchange.fileName(songs, LocalDate.now().toString()))
            },
            share = { songs ->
                scope.launch {
                    val uri = withContext(Dispatchers.IO) { runCatching { writeShareFile(context, songs) }.getOrNull() }
                    if (uri == null) {
                        Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = MIME
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = ClipData.newRawUri(null, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, chooserTitle)) }
                    onDone()
                }
            },
        )
    }
}

private const val MIME = "application/json"

/** Schreibt die Datei in den Cache (wird bei jedem Teilen ersetzt) und gibt eine teilbare Adresse zurück. */
private fun writeShareFile(context: Context, songs: List<Song>): Uri {
    val dir = File(context.cacheDir, "export").apply { deleteRecursively(); mkdirs() }
    val file = File(dir, SongExchange.fileName(songs, LocalDate.now().toString()))
    file.writeText(SongExchange.encode(songs, BuildConfig.VERSION_NAME))
    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}

/** Öffnet die Dateiauswahl; die gewählte Datei landet in [app.clikr.AppContainer.pendingImport]. */
@Composable
fun rememberImportPicker(): () -> Unit {
    val c = LocalContainer.current
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) c.pendingImport.value = uri
    }
    // Manche Dateimanager kennen .json nicht als JSON, deshalb auch Text und „unbekannt“.
    return { open.launch(arrayOf(MIME, "text/*", "application/octet-stream")) }
}

private sealed interface ImportState {
    data class Ready(val songs: List<Song>) : ImportState
    data class Failed(val reason: ImportException.Reason?) : ImportState
}

/**
 * Fragt nach, bevor Songs aus einer Datei importiert werden – egal ob sie über „Importieren“
 * gewählt oder von einer anderen App an clikr geschickt wurde.
 */
@Composable
fun ImportHost() {
    val c = LocalContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uri by c.pendingImport.collectAsStateWithLifecycle()
    var state by remember { mutableStateOf<ImportState?>(null) }

    LaunchedEffect(uri) {
        val u = uri ?: return@LaunchedEffect
        state = withContext(Dispatchers.IO) {
            try {
                ImportState.Ready(SongExchange.decode(readText(context, u)))
            } catch (e: ImportException) {
                ImportState.Failed(e.reason)
            } catch (e: Exception) {
                ImportState.Failed(null)
            }
        }
    }

    fun close() {
        state = null
        c.pendingImport.value = null
    }

    when (val s = state) {
        is ImportState.Ready -> {
            val count = s.songs.size
            val done = pluralStringResource(R.plurals.import_done, count, count)
            AlertDialog(
                onDismissRequest = ::close,
                title = { Text(pluralStringResource(R.plurals.import_title, count, count)) },
                text = {
                    Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                        Text(stringResource(R.string.import_hint))
                        s.songs.forEach { Text("• ${it.name}", modifier = Modifier) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            c.songs.import(s.songs)
                            Toast.makeText(context, done, Toast.LENGTH_SHORT).show()
                        }
                        close()
                    }) { Text(stringResource(R.string.import_confirm)) }
                },
                dismissButton = { TextButton(onClick = ::close) { Text(stringResource(R.string.cancel)) } },
            )
        }
        is ImportState.Failed -> AlertDialog(
            onDismissRequest = ::close,
            title = { Text(stringResource(R.string.import_failed_title)) },
            text = {
                Text(
                    stringResource(
                        when (s.reason) {
                            ImportException.Reason.NEWER_VERSION -> R.string.import_failed_newer
                            ImportException.Reason.EMPTY -> R.string.import_failed_empty
                            else -> R.string.import_failed_format
                        }
                    )
                )
            },
            confirmButton = { TextButton(onClick = ::close) { Text(stringResource(R.string.ok)) } },
        )
        null -> {}
    }
}

private fun readText(context: Context, uri: Uri): String {
    val bytes = context.contentResolver.openInputStream(uri)!!.use { input ->
        val data = input.readNBytesCompat(SongExchange.MAX_BYTES + 1)
        if (data.size > SongExchange.MAX_BYTES) throw ImportException(ImportException.Reason.NOT_CLIKR)
        data
    }
    return bytes.toString(Charsets.UTF_8)
}

private fun java.io.InputStream.readNBytesCompat(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(8192)
    while (out.size() < max) {
        val n = read(buf, 0, minOf(buf.size, max - out.size()))
        if (n < 0) break
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}
