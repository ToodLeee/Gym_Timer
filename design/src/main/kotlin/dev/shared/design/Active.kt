package dev.shared.design

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// The running set

/**
 * The running set in two halves: what to do now, and below it the path and the buttons. A plain color, or in Deco
 * a sunrise above a dark ground. Sideways the halves stand side by side.
 */
@Composable fun Backdrop(upper: @Composable ColumnScope.() -> Unit, lower: @Composable ColumnScope.() -> Unit) {
    val t = Theme.tokens
    val look = Theme.look
    val density = LocalDensity.current
    // The words are huge already. Without this limit the largest font size would push Stop off the screen.
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.15f))) {
        val sun = if (look.deco) Modifier.clipToBounds().drawBehind { rays(RAY) } else Modifier
        val top = @Composable { modifier: Modifier, inset: Modifier ->
            CompositionLocalProvider(LocalContentColor provides Color(t.activeText)) {
                Box(modifier.background(Color(t.activeBackground)).then(sun).then(inset), Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = 480.dp).fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally, upper)
                }
            }
        }
        val bottom = @Composable { modifier: Modifier, landscape: Boolean ->
            CompositionLocalProvider(LocalContentColor provides look.onLower) {
                Box(modifier.background(look.lower).then(if (look.deco && !landscape) Modifier.drawBehind { horizon() } else Modifier), Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = 480.dp).fillMaxSize().padding(start = 24.dp, end = 24.dp, top = if (look.deco && !landscape) 40.dp else 12.dp, bottom = 12.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally, lower)
                }
            }
        }
        val insets = WindowInsets.safeDrawing
        if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) Row(Modifier.fillMaxSize()) {
            top(Modifier.weight(1f).fillMaxHeight(), Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)))
            Column(Modifier.weight(1f).fillMaxHeight().background(look.lower).windowInsetsPadding(insets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))) { bottom(Modifier.fillMaxSize(), true) }
        } else Column(Modifier.fillMaxSize()) {
            top(Modifier.weight(1.14f).fillMaxWidth(), Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Top)))
            Column(Modifier.weight(1f).background(look.lower).windowInsetsPadding(insets.only(WindowInsetsSides.Bottom))) { bottom(Modifier.fillMaxSize(), false) }
        }
    }
}

/** Colors of quiet text in the lower half. */
val lowerQuiet: Color @Composable get() = Theme.look.lowerQuiet

/** What runs, at the top. */
@Composable fun StatePill(text: String) {
    val look = Theme.look
    Row(Modifier.clip(look.pill).background(look.activePill).padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        if (look.deco) Diamond(look.onActivePill, 8.dp) else Box(Modifier.size(8.dp).clip(CircleShape).background(look.onActivePill))
        Words(text, size = 15, weight = FontWeight.Bold, color = look.onActivePill, maxLines = 1)
    }
}

/** The word that can be read from the bench, with a line above and one below. In Deco they stand in a frame. */
@Composable fun BigWord(text: String, above: String? = null, below: String? = null, largest: Int = 116) {
    val look = Theme.look
    val t = Theme.tokens
    val frame = if (look.deco) Modifier.surface(look.bigButton, Color(t.activeText)).padding(4.dp).surface(look.bigButton, Color(t.activeText), BorderStroke(2.dp, Color(t.activeBackground)))
        .padding(horizontal = 18.dp, vertical = 12.dp) else Modifier
    val quiet = if (look.deco) Color(t.main) else Color(t.activeQuiet)
    Column(Modifier.fillMaxWidth().then(frame), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        if (above != null) Words(above, size = 32, display = !look.deco, color = if (look.deco) quiet else Color(t.activeText), align = TextAlign.Center)
        // The lines around it get their room first.
        Box(Modifier.weight(1f, fill = false)) { FitWords(text, largest, 48, if (look.deco) Color(t.text) else Color(t.activeText), TextAlign.Center) }
        if (below != null) Words(below, size = 22, color = quiet, align = TextAlign.Center)
    }
}

/** Without the empty space that a font keeps above and below its letters: in huge words that is a lot. */
private val tight = TextStyle(lineHeight = 0.96.em, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None))

