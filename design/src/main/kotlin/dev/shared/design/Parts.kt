package dev.shared.design

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Text in the active design. [display] is for titles, names and large numbers. */
@Composable fun Words(
    text: String, modifier: Modifier = Modifier, size: Int = 16, weight: FontWeight = FontWeight.SemiBold,
    color: Color = LocalContentColor.current, display: Boolean = false, align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE,
) = Text(text, modifier, color, style = wordStyle(size.toFloat(), weight, display), textAlign = align, maxLines = maxLines, overflow = TextOverflow.Ellipsis)

@Composable internal fun wordStyle(size: Float, weight: FontWeight, display: Boolean): TextStyle {
    val look = Theme.look
    return if (display) TextStyle(fontFamily = look.display, fontWeight = look.displayWeight, fontSize = size.sp,
        letterSpacing = if (look.deco) 0.em else (-0.03).em, lineHeight = 1.12.em)
    else TextStyle(fontFamily = look.body, fontWeight = weight, fontSize = (size * look.bodyScale).sp, lineHeight = 1.35.em)
}

@Composable private fun capitals() = wordStyle(13f, FontWeight.ExtraBold, false).copy(letterSpacing = if (Theme.look.deco) 0.16.em else 0.08.em)

/** Two thin lines. */
@Composable private fun Rule(color: Color, modifier: Modifier) = Column(modifier, Arrangement.spacedBy(2.dp)) {
    repeat(2) { Box(Modifier.fillMaxWidth().height(1.dp).background(color)) }
}

@Composable internal fun Diamond(color: Color, size: Dp = 6.dp, filled: Boolean = true) =
    Box(Modifier.size(size).rotate(45f).then(if (filled) Modifier.background(color) else Modifier.border(2.dp, color)))

internal fun Modifier.surface(shape: Shape, color: Color, border: BorderStroke? = null) =
    (if (border != null) border(border, shape) else this).clip(shape).background(color)

@Composable fun CardFrame(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val look = Theme.look
    Column(modifier.fillMaxWidth().surface(look.card, Color(Theme.tokens.card), if (look.deco) BorderStroke(1.5.dp, look.outline) else null)
        .padding(horizontal = 16.dp, vertical = 12.dp), content = content)
}

/** The large card on top of a list: a small heading, a name, a line below it, facts and one button. */
@Composable fun HighlightCard(label: String, name: String, line: String, facts: List<String>, button: String, onButton: () -> Unit, onClick: () -> Unit, onLongClick: () -> Unit) {
    val look = Theme.look
    val center = if (look.deco) Alignment.CenterHorizontally else Alignment.Start
    Column(
        Modifier.fillMaxWidth().surface(look.bigCard, look.highlightCard, look.highlightBorder?.let { BorderStroke(if (look.deco) 2.dp else 1.dp, it) })
            .then(if (look.deco) Modifier.drawBehind { rays(Color(0xFF1C4A43)) } else Modifier)
            .combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick).padding(20.dp),
        Arrangement.spacedBy(8.dp), center) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            if (look.deco) { Rule(look.highlightLabel, Modifier.weight(1f)); Diamond(look.highlightLabel) }
            Text(label.uppercase(), color = look.highlightLabel, style = capitals())
            if (look.deco) { Diamond(look.highlightLabel); Rule(look.highlightLabel, Modifier.weight(1f)) }
        }
        FitWords(name, 44, 24, look.highlightName, if (look.deco) TextAlign.Center else TextAlign.Start)
        Words(line, color = look.highlightQuiet, weight = if (look.deco) FontWeight.SemiBold else FontWeight.Medium, align = if (look.deco) TextAlign.Center else null)
        if (look.deco) Words(facts.joinToString(" · "), size = 15, weight = FontWeight.Normal, color = Color(Theme.tokens.quietText), align = TextAlign.Center)
        else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            facts.forEach { Box(Modifier.clip(look.pill).background(look.highlightChip).padding(horizontal = 11.dp, vertical = 5.dp)) { Words(it, size = 14, weight = FontWeight.Bold, color = Color(0xFFF2F4F7)) } }
        }
        Spacer(Modifier.height(4.dp))
        ButtonBox(onButton, 60.dp, look.button, look.highlightButton, look.onHighlightButton) {
            Icon(Icons.Play, null, Modifier.size(20.dp))
            Words(button, size = 20, weight = FontWeight.ExtraBold)
        }
    }
}

