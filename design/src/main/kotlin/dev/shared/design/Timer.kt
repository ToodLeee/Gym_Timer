package dev.shared.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

/** A part of a rep. [kind]: 0 lower, 1 hold, 2 lift, 3 count. [length] in steps, which may go through [range]. Height: 1 is the top. */
data class CurvePart(val kind: Int, val length: Int, val range: IntRange, val from: Float, val to: Float)

/** For lines and text. The color of the count block is too faint for them. */
@Composable internal fun phaseColor(kind: Int) = Color(Theme.tokens.run { if (kind == 3) quietText else phases[kind] })

/** The width in steps. Never less than a usual rep, so that short and long reps look different, and always three seconds of room to drag. */
internal fun curveSteps(total: Int) = maxOf(14, total + 6)

/** What dragging a point by [steps] makes of part [i], as long as everything fits into [width] steps. */
internal fun dragged(parts: List<CurvePart>, i: Int, start: Int, steps: Int, width: Int): Int {
    val others = parts.sumOf { it.length } - parts[i].length
    return (start + steps).coerceAtMost(width - others).coerceIn(parts[i].range)
}

private fun ends(parts: List<CurvePart>) = parts.runningFold(0) { at, p -> at + p.length }

private fun DrawScope.line(parts: List<CurvePart>, colors: List<Color>, steps: Int, edge: Float, width: Float) {
    val unit = (size.width - 2 * edge) / steps
    val at = ends(parts)
    fun place(x: Int, height: Float) = Offset(edge + x * unit, edge + (1 - height) * (size.height - 2 * edge))
    parts.forEachIndexed { i, p -> if (p.length > 0) drawLine(colors[i], place(at[i], p.from), place(at[i + 1], p.to), width, StrokeCap.Round) }
}

/** One rep as the path of the weight. Dragging the end of a part to the side changes its length; the later parts move along. */
@Composable fun RepCurve(parts: List<CurvePart>, label: String, modifier: Modifier = Modifier, onLength: (Int, Int) -> Unit) {
    val now by rememberUpdatedState(parts)
    val change by rememberUpdatedState(onLength)
    /** Stays the same during a drag, so that the line doesn't slip away under the finger. */
    var held by remember { mutableStateOf<Int?>(null) }
    val colors = parts.map { phaseColor(it.kind) }
    val behind = Color(Theme.tokens.background)
    Canvas(modifier.fillMaxWidth().height(156.dp).semantics { contentDescription = label }.pointerInput(Unit) {
        val edge = 18.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown()
            val steps = curveSteps(now.sumOf { it.length })
            val unit = (size.width - 2 * edge) / steps
            val far = ends(now).drop(1).map { abs(edge + it * unit - down.position.x) }
            if (far.min() > 32.dp.toPx()) return@awaitEachGesture
            // Only a move to the side, so that the page can still be scrolled from here.
            val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume() } ?: return@awaitEachGesture
            // Without a hold two points lie on each other: to the right belongs to the later one.
            val i = if (slop.position.x > down.position.x) far.lastIndexOf(far.min()) else far.indexOf(far.min())
            val start = now[i].length
            fun set(x: Float) {
                val new = dragged(now, i, start, ((x - down.position.x) / unit).roundToInt(), steps)
                if (new != now[i].length) change(i, new)
            }
            held = steps
            try {
                set(slop.position.x)
                horizontalDrag(slop.id) { it.consume(); set(it.position.x) }
            } finally { held = null }
        }
    }) {
        val edge = 18.dp.toPx()
        val steps = held ?: curveSteps(parts.sumOf { it.length })
        line(parts, colors, steps, edge, 6.dp.toPx())
        val at = ends(parts)
        val unit = (size.width - 2 * edge) / steps
        parts.forEachIndexed { i, p ->
            val point = Offset(edge + at[i + 1] * unit, edge + (1 - p.to) * (size.height - 2 * edge))
            drawCircle(behind, 14.dp.toPx(), point)
            drawCircle(colors[i], 11.dp.toPx(), point)
        }
    }
}

