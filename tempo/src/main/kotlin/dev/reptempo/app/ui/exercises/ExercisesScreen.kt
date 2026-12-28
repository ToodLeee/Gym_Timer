package dev.reptempo.app.ui.exercises

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.reptempo.app.R
import dev.reptempo.app.data.Repo
import dev.reptempo.app.domain.Exercise
import dev.reptempo.app.domain.Group
import dev.reptempo.app.domain.NAME_MAX
import dev.reptempo.app.domain.isFoundBy
import dev.reptempo.app.play.SetControl
import dev.reptempo.app.ui.TitleRow
import dev.reptempo.app.ui.belowStatusBar
import dev.reptempo.app.ui.cueLine
import dev.reptempo.app.ui.facts
import dev.shared.design.*

@Composable fun groupName(group: Group) = stringResource(when (group) {
    Group.CHEST -> R.string.group_chest
    Group.SHOULDERS -> R.string.group_shoulders
    Group.BACK -> R.string.group_back
    Group.LEGS -> R.string.group_legs
    Group.ARMS -> R.string.group_arms
    Group.CORE -> R.string.group_core
})

@Composable fun ExercisesScreen(repo: Repo, control: SetControl, openEditor: (String) -> Unit) {
    val exercises by repo.exercises.collectAsStateWithLifecycle()
    val settings by repo.settings.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf<Group?>(null) }
    /** Null: no search. */
    var search by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf<Exercise?>(null) }
    var deleting by remember { mutableStateOf<Exercise?>(null) }

    val last = exercises.find { it.id == settings.lastExerciseId } ?: exercises.first()
    val searching = search != null
    val shown = exercises.filter { e ->
        if (searching) e.isFoundBy(search!!) else e.id != last.id && (filter == null || e.group == filter)
    }
    BackHandler(searching) { search = null }
    val pull = pullDown { search = search ?: "" }

    LazyColumn(Modifier.fillMaxSize().belowStatusBar().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).imePadding().nestedScroll(pull), rememberLazyListState(),
        horizontalAlignment = Alignment.CenterHorizontally) {
        val column = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 20.dp)
        item("title") {
            Box(column.padding(top = 12.dp, bottom = 10.dp)) {
                TitleRow(stringResource(R.string.tab_exercises), null) {
                    if (searching) IconAction(Icons.Close, stringResource(R.string.close_search), { search = null })
                    else IconAction(Icons.Search, stringResource(R.string.search), { search = "" })
                    IconAction(Icons.Add, stringResource(R.string.add_exercise), { openEditor(repo.create().id) }, filled = true)
                }
            }
        }
        if (searching) item("search") {
            val focus = remember { FocusRequester() }
            Box(column.padding(bottom = 10.dp)) { NameField(stringResource(R.string.search_hint), search!!, NAME_MAX, Modifier.focusRequester(focus)) { search = it } }
            LaunchedEffect(Unit) { focus.requestFocus() }
        } else {
            item("last") {
                Box(column.padding(bottom = 16.dp)) {
                    HighlightCard(stringResource(if (settings.lastExerciseId == null) R.string.first_set else R.string.last_used), last.name, cueLine(last), facts(last),
                        stringResource(R.string.start), onButton = { control.start(last.id) }, onClick = { openEditor(last.id) }, onLongClick = { menu = last })
                }
            }
            item("filter") {
                Row(Modifier.widthIn(max = 480.dp).fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp)) {
                    FilterPill(stringResource(R.string.filter_all), filter == null) { filter = null }
                    Group.entries.forEach { FilterPill(groupName(it), filter == it) { filter = it } }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        if (shown.isEmpty()) item("empty") { if (searching) Words(stringResource(R.string.nothing_found), column.padding(vertical = 16.dp)) }
        items(shown, key = { it.id }) { e ->
            Box(column.padding(bottom = 10.dp)) {
                ListRow(e.name, cueLine(e), if (repo.isChanged(e.id)) stringResource(R.string.changed) else null, stringResource(R.string.start_exercise, e.name),
                    onPlay = { control.start(e.id) }, onClick = { openEditor(e.id) }, onLongClick = { menu = e })
            }
        }
    }

    menu?.let { e ->
        val delete = stringResource(R.string.delete)
        MenuDialog(e.name, buildList {
            add(stringResource(R.string.edit) to { openEditor(e.id) })
            add(stringResource(R.string.copy) to { openEditor(repo.copy(e.id).id) })
            if (repo.isOwn(e.id)) add(delete to { deleting = e })
        }, stringResource(R.string.cancel)) { menu = null }
    }
    deleting?.let { e ->
        AskDialog(stringResource(R.string.delete_title), stringResource(R.string.delete_text, e.name), stringResource(R.string.delete), stringResource(R.string.cancel),
            onYes = { repo.delete(e.id) }) { deleting = null }
    }
}

/** Calls [onPull] when the finger pulls the list down although it is at its top already. */
@Composable private fun pullDown(onPull: () -> Unit): NestedScrollConnection {
    val action by rememberUpdatedState(onPull)
    val far = with(LocalDensity.current) { 72.dp.toPx() }
    return remember(far) {
        object : NestedScrollConnection {
            private var pulled = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    pulled = if (available.y > 0) pulled + available.y else 0f
                    if (pulled > far) { pulled = 0f; action() }
                }
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity { pulled = 0f; return Velocity.Zero }
        }
    }
}
