package dev.reptempo.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.reptempo.app.R
import dev.reptempo.app.data.Repo
import dev.reptempo.app.domain.CUSTOM_ID
import dev.reptempo.app.domain.Mode
import dev.reptempo.app.domain.VoiceInfo
import dev.reptempo.app.play.SetControl
import dev.reptempo.app.play.SetState
import dev.reptempo.app.ui.editor.EditorScreen
import dev.reptempo.app.ui.options.SettingsScreen
import dev.reptempo.app.ui.options.SoundsScreen
import dev.reptempo.app.ui.run.RunScreen
import dev.reptempo.app.ui.timers.RoutineScreen
import dev.reptempo.app.ui.timers.TimerScreen
import dev.reptempo.app.ui.timers.TimersScreen
import dev.shared.design.IconAction
import dev.shared.design.Icons
import dev.shared.design.TabBar
import dev.shared.design.Theme
import dev.shared.design.Words

/** The three tabs, one exercise or routine above them, and above everything the set. [onOpen] hears which timer is on the screen. */
@Composable fun Host(repo: Repo, control: SetControl, voices: List<VoiceInfo>, onOpen: (String?) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var timer by rememberSaveable { mutableStateOf<String?>(null) }
    /** The full editor of [timer]. */
    var details by rememberSaveable { mutableStateOf(false) }
    var routine by rememberSaveable { mutableStateOf<String?>(null) }
    val lists by repo.lists.collectAsStateWithLifecycle()
    val state by control.state.collectAsStateWithLifecycle()
    val saved = rememberSaveableStateHolder()
    val onScreen = timer ?: CUSTOM_ID.takeIf { tab == 0 && routine == null && lists.mode == Mode.CUSTOM }
    LaunchedEffect(onScreen) { onOpen(onScreen) }

    if (state !is SetState.Idle) return RunScreen(control, onClose = control::close)
    val open = timer
    if (open != null) {
        val back = { if (details) details = false else timer = null; control.quiet() }
        BackHandler(onBack = back)
        return if (details) EditorScreen(open, repo, control, voices, back) else TimerScreen(open, repo, control, onDetails = { details = true }, onBack = back)
    }
    routine?.let {
        val back = { routine = null }
        BackHandler(onBack = back)
        return RoutineScreen(it, repo, back)
    }
    BackHandler(tab != 0) { tab = 0 }
    Column(Modifier.fillMaxSize().background(Color(Theme.tokens.background))) {
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) {
            saved.SaveableStateProvider(tab) {
                when (tab) {
                    0 -> TimersScreen(repo, control, openTimer = { timer = it }, openRoutine = { routine = it })
                    1 -> SoundsScreen(repo, control, voices)
                    else -> SettingsScreen(repo)
                }
            }
        }
        TabBar(listOf(stringResource(R.string.tab_timers), stringResource(R.string.tab_sounds), stringResource(R.string.tab_settings)), tab) { tab = it; control.quiet() }
    }
}

/** Nothing scrolls behind the clock. */
@Composable fun Modifier.belowStatusBar() = windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))

/** One centered, scrolling column of at most 480 dp. [bottom] stays in place below it. */
@Composable fun Page(
    title: String, onBack: (() -> Unit)? = null, action: @Composable RowScope.() -> Unit = {}, bottom: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) = Column(Modifier.fillMaxSize().background(Color(Theme.tokens.background)).belowStatusBar().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
        .windowInsetsPadding(WindowInsets.safeDrawing.only(if (bottom == null) WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom else WindowInsetsSides.Horizontal)),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
            TitleRow(title, onBack, action)
            content()
        }
    }
    if (bottom != null) Row(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).widthIn(max = 480.dp).fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(10.dp), content = bottom)
}

@Composable fun TitleRow(title: String, onBack: (() -> Unit)?, action: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        if (onBack != null) IconAction(Icons.Back, stringResource(R.string.back), onBack)
        Words(title, Modifier.weight(1f).semantics { heading() }, size = if (onBack != null) 26 else 30, display = true)
        action()
    }
