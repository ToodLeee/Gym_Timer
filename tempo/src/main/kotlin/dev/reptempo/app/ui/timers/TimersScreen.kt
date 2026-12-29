package dev.reptempo.app.ui.timers

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.reptempo.app.R
import dev.reptempo.app.data.Repo
import dev.reptempo.app.domain.*
import dev.reptempo.app.play.SetControl
import dev.reptempo.app.ui.*
import dev.shared.design.*
import kotlin.math.abs

@Composable fun groupName(group: Group) = stringResource(when (group) {
    Group.CHEST -> R.string.group_chest
    Group.SHOULDERS -> R.string.group_shoulders
    Group.BACK -> R.string.group_back
    Group.LEGS -> R.string.group_legs
    Group.ARMS -> R.string.group_arms
    Group.CORE -> R.string.group_core
    Group.OTHER -> R.string.group_other
})

@Composable private fun Modes(repo: Repo, control: SetControl, mode: Mode) =
    Choice(listOf(R.string.mode_custom, R.string.mode_routines, R.string.mode_favorites, R.string.mode_all).map { stringResource(it) }, mode.ordinal, onPage = true) {
        repo.show(Mode.entries[it]); control.quiet()
    }

/** How far each list is scrolled. */
private val placesSaver = Saver<HashMap<String, LazyListState>, HashMap<String, IntArray>>(
    { all -> HashMap(all.mapValues { (_, s) -> intArrayOf(s.firstVisibleItemIndex, s.firstVisibleItemScrollOffset) }) },
    { saved -> HashMap(saved.mapValues { (_, at) -> LazyListState(at[0], at[1]) }) })

/** Custom, routines, favorites and all exercises. */
@Composable fun TimersScreen(repo: Repo, control: SetControl, openTimer: (String) -> Unit, openRoutine: (String) -> Unit) {
    val lists by repo.lists.collectAsStateWithLifecycle()
    val places = rememberSaveable(saver = placesSaver) { HashMap() }
    val filter = rememberSaveable { mutableStateOf<Group?>(null) }
    val search = rememberSaveable { mutableStateOf("") }
    if (lists.mode == Mode.CUSTOM) Custom(repo, control, lists.custom) else ExerciseLists(repo, control, lists, places, filter, search, openTimer, openRoutine)
}

@Composable private fun Custom(repo: Repo, control: SetControl, e: Exercise) {
    var saving by rememberSaveable { mutableStateOf(false) }
    Page(stringResource(R.string.tab_timers), action = { TextAction(stringResource(R.string.save), { saving = true }) },
        bottom = { MainButton(stringResource(R.string.start), { control.start(CUSTOM_ID) }, Modifier.weight(1f), Icons.Play) }) {
        Modes(repo, control, Mode.CUSTOM)
        TimerPanel(e, repo::save)
    }
    if (saving) NameDialog(stringResource(R.string.save_title), stringResource(R.string.name), NAME_MAX, stringResource(R.string.save_to_favorites), stringResource(R.string.cancel),
        onYes = { repo.keepCustom(it); repo.show(Mode.FAVORITES) }) { saving = false }
}

