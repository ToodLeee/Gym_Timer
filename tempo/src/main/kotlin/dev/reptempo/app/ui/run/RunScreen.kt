package dev.reptempo.app.ui.run

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.reptempo.app.R
import dev.reptempo.app.domain.*
import dev.reptempo.app.play.SetControl
import dev.reptempo.app.play.SetState
import dev.reptempo.app.ui.reps
import dev.reptempo.app.ui.runText
import dev.shared.design.*

@Composable fun RunScreen(control: SetControl, onClose: () -> Unit) {
    val state by control.state.collectAsStateWithLifecycle()
    when (val now = state) {
        is SetState.Running -> Running(now.exercise, now.settings, control)
        is SetState.Ended -> Ended(now, control, onClose)
        SetState.Idle -> {}
    }
}

/** Stop, Again and Start lie on top of each other. So that a double tap doesn't press two of them, a new screen ignores the first moment. */
@Composable private fun afterAMoment(): (() -> Unit) -> Unit {
    val since = remember { SystemClock.uptimeMillis() }
    return { action -> if (SystemClock.uptimeMillis() - since > 500) action() }
}

/** The screen has no clock of its own: every frame asks the sound where it is. */
@Composable private fun Running(e: Exercise, s: Settings, control: SetControl) {
    val ms = remember(e, s) { mutableIntStateOf(0) }
    LaunchedEffect(e, s) { while (true) withFrameNanos { ms.intValue = control.positionMs() } }
    val text by remember(e, s) { derivedStateOf { runText(e, s, ms.intValue) } }
    val progress = remember(e, s) { derivedStateOf { progressAt(e, s, ms.intValue) } }
    val stage by remember(e, s) { derivedStateOf { progress.value.stage } }
    val rep by remember(e, s) { derivedStateOf { progress.value.rep } }
    val counting = stage == Stage.COUNTDOWN || stage == Stage.LEAD_IN && !e.isEndless(s)
    var asking by remember { mutableStateOf(false) }
    val careful = afterAMoment()
    BackHandler { asking = true }

    Backdrop(
        upper = {
            StatePill(e.name)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Words(text.repLine, size = 26, display = true, align = TextAlign.Center)
                if (!counting && !e.isEndless(s)) Dots(rep ?: e.repsIn(s), e.repsIn(s))
            }
            Box(Modifier.weight(1f), Alignment.Center) {
                if (counting) BigWord(text.big, above = text.above, largest = 200) else BigWord(text.big, below = text.below ?: " ")
            }
        },
        lower = {
            if (counting) {
                val passed by remember(e, s) { derivedStateOf { s.countdownSec - (progress.value.leftMs + 999) / 1000 } }
                Column(Modifier.weight(1f), Arrangement.spacedBy(22.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    Dots(if (stage == Stage.COUNTDOWN) passed else 0, s.countdownSec, lower = true)
                    Words(text.below.orEmpty(), size = 22, color = lowerQuiet, align = TextAlign.Center)
                }
            } else {
                val path = remember(e, s, rep) { pathOf(e, s, rep ?: e.repsIn(s)) }
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    WeightPath(path.turns, path.beats, Modifier.fillMaxWidth().heightIn(max = 176.dp).fillMaxHeight()) {
                        if (progress.value.stage == Stage.ENDED) 1f else progress.value.repMs / path.lengthMs
                    }
                }
            }
            ActionButton(stringResource(R.string.stop), Icons.Stop) { careful(control::stop) }
            Words(when { counting -> stringResource(R.string.count_in_hint); s.headphoneButton -> stringResource(R.string.headphone_hint); else -> " " },
                size = 14, color = lowerQuiet, align = TextAlign.Center)
        })
    if (asking) AskDialog(stringResource(R.string.stop_title), stringResource(R.string.stop_text), stringResource(R.string.stop), stringResource(R.string.keep_going),
        onYes = control::stop) { asking = false }
}

@Composable private fun Ended(end: SetState.Ended, control: SetControl, onClose: () -> Unit) {
    val careful = afterAMoment()
    BackHandler(onBack = onClose)
    val (e, s) = end.exercise to end.settings
    val line = when {
        !e.isEndless(s) -> if (end.reachedTarget) reps(end.reps) else stringResource(R.string.reps_of, end.reps, e.repsIn(s))
        end.reachedTarget -> stringResource(R.string.time_limit)
        else -> stringResource(R.string.endless)
    }
    Backdrop(
        upper = {
            StatePill(e.name)
            if (!e.isEndless(s)) Dots(end.reps, e.repsIn(s))
            Box(Modifier.weight(1f), Alignment.Center) { BigWord(stringResource(if (end.reachedTarget) R.string.done else R.string.stopped), below = line) }
        },
        lower = {
            Spacer(Modifier.weight(1f))
            ActionButton(stringResource(R.string.again), Icons.Repeat) { careful { control.start(e.id) } }
            OutlineButton(stringResource(R.string.close), { careful(onClose) })
        })
}

/** The path of the weight as points from 0 to 1. */
private class RepPath(val turns: List<Offset>, val beats: List<Offset>, val lengthMs: Float)

private fun pathOf(e: Exercise, s: Settings, rep: Int): RepPath {
    val phases = e.phases(s, rep)
    val length = phases.sumOf { it.lengthMs }.toFloat()
    val every = when (e.withOptions(s).beat) { Beat.SECOND -> 1000; Beat.OFF -> null; else -> 500 }
    val turns = mutableListOf(Offset(0f, phases.first().from))
    val beats = mutableListOf<Offset>()
    var start = 0
    for (p in phases) {
        if (every != null) for (t in every until p.lengthMs step every) beats += Offset((start + t) / length, p.from + (p.to - p.from) * t / p.lengthMs)
        start += p.lengthMs
        turns += Offset(start / length, p.to)
    }
    return RepPath(turns, beats, length)
}