/** One line, as large as the width and the height allow, between [largest] and [smallest]. */
@Composable fun FitWords(text: String, largest: Int, smallest: Int, color: Color, align: TextAlign, display: Boolean = true, hideIfTooSmall: Boolean = false) =
    BoxWithConstraints(Modifier.fillMaxWidth(), if (align == TextAlign.Center) Alignment.Center else Alignment.CenterStart) {
        val measurer = rememberTextMeasurer()
        val sizes = largest downTo smallest step if (largest > 40) 4 else 1
        val styles = sizes.map { size -> wordStyle(size.toFloat(), FontWeight.Bold, display).let { if (largest > 40) it.merge(tight) else it } }
        val fits = styles.firstOrNull { measurer.measure(text, it, softWrap = false).size.let { s -> s.width <= constraints.maxWidth && s.height <= constraints.maxHeight } }
        if (fits != null || !hideIfTooSmall) Text(text, color = color, style = fits ?: styles.last(), textAlign = align, softWrap = fits == null)
    }

/** One mark per rep or second, filled up to the current one. [lower]: on the lower half of the screen. */
@Composable fun Dots(done: Int, total: Int, lower: Boolean = false) {
    val look = Theme.look
    if (total < 2) return
    val on = if (look.deco && lower) Color(Theme.tokens.main) else look.markOn
    if (look.deco && total <= 12) Row(Modifier.heightIn(min = 20.dp), Arrangement.spacedBy(13.dp), Alignment.CenterVertically) { repeat(total) { Diamond(on, 13.dp, filled = it < done) } }
    else Row(Modifier.fillMaxWidth(0.85f), Arrangement.spacedBy(if (total > 15) 2.dp else 5.dp)) {
        repeat(total) { Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(if (it < done) on else if (look.deco) on.copy(alpha = 0.25f) else look.markOff)) }
    }
}

/**
 * The path of the weight during one rep. Points are (part of the rep, height), both from 0 to 1; [now] is the part that is over.
 * [now] is read while drawing, so a new frame doesn't build the screen anew.
 */
@Composable fun WeightPath(turns: List<Offset>, beats: List<Offset>, modifier: Modifier, now: () -> Float) {
    val look = Theme.look
    Canvas(modifier) {
        val edge = 17.dp.toPx()
        fun place(p: Offset) = Offset(edge + p.x * (size.width - 2 * edge), edge + (1 - p.y) * (size.height - 2 * edge))
        val part = now().coerceIn(0f, 1f)
        val next = turns.indexOfFirst { it.x > part }.takeIf { it > 0 } ?: turns.lastIndex
        val (a, b) = turns[next - 1] to turns[next]
        val ball = Offset(part, a.y + (b.y - a.y) * ((part - a.x) / (b.x - a.x)).coerceIn(0f, 1f))
        turns.zipWithNext().forEach { (p, q) -> drawLine(look.pathLeft, place(p), place(q), 4.dp.toPx(), StrokeCap.Round) }
        beats.forEach { drawCircle(look.pathDots, 4.5.dp.toPx(), place(it)) }
        turns.drop(1).dropLast(1).forEach { drawCircle(look.pathDots, 8.dp.toPx(), place(it)) }
        (turns.take(next) + ball).zipWithNext().forEach { (p, q) -> drawLine(look.pathDone, place(p), place(q), 7.dp.toPx(), StrokeCap.Round) }
        drawCircle(look.pathDone, 17.dp.toPx(), place(ball))
    }
}

private val RAY = Color(0xFFD3A544)
private val BRASS = Color(0xFFE2B95B)
private val DARK = Color(0xFF071D1A)

/** Rays from the middle of the lower edge. */
internal fun DrawScope.rays(color: Color) {
    val center = Offset(size.width / 2, size.height)
    val far = hypot(size.width / 2, size.height)
    val rays = 31
    for (i in 0 until rays step 2) {
        fun edge(n: Int) = (PI + PI * n / rays).let { Offset(center.x + far * cos(it).toFloat(), center.y + far * sin(it).toFloat()) }
        drawPath(Path().apply { moveTo(center.x, center.y); edge(i).let { lineTo(it.x, it.y) }; edge(i + 1).let { lineTo(it.x, it.y) }; close() }, color)
    }
}

private fun DrawScope.horizon() {
    drawRect(DARK, size = Size(size.width, 5.dp.toPx()))
    val half = minOf(size.width / 2 - 40.dp.toPx(), 155.dp.toPx())
    listOf(half to 15.dp, half * 0.65f to 26.dp).forEach { (w, y) ->
        drawLine(BRASS, Offset(size.width / 2 - w, y.toPx()), Offset(size.width / 2 + w, y.toPx()), 2.5.dp.toPx())
    }
}