/** A phase with its time and a minus and a plus below. A null turns a button off. */
class PhaseStep(val kind: Int, val word: String, val time: String, val less: String, val more: String, val onLess: (() -> Unit)?, val onMore: (() -> Unit)?)

@Composable fun PhaseSteps(phases: List<PhaseStep>) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
    val look = Theme.look
    phases.forEach { p ->
        Column(Modifier.weight(1f).surface(look.button, Color(Theme.tokens.card), if (look.deco) BorderStroke(1.5.dp, look.outline) else null).padding(top = 10.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Words(p.word, size = 14, color = Color(Theme.tokens.quietText), maxLines = 1)
            Words(p.time, size = 26, display = true, color = phaseColor(p.kind), maxLines = 1)
            Row(Modifier.fillMaxWidth()) {
                PlainKey(Icons.Remove, p.less, p.onLess, Modifier.weight(1f))
                PlainKey(Icons.Add, p.more, p.onMore, Modifier.weight(1f))
            }
        }
    }
}

@Composable private fun PlainKey(icon: ImageVector, label: String, onClick: (() -> Unit)?, modifier: Modifier) =
    Box(modifier.height(48.dp).alpha(if (onClick != null) 1f else 0.35f).clip(Theme.look.small).clickable(onClick != null, role = Role.Button) { onClick?.invoke() }, Alignment.Center) {
        Icon(icon, label, Modifier.size(18.dp))
    }

/** Either a number of reps or no end. Both stay visible, so nothing moves when it changes. */
@Composable fun RepsLine(reps: String, endless: Boolean, untilStop: String, less: String, more: String, onLess: (() -> Unit)?, onMore: (() -> Unit)?, onCount: () -> Unit, onEndless: () -> Unit) {
    val look = Theme.look
    val shape = if (look.deco) look.pill else RoundedCornerShape(16.dp)
    @Composable fun half(on: Boolean) = Modifier.heightIn(min = 56.dp).clip(shape).background(if (on) look.quietOn else Color.Transparent)
    @Composable fun color(on: Boolean) = Color(if (on) Theme.tokens.text else Theme.tokens.quietText)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(if (look.deco) look.pill else look.button).background(Color(Theme.tokens.card)).padding(4.dp), Arrangement.spacedBy(4.dp)) {
        Row(Modifier.weight(1.2f).fillMaxHeight().then(half(!endless)), verticalAlignment = Alignment.CenterVertically) {
            PlainKey(Icons.Remove, less, onLess, Modifier.width(48.dp))
            Box(Modifier.weight(1f).heightIn(min = 56.dp).selectable(!endless, role = Role.RadioButton, onClick = onCount), Alignment.Center) {
                Words(reps, size = 17, weight = FontWeight.ExtraBold, color = color(!endless), align = TextAlign.Center)
            }
            PlainKey(Icons.Add, more, onMore, Modifier.width(48.dp))
        }
        Box(Modifier.weight(1f).fillMaxHeight().then(half(endless)).selectable(endless, role = Role.RadioButton, onClick = onEndless).padding(6.dp), Alignment.Center) {
            Words(untilStop, size = 15, weight = FontWeight.Bold, color = color(endless), align = TextAlign.Center)
        }
    }
}

@Composable fun StarKey(on: Boolean, label: String, onClick: (Boolean) -> Unit) =
    Box(Modifier.size(48.dp).clip(Theme.look.pill).toggleable(on, role = Role.Checkbox, onValueChange = onClick), Alignment.Center) {
        Icon(if (on) Icons.StarFilled else Icons.Star, label, Modifier.size(22.dp), Color(if (on) Theme.tokens.group3 else Theme.tokens.quietText))
    }

