package dev.reptempo.app.ui.timers

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.reptempo.app.R
import dev.reptempo.app.data.Repo
import dev.reptempo.app.domain.*
import dev.reptempo.app.play.SetControl
import dev.reptempo.app.ui.Page
import dev.reptempo.app.ui.cueLine
import dev.reptempo.app.ui.half
import dev.reptempo.app.ui.reps
import dev.reptempo.app.ui.wordOf
import dev.shared.design.*

private val Stage.kind: Int get() = ordinal - Stage.LOWER.ordinal

/** All four phases for the curve, also a hold of 0. */
fun Exercise.curve(): List<CurvePart> {
    var height = if (firstMove == FirstMove.LOWER) 1f else 0f
    return order.map { stage ->
        val from = height
        if (stage == Stage.LOWER) height = 0f else if (stage == Stage.LIFT) height = 1f
        CurvePart(stage.kind, time(stage), rangeOf(stage), from, height)
    }
}

/** Everything about the time of a set on one screen. Every change is saved at once. */
@Composable fun TimerPanel(e: Exercise, onChange: (Exercise) -> Unit) {
    val count = stringResource(R.string.count)
    RepCurve(e.curve(), stringResource(R.string.curve, cueLine(e))) { i, n -> onChange(e.with(e.order[i], n)) }
    PhaseSteps(e.order.map { stage ->
        val word = e.wordOf(stage)?.big ?: count
        val n = e.time(stage)
        val range = rangeOf(stage)
        PhaseStep(stage.kind, word, half(n), stringResource(R.string.shorter, word), stringResource(R.string.longer, word),
            { onChange(e.with(stage, n - 1)) }.takeIf { n > range.first }, { onChange(e.with(stage, n + 1)) }.takeIf { n < range.last })
    })
    if (e.id == CUSTOM_ID) Choice(listOf(stringResource(R.string.down_first), stringResource(R.string.up_first)), e.firstMove.ordinal, onPage = true, quiet = true) {
        onChange(e.copy(firstMove = FirstMove.entries[it]))
    }
    RepsLine(reps(e.reps), e.endless, stringResource(R.string.until_i_stop), stringResource(R.string.fewer_reps), stringResource(R.string.more_reps),
        onLess = { onChange(e.stepReps(-1)) }.takeIf { e.endless || e.reps > REPS.first }, onMore = { onChange(e.stepReps(1)) }.takeIf { e.endless || e.reps < REPS.last },
        onCount = { onChange(e.copy(endless = false)) }, onEndless = { onChange(e.copy(endless = true)) })
}

/** One exercise in the timer. [onDetails] opens the full editor. */
@Composable fun TimerScreen(id: String, repo: Repo, control: SetControl, onDetails: () -> Unit, onBack: () -> Unit) {
    val exercises by repo.exercises.collectAsStateWithLifecycle()
    val lists by repo.lists.collectAsStateWithLifecycle()
    val e = exercises.find { it.id == id } ?: return LaunchedEffect(Unit) { onBack() }
    Page(e.name, onBack,
        action = { StarKey(id in lists.favorites, stringResource(R.string.favorite, e.name)) { repo.toggleFavorite(id) } },
        bottom = { MainButton(stringResource(R.string.start), { control.start(id) }, Modifier.weight(1f), Icons.Play) }) {
        TimerPanel(e, repo::save)
        TextAction(stringResource(R.string.details), onDetails, Modifier.fillMaxWidth(), Color(Theme.tokens.quietText))
    }
}
