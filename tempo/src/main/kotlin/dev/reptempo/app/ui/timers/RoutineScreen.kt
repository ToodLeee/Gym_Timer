package dev.reptempo.app.ui.timers

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.reptempo.app.R
import dev.reptempo.app.data.Repo
import dev.reptempo.app.domain.NAME_MAX
import dev.reptempo.app.ui.Page
import dev.reptempo.app.ui.nameToSave
import dev.shared.design.*

/** The name of a routine and its exercises, in the order in which they are chosen. */
@Composable fun RoutineScreen(id: String, repo: Repo, onBack: () -> Unit) {
    val exercises by repo.exercises.collectAsStateWithLifecycle()
    val lists by repo.lists.collectAsStateWithLifecycle()
    val r = lists.routines.find { it.id == id } ?: return LaunchedEffect(Unit) { onBack() }
    var name by remember(id) { mutableStateOf(r.name) }
    val before = remember(id) { r.name }
    var asking by remember { mutableStateOf(false) }
    // The chosen ones on top, but only once: nothing moves while you choose.
    val shown = remember(id) { r.exerciseIds.mapNotNull(repo::find).let { it + (exercises - it.toSet()) } }

    Page(stringResource(R.string.edit_routine), onBack) {
        NameField(stringResource(R.string.name), name, NAME_MAX) { name = it; repo.saveRoutine(r.copy(name = nameToSave(it, before))) }
        shown.forEach { e ->
            CheckRow(e.name, e.id in r.exerciseIds) { on -> repo.saveRoutine(r.copy(exerciseIds = if (on) r.exerciseIds + e.id else r.exerciseIds - e.id)) }
        }
        TextAction(stringResource(R.string.delete_routine), { asking = true }, Modifier.align(Alignment.CenterHorizontally), Color(Theme.tokens.danger))
    }
    if (asking) AskDialog(stringResource(R.string.delete_routine_title), stringResource(R.string.delete_routine_text, r.name), stringResource(R.string.delete), stringResource(R.string.cancel),
        onYes = { repo.deleteRoutine(id) }) { asking = false }
}
