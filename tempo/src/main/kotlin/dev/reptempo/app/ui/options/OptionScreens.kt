package dev.reptempo.app.ui.options

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.reptempo.app.R
import dev.reptempo.app.data.Repo
import dev.reptempo.app.domain.*
import dev.reptempo.app.play.SetControl
import dev.reptempo.app.ui.Page
import dev.shared.design.*
import kotlinx.coroutines.delay

private val meanings = listOf(
    Triple(Meaning.GET_READY, R.string.mean_get_ready, R.string.mean_get_ready_how), Triple(Meaning.LOWER, R.string.mean_lower, R.string.mean_lower_how),
    Triple(Meaning.HOLD, R.string.mean_hold, R.string.mean_hold_how), Triple(Meaning.LIFT, R.string.mean_lift, R.string.mean_lift_how),
    Triple(Meaning.REP_DONE, R.string.mean_rep_done, R.string.mean_rep_done_how), Triple(Meaning.TWO_LEFT, R.string.mean_two_left, R.string.mean_two_left_how),
    Triple(Meaning.LAST_ONE, R.string.mean_last_one, R.string.mean_last_one_how), Triple(Meaning.SET_DONE, R.string.mean_set_done, R.string.mean_set_done_how))

@Composable fun SoundsScreen(repo: Repo, control: SetControl, voices: List<VoiceInfo>) {
    val s by repo.settings.collectAsStateWithLifecycle()
    val options = remember(voices) { soundOptions(voices) }
    /** Counts the changes. Half a second after the last one, a rep plays with the new values. */
    var changes by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(changes) {
        if (changes == 0) return@LaunchedEffect
        delay(500)
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@LaunchedEffect   // the screen was turned off meanwhile
        control.preview(repo.lastUsed().copy(pitch = null, beat = null, cues = null, voice = null), repo.settings.value)
    }
    fun change(new: Settings) {
        val old = repo.settings.value
        repo.setSettings(new)
        if (new.lastRepBells == old.lastRepBells) changes++
        else if (new.lastRepBells) control.hear(soundsOf(Meaning.TWO_LEFT, new))
    }

    Page(stringResource(R.string.tab_sounds)) {
        CardFrame {
            GroupHead(Icons.Headphones, stringResource(R.string.sounds_mean), 1)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                meanings.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (meaning, name, how) -> SoundButton(stringResource(name), stringResource(how), Modifier.weight(1f)) { control.hear(soundsOf(meaning, s)) } }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        OptionCard(Icons.Pulse, stringResource(R.string.beeps), 2, options.filter { it.group == OptionGroup.BEEPS }, s, ::change)
        if (voices.isNotEmpty()) OptionCard(Icons.Speaker, stringResource(R.string.voice), 1, options.filter { it.group == OptionGroup.VOICE }, s, ::change)
        OptionCard(Icons.Speaker, stringResource(R.string.volume), 3, options.filter { it.group == OptionGroup.VOLUME }, s, ::change)
    }
}

@Composable fun SettingsScreen(repo: Repo) {
    val s by repo.settings.collectAsStateWithLifecycle()
    var asking by remember { mutableStateOf(false) }
    Page(stringResource(R.string.tab_settings)) {
        OptionCard(Icons.Clock, stringResource(R.string.group_set), 1, settingOptions.filter { it.group == OptionGroup.SET }, s, repo::setSettings)
        OptionCard(Icons.Phone, stringResource(R.string.group_during), 2, settingOptions.filter { it.group == OptionGroup.DURING }, s, repo::setSettings)
        OptionCard(Icons.More, stringResource(R.string.group_exercises), 1, settingOptions.filter { it.group == OptionGroup.EXERCISES }, s, repo::setSettings)
        OptionCard(Icons.Palette, stringResource(R.string.group_design), 3, settingOptions.filter { it.group == OptionGroup.DESIGN }, s, repo::setSettings)
        TextAction(stringResource(R.string.reset_all), { asking = true }, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp), Color(Theme.tokens.danger))
    }
    if (asking) AskDialog(stringResource(R.string.reset_all_title), stringResource(R.string.reset_all_text), stringResource(R.string.reset), stringResource(R.string.cancel),
        onYes = repo::resetSettings) { asking = false }
}

/** Draws the options as they are in the list. */
@Composable private fun OptionCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, group: Int, options: List<Option>, s: Settings, onChange: (Settings) -> Unit) {
    var picking by remember { mutableStateOf<Option?>(null) }
    CardFrame {
        GroupHead(icon, title, group)
        options.forEach { o ->
            val now = o.read(s)
            when (o.kind) {
                Kind.PICK -> ValueRow(o.label, o.choices[now]) { picking = o }
                Kind.SWITCH -> SwitchRow(o.label, now == 0) { onChange(o.write(s, if (it) 0 else 1)) }
                Kind.PERCENT -> PercentRow(o.label, (now + 1) * 10) { onChange(o.write(s, it / 10 - 1)) }
                Kind.CHOICE -> Choice(o.choices, now) { onChange(o.write(s, it)) }
            }
        }
    }
    picking?.let { o -> PickerDialog(o.label, o.choices, o.read(s), stringResource(R.string.cancel), { onChange(o.write(s, it)) }) { picking = null } }
}
