package com.example.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SignalOrange

fun DrawScope.drawPlaneMarker(
    center: Offset,
    headingDeg: Float,
    scale: Float,
    color: Color,
    isSelected: Boolean
) {
    if (isSelected) {
        drawCircle(
            color = SignalOrange.copy(alpha = 0.16f),
            radius = 18.dp.toPx(),
            center = center
        )
        drawCircle(
            color = SignalOrange,
            radius = 12.dp.toPx(),
            center = center,
            style = Stroke(width = 1.25.dp.toPx())
        )
    }

    val pxScale = scale * density
    rotate(degrees = headingDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x + 0f * pxScale, center.y - 10f * pxScale)
            lineTo(center.x + 2.2f * pxScale, center.y - 3f * pxScale)
            lineTo(center.x + 9f * pxScale, center.y + 1f * pxScale)
            lineTo(center.x + 9f * pxScale, center.y + 3f * pxScale)
            lineTo(center.x + 2.2f * pxScale, center.y + 1.5f * pxScale)
            lineTo(center.x + 2.2f * pxScale, center.y + 7f * pxScale)
            lineTo(center.x + 4.8f * pxScale, center.y + 9f * pxScale)
            lineTo(center.x + 4.8f * pxScale, center.y + 10.5f * pxScale)
            lineTo(center.x + 0f * pxScale, center.y + 9.5f * pxScale)
            lineTo(center.x - 4.8f * pxScale, center.y + 10.5f * pxScale)
            lineTo(center.x - 4.8f * pxScale, center.y + 9f * pxScale)
            lineTo(center.x - 2.2f * pxScale, center.y + 7f * pxScale)
            lineTo(center.x - 2.2f * pxScale, center.y + 1.5f * pxScale)
            lineTo(center.x - 9f * pxScale, center.y + 3f * pxScale)
            lineTo(center.x - 9f * pxScale, center.y + 1f * pxScale)
            lineTo(center.x - 2.2f * pxScale, center.y - 3f * pxScale)
            close()
        }
        drawPath(path = path, color = color)
    }
}
