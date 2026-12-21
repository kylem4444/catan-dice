package com.kyle.catandice.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun DiceFace(
    value: Int?,
    tilt: Float,
    highlight: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(size * 0.22f)
    val borderColor by animateColorAsState(
        if (highlight) MaterialTheme.colorScheme.tertiary else Color.White.copy(alpha = 0.85f),
        label = "dieBorder",
    )
    val animatedTilt by animateFloatAsState(
        targetValue = tilt,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f),
        label = "dieTilt",
    )
    Box(
        modifier
            .size(size)
            .graphicsLayer { rotationZ = animatedTilt }
            .shadow(
                elevation = if (highlight) 18.dp else 12.dp,
                shape = shape,
                clip = false,
                ambientColor = DicePalette.shadow.copy(alpha = 0.28f),
                spotColor = DicePalette.shadow.copy(alpha = 0.36f),
            ),
    ) {
        Canvas(Modifier.size(size)) {
            val stroke = if (highlight) 2.5.dp.toPx() else 1.dp.toPx()
            val inset = stroke / 2f
            val corner = CornerRadius(this.size.minDimension * 0.22f, this.size.minDimension * 0.22f)
            val face = Size(this.size.width - stroke, this.size.height - stroke)
            drawRoundRect(
                color = DicePalette.face,
                topLeft = Offset(inset, inset),
                size = face,
                cornerRadius = corner,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.42f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.05f),
                    ),
                ),
                topLeft = Offset(inset, inset),
                size = face,
                cornerRadius = corner,
            )
            if (value != null) {
                drawPips(value)
            }
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(inset, inset),
                size = face,
                cornerRadius = corner,
                style = Stroke(width = stroke),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPips(value: Int) {
    val left = size.width * 0.27f
    val midX = size.width * 0.50f
    val right = size.width * 0.73f
    val top = size.height * 0.27f
    val midY = size.height * 0.50f
    val bottom = size.height * 0.73f
    val radius = if (value == 1) size.minDimension * 0.092f else size.minDimension * 0.070f
    val points = when (value) {
        1 -> listOf(Offset(midX, midY))
        2 -> listOf(Offset(right, top), Offset(left, bottom))
        3 -> listOf(Offset(right, top), Offset(midX, midY), Offset(left, bottom))
        4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
        5 -> listOf(
            Offset(left, top),
            Offset(right, top),
            Offset(midX, midY),
            Offset(left, bottom),
            Offset(right, bottom),
        )
        else -> listOf(
            Offset(left, top),
            Offset(right, top),
            Offset(left, midY),
            Offset(right, midY),
            Offset(left, bottom),
            Offset(right, bottom),
        )
    }
    points.forEach { center ->
        drawCircle(color = DicePalette.pip, radius = radius, center = center)
    }
}

fun restingTilt(first: Int?, second: Int?, which: Int): Float {
    if (first == null || second == null) return if (which == 0) -5f else 6f
    val seed = first * 13 + second * 5 + which * 19
    return ((seed % 7) - 3).toFloat()
}
