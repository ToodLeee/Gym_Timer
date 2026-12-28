package dev.shared.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/** Corners that go in by two steps, like a 1920s picture frame. */
data class SteppedShape(val step: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val s = with(density) { step.toPx() }.coerceAtMost(size.minDimension / 4)
        return cornered(size, listOf(Offset(0f, 2 * s), Offset(s, 2 * s), Offset(s, s), Offset(2 * s, s), Offset(2 * s, 0f)))
    }
}

/** Corners cut off straight. */
data class CutShape(val cut: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val c = with(density) { cut.toPx() }.coerceAtMost(size.minDimension / 2)
        return cornered(size, listOf(Offset(0f, c), Offset(c, 0f)))
    }
}

/** The top left corner, mirrored into the other three. */
private fun cornered(size: Size, topLeft: List<Offset>): Outline {
    val (w, h) = size
    val points = topLeft +
        topLeft.reversed().map { Offset(w - it.x, it.y) } +
        topLeft.map { Offset(w - it.x, h - it.y) } +
        topLeft.reversed().map { Offset(it.x, h - it.y) }
    return Outline.Generic(Path().apply {
        points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        close()
    })
}