@Composable internal fun ButtonBox(
    onClick: () -> Unit, height: Dp, shape: Shape, color: Color, onColor: Color, modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true, border: BorderStroke? = null, content: @Composable () -> Unit,
) = CompositionLocalProvider(LocalContentColor provides onColor) {
    Row(
        modifier.heightIn(min = height).alpha(if (enabled) 1f else 0.45f).surface(shape, color, border)
            .clickable(enabled, role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { content() }
}

@Composable fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth(), icon: ImageVector? = null, enabled: Boolean = true) =
    ButtonBox(onClick, 54.dp, Theme.look.button, Color(Theme.tokens.main), Color(Theme.tokens.onMain), modifier, enabled) {
        if (icon != null) Icon(icon, null, Modifier.size(18.dp))
        Words(text, size = 17, weight = FontWeight.Bold, align = TextAlign.Center)
    }

/** For the second choice. */
@Composable fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) =
    ButtonBox(onClick, 54.dp, Theme.look.button, Color.Transparent, LocalContentColor.current, modifier, border = BorderStroke(2.dp, LocalContentColor.current)) {
        Words(text, size = 16, weight = FontWeight.Bold, align = TextAlign.Center)
    }

/** The largest one: Stop. */
@Composable fun ActionButton(text: String, icon: ImageVector, onClick: () -> Unit) =
    ButtonBox(onClick, 104.dp, Theme.look.bigButton, Color(Theme.tokens.action), Color(Theme.tokens.onAction)) {
        Icon(icon, null, Modifier.size(28.dp))
        Words(text, size = 30, weight = FontWeight.ExtraBold)
    }

/** A quiet button without a frame. */
@Composable fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) =
    Box(modifier.heightIn(min = 48.dp).clip(Theme.look.small).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 8.dp), Alignment.Center) {
        Words(text, size = 15, weight = FontWeight.Bold, color = color)
    }

@Composable fun IconAction(icon: ImageVector, label: String, onClick: () -> Unit, filled: Boolean = false) {
    val t = Theme.tokens
    Box(Modifier.size(48.dp).clip(Theme.look.pill).background(if (filled) Color(t.main) else Color.Transparent)
        .clickable(role = Role.Button, onClick = onClick), Alignment.Center) {
        Icon(icon, label, Modifier.size(24.dp), if (filled) Color(t.onMain) else LocalContentColor.current)
    }
}

/** [group]: 1 to 3, one of the colors for groups. */
@Composable private fun GroupIcon(icon: ImageVector, group: Int) {
    val t = Theme.tokens
    val (color, tile) = when (group) { 1 -> t.group1 to 0; 2 -> t.group2 to 2; else -> t.group3 to 1 }
    if (Theme.look.deco) Icon(icon, null, Modifier.padding(horizontal = 4.dp).size(20.dp), Color(color))
    else Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Color(t.phases[tile])), Alignment.Center) { Icon(icon, null, Modifier.size(16.dp), Color(t.onPhases[tile])) }
}

@Composable fun GroupHead(icon: ImageVector, text: String, group: Int) {
    val t = Theme.tokens
    val color = Color(when (group) { 1 -> t.group1; 2 -> t.group2; else -> t.group3 })
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        GroupIcon(icon, group)
        Text(text.uppercase(), Modifier.semantics { heading() }, color, style = capitals())
        if (Theme.look.deco) Rule(color, Modifier.weight(1f))
    }
}

/** A label and its value on a chip. [own]: the value differs from the usual one. */
@Composable fun ValueRow(label: String, value: String, own: Boolean = false, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(Theme.look.small).clickable(role = Role.Button, onClick = onClick), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        val t = Theme.tokens
        Words(label, Modifier.weight(1f))
        Box(Modifier.widthIn(max = 230.dp).clip(Theme.look.small).background(if (own) Color(t.main) else Theme.look.chip).padding(horizontal = 10.dp, vertical = 5.dp)) {
            Words(value, size = 15, weight = FontWeight.Bold, color = if (own) Color(t.onMain) else Theme.look.onChip)
        }
    }

@Composable fun SwitchRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(on, role = Role.Switch, onValueChange = onChange), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        val look = Theme.look
        val x by animateDpAsState(if (on) 25.dp else 3.dp, label = "switch")
        Words(label, Modifier.weight(1f))
        Box(Modifier.size(52.dp, 30.dp).clip(if (look.deco) look.small else CircleShape).background(if (on) Color(Theme.tokens.switchOn) else look.switchOff)) {
            Box(Modifier.offset(x, 3.dp).size(24.dp), Alignment.Center) {
                if (look.deco) Diamond(if (on) look.thumbOn else look.thumbOff, 15.dp)
                else Box(Modifier.fillMaxSize().clip(CircleShape).background(if (on) look.thumbOn else look.thumbOff))
            }
        }
    }

