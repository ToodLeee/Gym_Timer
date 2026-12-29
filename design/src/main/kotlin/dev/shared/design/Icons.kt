package dev.shared.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private const val STAR = "M12 3.500l2.600 5.400 5.900 0.800-4.300 4.100 1 5.900-5.200-2.800-5.200 2.800 1-5.900L3.500 9.700l5.900-0.800z"

/** Line icons on a 24 by 24 grid, as in the drawings. */
object Icons {
    val Add = icon("M12 5v14M5 12h14")
    val Remove = icon("M5 12h14")
    val Back = icon("M15 5l-7 7 7 7")
    val Close = icon("M6 6l12 12M18 6L6 18")
    val Search = icon("M10.5 4a6.5 6.5 0 1 0 0 13a6.5 6.5 0 1 0 0-13M15.5 15.5L20 20")
    val Clock = icon("M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0-16M12 8v4l3 2")
    val Headphones = icon("M5 18v-6a7 7 0 0 1 14 0v6M5 14h3v5H5zM16 14h3v5h-3z")
    val Pulse = icon("M3 12h4l2.5-7 4 14 2.5-7h5")
    val Speaker = icon("M4 9.5v5h3.5L12 18V6L7.500 9.500zM15.500 9a4 4 0 0 1 0 6M18 6.500a8 8 0 0 1 0 11")
    val Phone = icon("M7 3.500h10v17H7zM11 17.500h2")
    val Palette = icon("M12 4a8 8 0 1 0 0 16c1.500 0 1.800-1 1.500-2c-.500-1.800.500-3 2-3h2.500c1.300 0 2-1 2-3a8 8 0 0 0-8-8")
    val Repeat = icon("M5 11a7 7 0 0 1 12-4l2 2M19 4.500V9h-4.500M19 13a7 7 0 0 1-12 4l-2-2M5 19.500V15h4.500")
    val More = icon("M5 7h14M5 12h14M5 17h9")
    val Check = icon("M5 12.500l4.500 4.500L19 7.500")
    val Star = icon(STAR)
    val StarFilled = icon(STAR, filled = true)
    val Play = icon("M8 5.500v13l10.500-6.500z", filled = true)
    val Stop = icon("M6 6h12v12H6z", filled = true)

    private fun icon(path: String, filled: Boolean = false) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(addPathNodes(path), fill = if (filled) SolidColor(Color.Black) else null, stroke = if (filled) null else SolidColor(Color.Black),
            strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        .build()
}