/** Smaller, if the widest of [texts] needs more than [width]. */
@Composable private fun TextStyle.fitting(texts: List<AnnotatedString>, width: Dp): TextStyle {
    val measurer = rememberTextMeasurer()
    val needed = texts.maxOf { measurer.measure(it, this, softWrap = false).size.width }
    // Some margin: a word that fits exactly can still break.
    val room = with(LocalDensity.current) { (width - 3.dp).toPx() }
    return if (needed <= room) this else copy(fontSize = fontSize * (room / needed).coerceAtLeast(0.6f))
}

/** An exercise with its curve, one of two side by side. [times] in the order of [parts], [line] is read aloud instead of them. [last]: used last. */
@Composable fun ExerciseTile(
    name: String, parts: List<CurvePart>, times: List<String>, line: String, extra: String?, last: Boolean, star: Boolean, starLabel: String, play: String,
    modifier: Modifier, onPlay: () -> Unit, onStar: (Boolean) -> Unit, onClick: () -> Unit, onLongClick: () -> Unit,
) {
    val look = Theme.look
    val colors = parts.map { phaseColor(it.kind) }
    /** Half of the column without its margins, the gap and the margins of the tile. */
    val room = ((columnWidth() - 32 - 10) / 2 - 20).dp
    Column(modifier.surface(look.card, Color(Theme.tokens.card), if (look.deco) BorderStroke(1.5.dp, look.outline) else null)
        .combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick).padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 12.dp), Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth()) {
            Text(name, Modifier.weight(1f).padding(top = 12.dp), style = wordStyle(17f, FontWeight.Bold, true).fitting(name.split(' ').map(::AnnotatedString), room - 48.dp), maxLines = 3, overflow = TextOverflow.Ellipsis)
            StarKey(star, starLabel, onStar)
        }
        Column {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Canvas(Modifier.weight(1f).height(46.dp)) { line(parts, colors, parts.sumOf { it.length }, 4.dp.toPx(), 4.dp.toPx()) }
                PlayKey(play, last, onPlay)
            }
            // Must stay on one line, even with a large font.
            val text = buildAnnotatedString {
                times.forEachIndexed { i, time -> if (i > 0) append("\u2002"); withStyle(SpanStyle(colors[i])) { append(time) } }
                if (extra != null) append("\u2002$extra")
            }
            Text(text, Modifier.padding(top = 6.dp).clearAndSetSemantics { contentDescription = line }, style = wordStyle(14f, FontWeight.ExtraBold, false).fitting(listOf(text), room), maxLines = 1, softWrap = false)
        }
    }
}

/** [last]: this one was used last, so the headphone button starts it. */
@Composable internal fun PlayKey(label: String, last: Boolean, onClick: () -> Unit) =
    Box(Modifier.size(48.dp).clip(Theme.look.pill).background(if (last) Color(Theme.tokens.main) else Theme.look.field).clickable(role = Role.Button, onClick = onClick), Alignment.Center) {
        Icon(Icons.Play, label, Modifier.size(18.dp), if (last) Color(Theme.tokens.onMain) else Theme.look.playMark)
    }

/** One entry of a list to choose several from. */
@Composable fun CheckRow(text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val look = Theme.look
    val t = Theme.tokens
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).surface(look.card, Color(t.card), if (look.deco) BorderStroke(1.5.dp, look.outline) else null).toggleable(on, role = Role.Checkbox, onValueChange = onChange)
        .padding(horizontal = 18.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Words(text, Modifier.weight(1f), size = 17)
        Box(Modifier.size(28.dp).surface(RoundedCornerShape(if (look.deco) 0.dp else 9.dp), if (on) Color(t.main) else Color.Transparent, BorderStroke(2.dp, Color(if (on) t.main else t.quietText))), Alignment.Center) {
            if (on) Icon(Icons.Check, null, Modifier.size(18.dp), Color(t.onMain))
        }
    }
}