/** A number with a minus and a plus. A null turns the button off. [onLabel] makes the label a button. */
@Composable fun StepperRow(
    label: String, value: String, less: String, more: String, onLess: (() -> Unit)?, onMore: (() -> Unit)?,
    dot: Color? = null, icon: ImageVector? = null, onLabel: (() -> Unit)? = null,
) = Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
    Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(Theme.look.small).then(if (onLabel != null) Modifier.clickable(role = Role.Button, onClick = onLabel) else Modifier),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        if (dot != null) { if (Theme.look.deco) Box(Modifier.padding(horizontal = 3.dp)) { Diamond(dot, 10.dp) } else Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(dot)) }
        if (icon != null) GroupIcon(icon, 3)
        Words(label)
    }
    StepKey(Icons.Remove, less, onLess)
    Words(value, Modifier.widthIn(min = 62.dp), size = 18, display = true, color = Color(Theme.tokens.main), align = TextAlign.Center)
    StepKey(Icons.Add, more, onMore)
}

@Composable private fun StepKey(icon: ImageVector, label: String, onClick: (() -> Unit)?) =
    Box(Modifier.size(48.dp).padding(2.dp).alpha(if (onClick != null) 1f else 0.35f).clip(if (Theme.look.deco) Theme.look.pill else RoundedCornerShape(14.dp)).background(Theme.look.field)
        .clickable(onClick != null, role = Role.Button) { onClick?.invoke() }, Alignment.Center) { Icon(icon, label, Modifier.size(16.dp)) }

/** 10 to 100 percent in steps of 10: tap or drag. */
@Composable fun PercentRow(label: String, percent: Int, onChange: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        val main = Color(Theme.tokens.main)
        val rest = Theme.look.switchOff
        val shown by rememberUpdatedState(percent)
        val change by rememberUpdatedState(onChange)
        Words(label, Modifier.widthIn(min = 66.dp))
        Canvas(Modifier.weight(1f).height(48.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(percent.toFloat(), 10f..100f, 8)
                setProgress { v -> change((v / 10).roundToInt().coerceIn(1, 10) * 10); true }
            }
            .pointerInput(Unit) {
                fun set(x: Float) {
                    val edge = 9.dp.toPx()
                    val new = 10 + (((x - edge) / (size.width - 2 * edge)).coerceIn(0f, 1f) * 9).roundToInt() * 10
                    if (new != shown) change(new)
                }
                awaitEachGesture {
                    // Only a tap or a move to the side, so that the page can still be scrolled from here.
                    val down = awaitFirstDown()
                    val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume(); set(c.position.x) }
                    if (slop != null) horizontalDrag(slop.id) { it.consume(); set(it.position.x) }
                    else if (currentEvent.changes.none { it.isConsumed || it.pressed }) set(down.position.x)
                }
            }) {
            val edge = 9.dp.toPx()
            val x = edge + (size.width - 2 * edge) * (percent - 10) / 90f
            val y = size.height / 2
            drawLine(rest, Offset(edge, y), Offset(size.width - edge, y), 6.dp.toPx(), StrokeCap.Round)
            drawLine(main, Offset(edge, y), Offset(x, y), 6.dp.toPx(), StrokeCap.Round)
            drawCircle(main, edge, Offset(x, y))
        }
        Words("$percent %", Modifier.widthIn(min = 62.dp), size = 17, display = true, color = main, align = TextAlign.End)
    }

/** Two or more choices side by side. */
@Composable fun Choice(options: List<String>, selected: Int, onSelect: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth().clip(if (Theme.look.deco) Theme.look.pill else Theme.look.button).background(Theme.look.track).padding(4.dp), Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, label -> Segment(label, i == selected, Modifier.weight(1f)) { onSelect(i) } }
    }

@Composable private fun Segment(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = Theme.tokens
    Box(modifier.heightIn(min = 48.dp).clip(if (Theme.look.deco) Theme.look.pill else RoundedCornerShape(16.dp)).background(if (on) Color(t.main) else Color.Transparent)
        .selectable(on, role = Role.RadioButton, onClick = onClick).padding(6.dp), Alignment.Center) {
        Words(label, size = 15, weight = FontWeight.Bold, color = Color(if (on) t.onMain else t.quietText), align = TextAlign.Center)
    }
}

