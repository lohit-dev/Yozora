package com.king_grey.yozora.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The icon set from the design boards: thin hand-drawn strokes, 24 grid, 1.75 wide, round ends.
 * Drawn in black; tint them with Icon(tint = ...).
 */
object YozoraIcons {
    private fun stroke(name: String, path: String): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()

    val Home = stroke("Home", "M3.3 11.4 L12 3.6 L20.7 11.5 M5.6 9.8 V20.4 H10.2 V14.1 H13.9 V20.4 H18.5 V9.7")
    val Search = stroke(
        "Search",
        "M10.4 4.3 C13.9 4.2 16.8 7.1 16.7 10.7 C16.6 14.2 13.8 17 10.3 16.9 C6.8 16.8 4 13.9 4.1 10.4 " +
            "C4.2 7 6.9 4.4 10.4 4.3 Z M15.2 15.3 L20.6 20.7",
    )
    val Library = stroke("Library", "M4.4 4 H8.6 V20.2 H4.4 Z M11.4 6 H15.5 V20.2 H11.4 Z M17.4 8.6 L21 7.8 L19.5 20.2 L16.6 20")
    val Schedule = stroke("Schedule", "M3.8 5.6 H20.3 V20.4 H3.7 Z M3.8 10.2 H20.3 M8.1 3.3 V7.4 M16 3.2 V7.5")
    val Profile = stroke(
        "Profile",
        "M12 11.6 C14.3 11.5 15.8 9.9 15.7 7.7 C15.6 5.6 14 4.1 12 4.2 C10 4.2 8.4 5.7 8.3 7.8 C8.3 9.9 9.8 11.6 12 11.6 Z " +
            "M4.6 20.4 C4.8 16.5 7.8 14.6 12 14.5 C16.2 14.6 19.2 16.4 19.4 20.4",
    )
}
