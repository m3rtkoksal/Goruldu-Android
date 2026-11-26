package technology.mika.goruldu.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import technology.mika.goruldu.ui.theme.GorulduColors

private fun roundedRect(x: Float, y: Float, width: Float, height: Float, radius: Float): String =
    "M${x + radius} ${y}h${width - 2 * radius}a$radius $radius 0 0 1 $radius ${radius}v${height - 2 * radius}" +
        "a$radius $radius 0 0 1 -$radius ${radius}h-${width - 2 * radius}a$radius $radius 0 0 1 -$radius -$radius" +
        "v-${height - 2 * radius}a$radius $radius 0 0 1 $radius -${radius}z"

private fun circle(centerX: Float, centerY: Float, radius: Float): String =
    "M${centerX - radius} ${centerY}a$radius $radius 0 1 0 ${2 * radius} 0a$radius $radius 0 1 0 -${2 * radius} 0z"

/** Line icons of the design, drawn on a 24 x 24 grid with round caps. */
enum class GorulduIcon(internal vararg val paths: String) {
    ArrowRight("M5 12h14M13 6l6 6-6 6"),
    ChevronLeft("M15 6l-6 6 6 6"),
    Close("M6 6l12 12M18 6L6 18"),
    Plus("M12 5v14M5 12h14"),
    Check("M5 12.5l4.5 4.5L19 7.5"),
    Ticks("M2 12.5l4.5 4.5L16 7.5", "M11.5 16.5l1 1L22 7.5"),
    Lock(roundedRect(5f, 11f, 14f, 10f, 2.5f), "M8 11V8a4 4 0 0 1 8 0v3"),
    Upload("M12 16V4M7 9l5-5 5 5", "M4 16v2.5A1.5 1.5 0 0 0 5.5 20h13a1.5 1.5 0 0 0 1.5-1.5V16"),
    Download("M12 4v12M7 11l5 5 5-5", "M4 20h16"),
    Share(
        "M12 15V3M8 7l4-4 4 4",
        "M7 11H5.5A1.5 1.5 0 0 0 4 12.5v7A1.5 1.5 0 0 0 5.5 21h13a1.5 1.5 0 0 0 1.5-1.5v-7a1.5 1.5 0 0 0-1.5-1.5H17",
    ),
    Moon("M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z"),
    Message("M4 5h16a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1h-9l-5 4v-4H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z"),
    Image(roundedRect(3f, 4f, 18f, 16f, 3f), circle(9f, 10f, 2f), "M21 16l-5-5-8 9"),
    File("M7 3h7l5 5v12a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z", "M14 3v5h5"),
    Shield("M12 3l8 3v6c0 4.5-3.2 7.8-8 9-4.8-1.2-8-4.5-8-9V6l8-3z", "M9 12l2.2 2.2L15 10"),
    Alert("M12 4l9 16H3L12 4z", "M12 10v4M12 17v.5"),
    Sparkles(
        "M11 3l1.9 5.1L18 10l-5.1 1.9L11 17l-1.9-5.1L4 10l5.1-1.9L11 3z",
        "M19 15l.7 2.3L22 18l-2.3.7L19 21l-.7-2.3L16 18l2.3-.7L19 15z",
    ),
    Trophy("M8 4h8v5a4 4 0 0 1-8 0V4z", "M8 6H5a3 3 0 0 0 3 4M16 6h3a3 3 0 0 1-3 4M12 13v4M8.5 20h7M10 17h4"),
    Ghost("M6 20V10a6 6 0 0 1 12 0v10l-2.5-2-2 2-1.5-2-1.5 2-2-2L6 20z", "M10 10v.5M14 10v.5"),
    CalendarX(roundedRect(4f, 5f, 16f, 16f, 3f), "M8 3v4M16 3v4M4 10h16M10 13.5l4 4M14 13.5l-4 4"),
    Caps("M12 4l7 8h-4v4H9v-4H5l7-8z", "M9 20h6"),
    Heart("M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"),
    Users(
        circle(9f, 8f, 3.2f),
        "M3 20c0-3.3 2.7-6 6-6s6 2.7 6 6",
        "M16 5.2a3.2 3.2 0 0 1 0 5.6M17.5 14.3c2.1.8 3.5 2.9 3.5 5.7",
    ),
    Clock(circle(12f, 12f, 9f), "M12 7v5l3 2"),
    More("M5 12v.01M12 12v.01M19 12v.01"),
    Refresh("M4 12a8 8 0 0 1 13.7-5.7L20 8.5M20 4v4.5h-4.5", "M20 12a8 8 0 0 1-13.7 5.7L4 15.5M4 20v-4.5h4.5"),
}

private const val ICON_GRID = 24f

@Composable
fun GIcon(
    icon: GorulduIcon,
    size: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2f,
) {
    val vector = remember(icon, strokeWidth) {
        ImageVector.Builder(
            defaultWidth = ICON_GRID.dp,
            defaultHeight = ICON_GRID.dp,
            viewportWidth = ICON_GRID,
            viewportHeight = ICON_GRID,
        ).apply {
            for (path in icon.paths) {
                addPath(
                    pathData = addPathNodes(path),
                    stroke = SolidColor(GorulduColors.Black),
                    strokeLineWidth = strokeWidth,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
    }
    Image(
        painter = rememberVectorPainter(vector),
        contentDescription = null,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier.size(size),
    )
}