/** At the bottom of the main screens. */
@Composable fun TabBar(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val look = Theme.look
    Column(Modifier.fillMaxWidth().background(look.tabs), horizontalAlignment = Alignment.CenterHorizontally) {
        if (look.deco) Rule(Color(Theme.tokens.main), Modifier.fillMaxWidth()) else Box(Modifier.fillMaxWidth().height(1.dp).background(look.outline))
        Row(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)).widthIn(max = 480.dp).fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.spacedBy(8.dp)) {
            // At the largest font sizes a tab name would break in the middle of the word.
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(columnWidth() / 330f))) {
                tabs.forEachIndexed { i, tab -> Segment(tab, i == selected, Modifier.weight(1f)) { onSelect(i) } }
            }
        }
    }
}

/** One of several filters in a row. */
@Composable fun FilterPill(text: String, on: Boolean, onClick: () -> Unit) {
    val t = Theme.tokens
    val look = Theme.look
    Box(Modifier.heightIn(min = 48.dp).clip(look.pill).background(if (on) Color(t.main) else look.filter).selectable(on, role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 16.dp), Alignment.Center) {
        Words(text, size = 15, weight = FontWeight.Bold, color = if (on) Color(t.onMain) else look.onFilter)
    }
}

/** One entry of a list: name, a quiet line, an optional small label and a round play button. */
@Composable fun ListRow(name: String, line: String, tag: String?, play: String, onPlay: () -> Unit, onClick: () -> Unit, onLongClick: () -> Unit) {
    val look = Theme.look
    val t = Theme.tokens
    Row(Modifier.fillMaxWidth().surface(look.card, Color(t.card), if (look.deco) BorderStroke(1.5.dp, look.outline) else null)
        .combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick).padding(start = 18.dp, end = 13.dp, top = 11.dp, bottom = 11.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) {
            Words(name, size = 18, display = true)
            Words(line, size = 14, weight = FontWeight.Medium, color = Color(t.quietText))
            if (tag != null) Words(tag, size = 12, weight = FontWeight.Bold, color = Color(t.group3))
        }
        Box(Modifier.size(48.dp).clip(look.pill).background(look.field).clickable(role = Role.Button, onClick = onPlay), Alignment.Center) {
            Icon(Icons.Play, play, Modifier.size(18.dp), look.playMark)
        }
    }
}

/** A button that plays a sound: what it means, and below it how it sounds. */
@Composable fun SoundButton(text: String, detail: String, modifier: Modifier, onClick: () -> Unit) {
    val look = Theme.look
    Row(modifier.heightIn(min = 56.dp).clip(if (look.deco) look.pill else RoundedCornerShape(16.dp)).background(look.field).clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Icon(Icons.Play, null, Modifier.size(14.dp), Color(Theme.tokens.main))
        Column {
            Words(text, size = 15, weight = FontWeight.Bold)
            Words(detail, size = 12, weight = FontWeight.Medium, color = Color(Theme.tokens.quietText))
        }
    }
}

/** One sentence at the top of a screen. The times in it stand out, the last one most. */
@Composable fun SummaryCard(text: String) {
    val look = Theme.look
    val times = Regex("""[\d.]+ (min|s)\b( [\d.]+ s\b)?""").findAll(text).toList()
    Box(Modifier.fillMaxWidth().surface(look.button, look.summary).padding(horizontal = 16.dp, vertical = 12.dp), if (look.deco) Alignment.Center else Alignment.CenterStart) {
        Text(buildAnnotatedString {
            append(text.replace(Regex("""(?<=\d) (?=s\b|min\b)"""), "\u00A0"))   // a number stays with its unit
            times.forEach { addStyle(SpanStyle(if (it === times.last()) look.summaryTotal else look.summaryNumber, fontWeight = FontWeight.ExtraBold), it.range.first, it.range.last + 1) }
        }, color = look.onSummary, style = wordStyle(16f, FontWeight.Medium, false), textAlign = if (look.deco) TextAlign.Center else null)
    }
}

/** One block per phase, as wide as its time. */
@Composable fun PhaseBar(parts: List<Triple<String, Int, Int>>) =
    Row(Modifier.fillMaxWidth().height(40.dp).clip(if (Theme.look.deco) RoundedCornerShape(0.dp) else RoundedCornerShape(12.dp)), Arrangement.spacedBy(3.dp)) {
        val t = Theme.tokens
        parts.forEach { (label, time, color) ->
            Box(Modifier.weight(time.toFloat()).fillMaxHeight().clip(RoundedCornerShape(if (Theme.look.deco) 0.dp else 3.dp)).background(Color(t.phases[color])), Alignment.Center) {
                FitWords(label, 14, 8, Color(t.onPhases[color]), TextAlign.Center, display = false, hideIfTooSmall = true)
            }
        }
    }

@Composable fun Note(text: String) = Words(text, Modifier.padding(top = 6.dp), size = 14, color = Color(Theme.tokens.group3))
