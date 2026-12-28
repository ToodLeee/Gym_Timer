package dev.reptempo.app.ui.editor

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.reptempo.app.R
import dev.reptempo.app.data.Repo
import dev.reptempo.app.domain.*
import dev.reptempo.app.play.SetControl
import dev.reptempo.app.ui.Page
import dev.reptempo.app.ui.duration
import dev.reptempo.app.ui.exercises.groupName
import dev.reptempo.app.ui.options.beatNames
import dev.reptempo.app.ui.options.cueNames
import dev.reptempo.app.ui.options.pitchNames
import dev.reptempo.app.ui.nameToSave
import dev.reptempo.app.ui.summary
import dev.reptempo.app.ui.wordOf
import dev.shared.design.*

/** A list to pick from: title, options, which one is on, and what picking does. */
private class Picker(val title: String, val options: List<String>, val selected: Int, val onPick: (Int) -> Unit)

/** Every change is saved at once and counts from the next set. */
@Composable fun EditorScreen(id: String, repo: Repo, control: SetControl, voices: List<VoiceInfo>, onBack: () -> Unit) {
    val exercises by repo.exercises.collectAsStateWithLifecycle()
    val s by repo.settings.collectAsStateWithLifecycle()
    val e = exercises.find { it.id == id } ?: return LaunchedEffect(Unit) { onBack() }
    var picker by remember { mutableStateOf<Picker?>(null) }
    var asking by remember { mutableStateOf(false) }
    val endless = e.isEndless(s)

    Page(e.name, onBack,
        action = { if (repo.isChanged(id)) TextAction(stringResource(R.string.reset), { asking = true }, color = Color(Theme.tokens.quietText)) },
        bottom = {
            OutlineButton(stringResource(R.string.hear_one_rep), { control.preview(e, s) }, Modifier.weight(1f))
            MainButton(stringResource(R.string.start), { control.start(id) }, Modifier.weight(1f), Icons.Play)
        }) {
        SummaryCard(summary(e, s))

        CardFrame {
            GroupHead(Icons.Clock, stringResource(R.string.timing), 1)
            val phases = e.phases(s)
            val count = stringResource(R.string.count)
            PhaseBar(phases.map { Triple(e.wordOf(it.stage)?.big ?: count, it.lengthMs, it.stage.ordinal - Stage.LOWER.ordinal) })
            Spacer(Modifier.height(6.dp))
            val order = if (e.firstMove == FirstMove.LOWER) listOf(Stage.LOWER, Stage.HOLD, Stage.LIFT, Stage.COUNT) else listOf(Stage.LIFT, Stage.HOLD, Stage.LOWER, Stage.COUNT)
            order.forEach { stage ->
                val time = when (stage) { Stage.LOWER -> e.lower; Stage.HOLD -> e.hold; Stage.LIFT -> e.lift; else -> e.count }
                fun set(n: Int) = repo.save(when (stage) { Stage.LOWER -> e.copy(lower = n); Stage.HOLD -> e.copy(hold = n); Stage.LIFT -> e.copy(lift = n); else -> e.copy(count = n) })
                val range = if (stage == Stage.HOLD) HOLD else PHASE
                val word = e.wordOf(stage)
                val label = word?.big ?: count
                val title = stringResource(R.string.word_title)
                val dot = if (stage == Stage.COUNT) Theme.tokens.quietText else Theme.tokens.phases[stage.ordinal - Stage.LOWER.ordinal]
                StepperRow(label, if (time == 0) stringResource(R.string.hold_off) else duration(time * 500), stringResource(R.string.shorter, label), stringResource(R.string.longer, label),
                    onLess = { set(time - 1) }.takeIf { time > range.first }, onMore = { set(time + 1) }.takeIf { time < range.last }, dot = Color(dot),
                    onLabel = word?.let { {
                        picker = Picker(title, Word.entries.map { w -> w.big }, it.ordinal) { i ->
                            val w = Word.entries[i]
                            repo.save(when (stage) { Stage.LOWER -> e.copy(lowerWord = w); Stage.HOLD -> e.copy(holdWord = w); else -> e.copy(liftWord = w) })
                        }
                    } })
            }
            if (e.repMs > 8000) Note(stringResource(R.string.long_rep))
        }

        /** A value that is either the exercise's own one or the one from Sounds. */
        @Composable fun OwnRow(label: String, names: List<String>, own: Int?, usual: Int, save: (Int?) -> Unit) {
            val asUsual = stringResource(R.string.as_in_sounds, names[usual])
            ValueRow(label, names[own ?: usual], own = own != null) {
                picker = Picker(label, listOf(asUsual) + names, if (own == null) 0 else own + 1) { i -> save(if (i == 0) null else i - 1) }
            }
        }
        CardFrame {
            GroupHead(Icons.Headphones, stringResource(R.string.beeps), 2)
            OwnRow(stringResource(R.string.pitch), pitchNames, e.pitch?.ordinal, s.pitch.ordinal) { repo.save(e.copy(pitch = it?.let(Pitch.entries::get))) }
            OwnRow(stringResource(R.string.beat), beatNames, e.beat?.ordinal, s.beat.ordinal) { repo.save(e.copy(beat = it?.let(Beat.entries::get))) }
        }

        CardFrame {
            Choice(listOf(stringResource(R.string.counted_set), stringResource(R.string.endless)), if (endless) 1 else 0) { repo.save(e.copy(endless = it == 1)) }
            if (!endless) {
                val n = e.repsIn(s)
                Spacer(Modifier.height(6.dp))
                StepperRow(stringResource(R.string.reps), "$n", stringResource(R.string.fewer_reps), stringResource(R.string.more_reps),
                    onLess = { repo.save(e.copy(reps = n - 1)) }.takeIf { n > REPS.first }, onMore = { repo.save(e.copy(reps = n + 1)) }.takeIf { n < REPS.last }, icon = Icons.Repeat)
            }
        }

        CardFrame {
            GroupHead(Icons.More, stringResource(R.string.more), 1)
            if (repo.isOwn(id)) {
                // An empty name can be typed, but only a complete one is saved.
                var name by remember(id) { mutableStateOf(e.name) }
                val before = remember(id) { e.name }
                val groupTitle = stringResource(R.string.muscle_group)
                val groups = Group.entries.map { groupName(it) }
                NameField(stringResource(R.string.name), name, NAME_MAX, error = problems(e.copy(name = name)).firstOrNull()) { name = it; repo.save(e.copy(name = nameToSave(it, before))) }
                ValueRow(groupTitle, groups[e.group.ordinal]) { picker = Picker(groupTitle, groups, e.group.ordinal) { repo.save(e.copy(group = Group.entries[it])) } }
            }
            val moveTitle = stringResource(R.string.first_move)
            val moves = listOf(stringResource(R.string.first_lower), stringResource(R.string.first_lift))
            ValueRow(moveTitle, moves[e.firstMove.ordinal]) { picker = Picker(moveTitle, moves, e.firstMove.ordinal) { repo.save(e.copy(firstMove = FirstMove.entries[it])) } }
            if (!endless) {
                val extraTitle = stringResource(R.string.extra_push)
                val extras = listOf(stringResource(R.string.off), "0.5 s", "1 s")
                ValueRow(extraTitle, extras[e.extraLift]) { picker = Picker(extraTitle, extras, e.extraLift) { repo.save(e.copy(extraLift = it)) } }
            }
            if (voices.isNotEmpty()) {
                OwnRow(stringResource(R.string.cues), cueNames, e.cues?.ordinal, s.cues.ordinal) { repo.save(e.copy(cues = it?.let(Cues.entries::get))) }
                fun index(voice: String?) = voices.indexOfFirst { it.id == voice }.takeIf { it >= 0 }
                OwnRow(stringResource(R.string.voice), voices.map { it.name }, index(e.voice), index(s.voice) ?: 0) { repo.save(e.copy(voice = it?.let { i -> voices[i].id })) }
            }
        }
    }

    picker?.let { PickerDialog(it.title, it.options, it.selected, stringResource(R.string.cancel), it.onPick) { picker = null } }
    if (asking) AskDialog(stringResource(R.string.reset_title), stringResource(R.string.reset_text, e.name), stringResource(R.string.reset), stringResource(R.string.cancel),
        onYes = { repo.reset(id) }) { asking = false }
}
