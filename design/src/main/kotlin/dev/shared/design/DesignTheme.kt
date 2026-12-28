package dev.shared.design

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** What a design changes beyond its [Tokens]: fonts, shapes and the finer colors of the drawings. */
internal data class Look(
    val display: FontFamily, val body: FontFamily,
    /** Jost runs smaller than the other two. */
    val bodyScale: Float,
    val displayWeight: FontWeight,
    val card: Shape, val bigCard: Shape, val button: Shape, val bigButton: Shape, val small: Shape, val pill: Shape,
    val outline: Color, val field: Color, val switchOff: Color, val thumbOn: Color, val thumbOff: Color,
    val chip: Color, val onChip: Color, val track: Color, val tabs: Color, val filter: Color, val onFilter: Color, val playMark: Color,
    val highlightCard: Color, val highlightBorder: Color?, val highlightLabel: Color, val highlightName: Color, val highlightQuiet: Color,
    val highlightChip: Color, val highlightButton: Color, val onHighlightButton: Color,
    val summary: Color, val onSummary: Color, val summaryNumber: Color, val summaryTotal: Color,
    val activePill: Color, val onActivePill: Color, val markOn: Color, val markOff: Color,
    /** The lower half of the running set: text, and the path of the weight. */
    val lower: Color, val onLower: Color, val lowerQuiet: Color, val pathDone: Color, val pathLeft: Color, val pathDots: Color,
    /** Stepped frames, rules beside headings and the sunrise. */
    val deco: Boolean,
)

