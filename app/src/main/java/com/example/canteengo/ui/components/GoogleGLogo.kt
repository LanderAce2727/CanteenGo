package com.example.canteengo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Four-color Google "G" drawn with arcs, so no image file is needed. */
@Composable
fun GoogleGLogo(size: Dp = 20.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val stroke = w * 0.2f
        val inset = stroke / 2
        val topLeft = Offset(inset, inset)
        val arcSize = Size(w - stroke, w - stroke)
        val red = Color(0xFFEA4335)
        val yellow = Color(0xFFFBBC05)
        val green = Color(0xFF34A853)
        val blue = Color(0xFF4285F4)
        fun arc(color: Color, start: Float, sweep: Float) =
            drawArc(color, start, sweep, false, topLeft, arcSize, style = Stroke(width = stroke))
        arc(red, 220f, 100f)
        arc(yellow, 140f, 80f)
        arc(green, 45f, 95f)
        arc(blue, 0f, 45f)
        drawLine(blue, Offset(w / 2, w / 2), Offset(w - w * 0.02f, w / 2), strokeWidth = stroke)
    }
}