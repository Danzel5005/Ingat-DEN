package com.ingatden.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ingatden.app.data.Ikon

/** Outline icons as SVG path data on a 24 x 24 grid. */
enum class AppIcon(val path: String) {
    Today("M3 12 A9 9 0 1 1 21 12 A9 9 0 1 1 3 12 Z M8 12.5l3 3 5-6"),
    List("M10 6h10M10 12h10M10 18h10M4 6h1M4 12h1M4 18h1"),
    Settings("M4 7h9.5M18.5 7h1.5M4 17h1.5M10.500 17h9.500M13.500 7 A2.5 2.5 0 1 1 18.5 7 A2.5 2.5 0 1 1 13.500 7 Z M5.500 17 A2.5 2.5 0 1 1 10.500 17 A2.5 2.5 0 1 1 5.500 17 Z"),
    Plus("M12 5v14M5 12h14"),
    Minus("M5 12h14"),
    Close("m18 6-12 12M6 6l12 12"),
    Check("M5 12.5l4.5 4.5L19 7.5"),
    Down("M6 9l6 6 6-6"),
    Idea("M9 18h6M10 21h4M12 3a6 6 0 0 0-3.800 10.600c.800.700 1.300 1.500 1.300 2.400h5c0-.900.500-1.700 1.300-2.400A6 6 0 0 0 12 3z"),
}

val Ikon.path: String
    get() = when (this) {
        Ikon.BUKU -> "M12 6.5C10 5 7 4.5 3 5v13c4-.5 7 0 9 1.5 2-1.5 5-2 9-1.5V5c-4-.5-7 0-9 1.5zM12 6.5v13"
        Ikon.GERAK -> "M3 12h4l3-8 4 16 3-8h4"
        Ikon.AIR -> "M12 3s6.5 7 6.5 11.5a6.5 6.5 0 0 1-13 0C5.5 10 12 3 12 3z"
        Ikon.MEJA -> "M3 8h18M5 8v11M19 8v11M13 8v6h6"
        Ikon.TIDUR -> "M20 14.5A8.5 8.5 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5z"
        Ikon.MUSIK -> "M9 18V5l11-2v13M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0zM20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z"
        Ikon.MAKAN -> "M7 3v18M4.500 3v5a2.500 2.500 0 0 0 5 0V3M17 21v-7h-3V7c0-2.500 1.500-4 3-4z"
        Ikon.HATI -> "M12 20C5 15.500 3 12 3 8.800A4.500 4.500 0 0 1 12 7a4.500 4.500 0 0 1 9 1.800C21 12 19 15.500 12 20z"
        Ikon.UANG -> "M3 7h18v10H3zM9.5 12 A2.5 2.5 0 1 1 14.5 12 A2.5 2.5 0 1 1 9.5 12 ZM6 10v4m12-4v4"
        Ikon.HP -> "M8 3h8a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM11 18h2"
        Ikon.BINTANG -> "m12 3.500 2.600 5.400 5.900.800-4.300 4.100 1 5.900-5.200-2.800-5.200 2.800 1-5.900-4.300-4.100 5.900-.800z"
        Ikon.BERKAS -> "M6 3h8l4 4v14H6zM9 12h6M9 16h6"
    }

@Composable
fun Icon(path: String, modifier: Modifier = Modifier, size: Dp = 22.dp, color: Color = LocalContentColor.current, stroke: Float = 2f) {
    val shape = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(modifier.size(size)) {
        scale(this.size.minDimension / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(shape, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