@Composable private fun ExerciseLists(repo: Repo, control: SetControl, lists: Lists, places: HashMap<String, LazyListState>, filterState: MutableState<Group?>, searchState: MutableState<String>,
    openTimer: (String) -> Unit, openRoutine: (String) -> Unit) {
    val exercises by repo.exercises.collectAsStateWithLifecycle()
    val settings by repo.settings.collectAsStateWithLifecycle()
    var search by searchState
    // Its last exercise may be gone.
    val filter = filterState.value.takeIf { g -> exercises.any { it.group == g } }
    var menu by remember { mutableStateOf<Exercise?>(null) }
    var deleting by remember { mutableStateOf<Exercise?>(null) }

    val mode = lists.mode
    val routine = lists.shownRoutine
    val byId = remember(exercises) { exercises.associateBy { it.id } }
    val shown = when (mode) {
        Mode.ROUTINES -> routine?.exerciseIds.orEmpty().mapNotNull(byId::get)
        Mode.FAVORITES -> lists.favorites.mapNotNull(byId::get)
        else -> exercises.filter { if (search.isNotBlank()) it.isFoundBy(search) else filter == null || it.group == filter }
    }
    BackHandler(mode == Mode.ALL && search.isNotEmpty()) { search = "" }

    val column = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 16.dp)
    val swipe = Modifier.pointerInput(mode, routine?.id, lists.routines.size) {
        if (mode != Mode.ROUTINES) return@pointerInput
        var moved = 0f
        detectHorizontalDragGestures(onDragStart = { moved = 0f }, onDragEnd = {
            if (abs(moved) > 60.dp.toPx()) lists.routines.getOrNull(lists.routines.indexOf(routine) + if (moved < 0) 1 else -1)?.let { repo.showRoutine(it.id) }
        }) { _, by -> moved += by }
    }
    // Every list keeps its own place.
    val state = places.getOrPut(if (mode == Mode.ROUTINES) "${routine?.id}" else mode.name) { LazyListState() }
    @Composable fun Head() = Column(column.padding(top = 12.dp, bottom = 10.dp), Arrangement.spacedBy(10.dp)) {
        TitleRow(stringResource(R.string.tab_timers), null) {}
        Modes(repo, control, mode)
    }
    // Stays in place, except where it would leave too little room for the list.
    val tall = LocalConfiguration.current.screenHeightDp >= 600
    Column(Modifier.fillMaxSize().belowStatusBar().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (tall) Head()
        LazyColumn(Modifier.weight(1f).fillMaxWidth().then(swipe), state, horizontalAlignment = Alignment.CenterHorizontally) {
            if (!tall) item("title") { Head() }
            if (mode == Mode.ROUTINES) item("routines") {
                val chips = rememberLazyListState()
                LaunchedEffect(routine?.id) { chips.animateScrollToItem(lists.routines.indexOf(routine).coerceAtLeast(0)) }
                val newName = stringResource(R.string.new_routine)
                LazyRow(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(bottom = 10.dp), chips, PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lists.routines, key = { it.id }) { FilterPill(it.name, it.id == routine?.id) { repo.showRoutine(it.id) } }
                    item("new") { IconAction(Icons.Add, newName, { openRoutine(repo.newRoutine(newName).id) }) }
                }
            }
            if (mode == Mode.ALL) {
                item("search") { Box(column.padding(bottom = 10.dp)) { NameField(stringResource(R.string.search_hint), search, NAME_MAX, clear = stringResource(R.string.clear_search)) { search = it } } }
                if (search.isBlank()) item("filter") {
                    Row(Modifier.widthIn(max = 480.dp).fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 10.dp), Arrangement.spacedBy(8.dp)) {
                        FilterPill(stringResource(R.string.mode_all), filter == null) { filterState.value = null }
                        Group.entries.filter { g -> exercises.any { it.group == g } }.forEach { FilterPill(groupName(it), filter == it) { filterState.value = it } }
                    }
                }
            }
            if (shown.isEmpty()) item("empty") {
                Words(stringResource(when (mode) {
                    Mode.ROUTINES -> if (routine == null) R.string.no_routines else R.string.empty_routine
                    Mode.FAVORITES -> R.string.no_favorites
                    else -> R.string.nothing_found
                }), column.padding(vertical = 16.dp))
            }

            @Composable fun Tile(e: Exercise, modifier: Modifier) = ExerciseTile(e.name, e.curve(), e.order.map { half(e.time(it)) }, cueLine(e), if (e.endless) null else "${e.reps}×", e.id == settings.lastExerciseId,
                e.id in lists.favorites, stringResource(R.string.favorite, e.name), stringResource(R.string.start_exercise, e.name), modifier,
                onPlay = { control.start(e.id) }, onStar = { repo.toggleFavorite(e.id) }, onClick = { openTimer(e.id) }, onLongClick = { menu = e })
            if (settings.exerciseView == ExerciseView.TILES) itemsIndexed(shown.chunked(2), key = { _, pair -> pair.first().id }) { _, pair ->
                Row(column.padding(bottom = 10.dp).height(IntrinsicSize.Max), Arrangement.spacedBy(10.dp)) {
                    pair.forEach { Tile(it, Modifier.weight(1f).fillMaxHeight()) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            } else items(shown, key = { it.id }) { e ->
                Box(column.padding(bottom = 10.dp)) {
                    ListRow(e.name, cueLine(e) + if (e.endless) "" else " · ${reps(e.reps)}", if (repo.isChanged(e.id)) stringResource(R.string.changed) else null, e.id == settings.lastExerciseId,
                        e.id in lists.favorites, stringResource(R.string.favorite, e.name), stringResource(R.string.start_exercise, e.name),
                        onPlay = { control.start(e.id) }, onStar = { repo.toggleFavorite(e.id) }, onClick = { openTimer(e.id) }, onLongClick = { menu = e })
                }
            }
            if (mode == Mode.ROUTINES && routine != null) item("edit") {
                Box(column.padding(bottom = 10.dp)) { TextAction(stringResource(R.string.edit_routine), { openRoutine(routine.id) }) }
            }
        }
    }

    menu?.let { e ->
        val delete = stringResource(R.string.delete)
        MenuDialog(e.name, buildList {
            add(stringResource(R.string.edit) to { openTimer(e.id) })
            add(stringResource(R.string.copy) to { openTimer(repo.copy(e.id).id) })
            if (repo.isOwn(e.id)) add(delete to { deleting = e })
        }, stringResource(R.string.cancel)) { menu = null }
    }
    deleting?.let { e ->
        AskDialog(stringResource(R.string.delete_title), stringResource(R.string.delete_text, e.name), stringResource(R.string.delete), stringResource(R.string.cancel),
            onYes = { repo.delete(e.id) }) { deleting = null }
    }
}
