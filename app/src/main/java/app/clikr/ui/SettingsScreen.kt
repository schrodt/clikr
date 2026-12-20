package app.clikr.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import app.clikr.audio.SoundSet
import app.clikr.domain.ClickLevel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen() {
    val c = LocalContainer.current
    val settings by c.settings.settings.collectAsStateWithLifecycle()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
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
                    PreviewButton(stringResource(R.string.accent_strong), Brand.Green, Brand.Ink, Modifier.weight(1f)) { c.player.preview(ClickLevel.STRONG) }
                    PreviewButton(stringResource(R.string.accent_medium_short), Brand.GreenMedium, Brand.Ink, Modifier.weight(1f)) { c.player.preview(ClickLevel.MEDIUM) }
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

        SectionLabel(stringResource(R.string.playback))
        Surface(shape = RoundedCornerShape(14.dp), color = Brand.Surface) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.keep_screen_on), modifier = Modifier.weight(1f))
                Switch(
                    checked = settings.keepScreenOn,
                    onCheckedChange = { on -> c.settings.update { it.copy(keepScreenOn = on) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = Brand.Green, checkedThumbColor = Brand.Ink),
                )
            }
        }

        SectionLabel(stringResource(R.string.about))
        Surface(shape = RoundedCornerShape(14.dp), color = Brand.Surface) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.language_value))
                Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), color = Brand.TextMuted, style = MaterialTheme.typography.bodySmall)
            }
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
private fun PreviewButton(label: String, container: Color, content: Color, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = modifier.height(48.dp), shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    ) { Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}
