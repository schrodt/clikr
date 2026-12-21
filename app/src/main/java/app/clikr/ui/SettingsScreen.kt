package app.clikr.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.clikr.BuildConfig
import app.clikr.R
import app.clikr.data.ThemeMode
import app.clikr.audio.SoundSet
import app.clikr.domain.ClickLevel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen() {
    val c = LocalContainer.current
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    val songs by remember { c.songs.observeAll() }.collectAsStateWithLifecycle(emptyList())
    val export = rememberSongExport()
    val pickImport = rememberImportPicker()
    val uriHandler = LocalUriHandler.current
    // Ohne Browser auf dem Gerät gibt es nichts zu öffnen; dann passiert einfach nichts.
    fun open(url: String) = runCatching { uriHandler.openUri(url) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { Column(
        Modifier.fillMaxHeight().widthIn(max = 720.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.tab_settings), style = MaterialTheme.typography.headlineMedium)

        SectionLabel(stringResource(R.string.sound))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoundCard(stringResource(R.string.sound_click), stringResource(R.string.sound_click_hint), settings.soundSet == SoundSet.CLICK, Modifier.weight(1f)) {
                c.settings.update { it.copy(soundSet = SoundSet.CLICK) }
            }
            SoundCard(stringResource(R.string.sound_beep), stringResource(R.string.sound_beep_hint), settings.soundSet == SoundSet.BEEP, Modifier.weight(1f)) {
                c.settings.update { it.copy(soundSet = SoundSet.BEEP) }
            }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = Brand.Surface) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.listen_variants), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreviewButton(stringResource(R.string.accent_strong), Brand.Green, Brand.OnGreen, Modifier.weight(1f)) { c.player.preview(ClickLevel.STRONG) }
                    PreviewButton(stringResource(R.string.accent_medium_short), Brand.GreenMedium, Brand.OnGreenMedium, Modifier.weight(1f)) { c.player.preview(ClickLevel.MEDIUM) }
                    PreviewButton(stringResource(R.string.accent_normal), Brand.SurfaceHighest, Brand.Text, Modifier.weight(1f)) { c.player.preview(ClickLevel.NORMAL) }
                }
            }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = Brand.Surface) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row {
                    Text(stringResource(R.string.volume), modifier = Modifier.weight(1f))
                    Text("${(settings.volume * 100).roundToInt()} %", color = Brand.TextMuted)
                }
                Slider(
                    value = settings.volume,
                    onValueChange = { v -> c.settings.update { it.copy(volume = v) } },
                    colors = SliderDefaults.colors(thumbColor = Brand.Green, activeTrackColor = Brand.Green),
                )
            }
        }

        SectionLabel(stringResource(R.string.appearance))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                ThemeMode.SYSTEM to R.string.theme_system,
                ThemeMode.LIGHT to R.string.theme_light,
                ThemeMode.DARK to R.string.theme_dark,
            ).forEach { (mode, label) ->
                ThemeOption(stringResource(label), settings.themeMode == mode, Modifier.weight(1f)) {
                    c.settings.update { it.copy(themeMode = mode) }
                }
            }
        }

        SectionLabel(stringResource(R.string.playback))
        Surface(shape = RoundedCornerShape(14.dp), color = Brand.Surface) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.keep_screen_on), modifier = Modifier.weight(1f))
                Switch(
                    checked = settings.keepScreenOn,
                    onCheckedChange = { on -> c.settings.update { it.copy(keepScreenOn = on) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = Brand.Green, checkedThumbColor = Brand.OnGreen),
                )
            }
        }

        SectionLabel(stringResource(R.string.songs_backup))
        Surface(shape = RoundedCornerShape(14.dp), color = Brand.Surface) {
            Column {
                if (songs.isNotEmpty()) {
                    LinkRow(stringResource(R.string.backup_all), "${songs.size}", external = false) { export.save(songs) }
                    HorizontalDivider(color = Brand.Ink)
                }
                LinkRow(stringResource(R.string.import_songs), "", external = false) { pickImport() }
            }
        }
        Text(stringResource(R.string.backup_hint), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)

        SectionLabel(stringResource(R.string.about))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Brand.Ink,
            border = BorderStroke(1.dp, Brand.GreenMedium),
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = Brand.Green)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.sponsor_title), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.sponsor_text), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SupportButton(stringResource(R.string.sponsor_github), Modifier.weight(1f)) { open(SPONSOR_URL) }
                    SupportButton(stringResource(R.string.sponsor_kofi), Modifier.weight(1f)) { open(KOFI_URL) }
                }
            }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = Brand.Surface) {
            Column {
                LinkRow(stringResource(R.string.license), stringResource(R.string.license_value)) { open(LICENSE_URL) }
                LinkRow(stringResource(R.string.source_code), "github.com/schrodt/clikr") { open(SOURCE_URL) }
                if (WhatsNew.notesFor(BuildConfig.VERSION_NAME) != null) {
                    LinkRow(stringResource(R.string.whats_new_settings, WhatsNew.baseVersion(BuildConfig.VERSION_NAME)), "", external = false) { c.whatsNew.value = true }
                }
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.language_value))
                    Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    } }
}

private const val SPONSOR_URL = "https://github.com/sponsors/schrodt"
internal const val KOFI_URL = "https://ko-fi.com/schrodt"
private const val SOURCE_URL = "https://github.com/schrodt/clikr"
private const val LICENSE_URL = "https://github.com/schrodt/clikr/blob/main/LICENSE"

@Composable
private fun LinkRow(label: String, value: String, external: Boolean = true, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Brand.Surface) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f))
            Text(value, color = Brand.TextMuted)
            Spacer(Modifier.width(8.dp))
            Icon(
                if (external) Icons.AutoMirrored.Filled.OpenInNew else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null, tint = Brand.TextMuted, modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), color = Brand.TextMuted, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun SoundCard(title: String, hint: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) Brand.GreenContainer else Brand.Surface,
        contentColor = if (selected) Brand.OnGreenContainer else Brand.Text,
        border = BorderStroke(2.dp, if (selected) Brand.Green else Brand.SurfaceHighest),
        modifier = modifier.height(88.dp).semantics { this.selected = selected; role = Role.RadioButton },
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.Center) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(hint, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ThemeOption(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Brand.GreenContainer else Brand.Surface,
        contentColor = if (selected) Brand.OnGreenContainer else Brand.Text,
        border = BorderStroke(2.dp, if (selected) Brand.Green else Brand.SurfaceHighest),
        modifier = modifier.height(48.dp).semantics { this.selected = selected; role = Role.RadioButton },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PreviewButton(label: String, container: Color, content: Color, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = modifier.height(48.dp), shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    ) { Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}

@Composable
private fun SupportButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Brand.GreenMedium),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Brand.Green),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Text(label, maxLines = 1)
        Spacer(Modifier.width(6.dp))
        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
    }
}