@OptIn(ExperimentalTextApi::class)
private fun family(resource: Int) = FontFamily(listOf(400, 500, 600, 700, 800).map {
    Font(resource, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
})

private val Inter = family(R.font.inter)
private val Manrope = family(R.font.manrope)
private val Jost = family(R.font.jost)
private val Limelight = FontFamily(Font(R.font.limelight))

private val SignalLook = Look(
    Inter, Inter, 1f, FontWeight.ExtraBold,
    card = RoundedCornerShape(22.dp), bigCard = RoundedCornerShape(28.dp), button = RoundedCornerShape(20.dp), bigButton = RoundedCornerShape(30.dp), small = RoundedCornerShape(12.dp), pill = CircleShape,
    outline = Color(0xFFE3E6EB), field = Color(0xFFEEF0F3), switchOff = Color(0xFF8A929D), thumbOn = Color.White, thumbOff = Color.White,
    chip = Color(0xFFEEF0F3), onChip = Color(0xFF14171C), track = Color(0xFFEEF0F3), tabs = Color.White, filter = Color.White, onFilter = Color(0xFF5B6470), playMark = Color(0xFF14171C),
    highlightCard = Color(0xFF14171C), highlightBorder = null, highlightLabel = Color(0xFFFFB59E), highlightName = Color.White, highlightQuiet = Color(0xFFC9CED6),
    highlightChip = Color(0xFF2A2F37), highlightButton = Color(0xFFD4380D), onHighlightButton = Color.White,
    summary = Color(0xFF14171C), onSummary = Color.White, summaryNumber = Color(0xFFA9BDFF), summaryTotal = Color(0xFFFFB59E),
    activePill = Color(0xFFFFE8E0), onActivePill = Color(0xFF9A2A0A), markOn = Color(0xFFD4380D), markOff = Color(0xFFDCE0E6),
    lower = Color.White, onLower = Color(0xFF14171C), lowerQuiet = Color(0xFF5B6470), pathDone = Color(0xFFD4380D), pathLeft = Color(0xFFC3C9D1), pathDots = Color(0xFF5B6470), deco = false)

private val NightLook = Look(
    Manrope, Manrope, 1f, FontWeight.ExtraBold,
    card = RoundedCornerShape(22.dp), bigCard = RoundedCornerShape(28.dp), button = RoundedCornerShape(20.dp), bigButton = RoundedCornerShape(30.dp), small = RoundedCornerShape(12.dp), pill = CircleShape,
    outline = Color(0xFF2A2F37), field = Color(0xFF2A2F37), switchOff = Color(0xFF3A414C), thumbOn = Color(0xFF14110A), thumbOff = Color(0xFFA3ABB8),
    chip = Color(0xFF2B2112), onChip = Color(0xFFFFB020), track = Color(0xFF0D0F12), tabs = Color(0xFF171A1F), filter = Color(0xFF171A1F), onFilter = Color(0xFFA3ABB8), playMark = Color(0xFFF2F4F7),
    highlightCard = Color(0xFF171A1F), highlightBorder = Color(0xFF2A2F37), highlightLabel = Color(0xFFFFB020), highlightName = Color(0xFFFFB020), highlightQuiet = Color(0xFFA3ABB8),
    highlightChip = Color(0xFF2A2F37), highlightButton = Color(0xFFFFB020), onHighlightButton = Color(0xFF14110A),
    summary = Color(0xFF2B2112), onSummary = Color(0xFFFFE3AE), summaryNumber = Color(0xFFFFB020), summaryTotal = Color(0xFFFFB020),
    activePill = Color(0xFF14110A), onActivePill = Color(0xFFFFB020), markOn = Color(0xFF14110A), markOff = Color(0x4014110A),
    lower = Color(0xFFFFB020), onLower = Color(0xFF14110A), lowerQuiet = Color(0xFF4A3606), pathDone = Color(0xFF14110A), pathLeft = Color(0xFFAF7A19), pathDots = Color(0xFF4A3606), deco = false)

private val DecoLook = Look(
    Limelight, Jost, 1.1f, FontWeight.Normal,
    card = SteppedShape(5.dp), bigCard = SteppedShape(8.dp), button = SteppedShape(5.dp), bigButton = SteppedShape(8.dp), small = CutShape(6.dp), pill = CutShape(8.dp),
    outline = Color(0xFF3B625A), field = Color(0xFF24504A), switchOff = Color(0xFF24504A), thumbOn = Color(0xFF071D1A), thumbOff = Color(0xFFB4C9C1),
    chip = Color(0xFF24504A), onChip = Color(0xFFF8F1DF), track = Color(0xFF071D1A), tabs = Color(0xFF071D1A), filter = Color(0xFF24504A), onFilter = Color(0xFFF8F1DF), playMark = Color(0xFFE2B95B),
    highlightCard = Color(0xFF133A34), highlightBorder = Color(0xFFE2B95B), highlightLabel = Color(0xFFE2B95B), highlightName = Color(0xFFE2B95B), highlightQuiet = Color(0xFFF8F1DF),
    highlightChip = Color.Transparent, highlightButton = Color(0xFFE2B95B), onHighlightButton = Color(0xFF071D1A),
    summary = Color(0xFFF8F1DF), onSummary = Color(0xFF071D1A), summaryNumber = Color(0xFF071D1A), summaryTotal = Color(0xFF071D1A),
    activePill = Color(0xFF071D1A), onActivePill = Color(0xFFE2B95B), markOn = Color(0xFF071D1A), markOff = Color.Transparent,
    lower = Color(0xFF0C2B27), onLower = Color(0xFFF8F1DF), lowerQuiet = Color(0xFFB4C9C1), pathDone = Color(0xFFE2B95B), pathLeft = Color(0xFF3B625A), pathDots = Color(0xFFB4C9C1), deco = true)

private val LocalTokens = staticCompositionLocalOf { tokensFor(Design.NIGHT) }
private val LocalLook = staticCompositionLocalOf { NightLook }

/** The active design's colors for screens. Which design it is stays inside this module. */
object Theme {
    val tokens: Tokens @Composable @ReadOnlyComposable get() = LocalTokens.current
    internal val look: Look @Composable @ReadOnlyComposable get() = LocalLook.current
}

/** The width of the one column every screen has, in dp. */
@Composable internal fun columnWidth(): Int = LocalConfiguration.current.screenWidthDp.coerceAtMost(480)

/** Follows the font size of the system up to what fits: beyond that, words would break in the middle. */
@Composable fun DesignTheme(design: Design, content: @Composable () -> Unit) {
    val t = tokensFor(design)
    val density = LocalDensity.current
    val look = when (design) {
        Design.SIGNAL -> SignalLook
        Design.NIGHT -> NightLook
        Design.DECO -> DecoLook
    }
    // For the few ready-made Material parts: dialogs, menus and text fields.
    val colors = darkColorScheme(
        primary = Color(t.main), onPrimary = Color(t.onMain), primaryContainer = Color(t.main), onPrimaryContainer = Color(t.onMain),
        secondary = Color(t.main), onSecondary = Color(t.onMain), secondaryContainer = look.field, onSecondaryContainer = Color(t.text),
        background = Color(t.background), onBackground = Color(t.text), surface = Color(t.card), onSurface = Color(t.text),
        surfaceVariant = look.field, onSurfaceVariant = Color(t.quietText), surfaceContainer = Color(t.card),
        surfaceContainerHigh = Color(t.card), surfaceContainerHighest = look.field, outline = Color(t.quietText), outlineVariant = look.outline,
        error = Color(t.danger))
    val base = TextStyle(fontFamily = look.body)
    val typography = Typography().run { copy(bodyLarge = bodyLarge.merge(base), bodyMedium = bodyMedium.merge(base), bodySmall = bodySmall.merge(base), labelLarge = labelLarge.merge(base)) }
    MaterialTheme(colors, shapes = Shapes(), typography = typography) {
        CompositionLocalProvider(LocalTokens provides t, LocalLook provides look, LocalContentColor provides Color(t.text),
            LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(columnWidth() / 250f)), content = content)
    }
}
