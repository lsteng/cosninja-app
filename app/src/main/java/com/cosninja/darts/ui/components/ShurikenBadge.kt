package com.cosninja.darts.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.ui.theme.DojoBorder
import com.cosninja.darts.ui.theme.P1Accent
import com.cosninja.darts.ui.theme.P1DartEdge
import com.cosninja.darts.ui.theme.P1DartFill
import com.cosninja.darts.ui.theme.P2Accent
import com.cosninja.darts.ui.theme.P2DartEdge
import com.cosninja.darts.ui.theme.P2DartFill

/**
 * Draws a crisp programmatic 4-point ninja shuriken dart.
 * Designed as an easily replaceable vector placeholder before final raster artwork is swapped in.
 */
fun DrawScope.drawNinjaShuriken(
    center: Offset,
    radius: Float,
    player: PlayerSlot,
    rotationDegrees: Float = 0f,
    alpha: Float = 1f,
    drawShadow: Boolean = true
) {
    val fillColor = if (player == PlayerSlot.P1) P1DartFill else P2DartFill
    val edgeColor = if (player == PlayerSlot.P1) P1DartEdge else P2DartEdge
    val accentColor = if (player == PlayerSlot.P1) P1Accent else P2Accent

    rotate(degrees = rotationDegrees, pivot = center) {
        if (drawShadow) {
            val shadowPath = buildShurikenPath(
                center = Offset(center.x + radius * 0.14f, center.y + radius * 0.18f),
                radius = radius
            )
            drawPath(path = shadowPath, color = Color.Black.copy(alpha = 0.55f * alpha))
        }

        val bladePath = buildShurikenPath(center = center, radius = radius)
        drawPath(path = bladePath, color = fillColor.copy(alpha = alpha))
        drawPath(
            path = bladePath,
            color = edgeColor.copy(alpha = alpha),
            style = Stroke(width = (radius * 0.14f).coerceAtLeast(1.8f))
        )

        // Subtle inner cross metallic glint
        val innerR = radius * 0.56f
        drawLine(
            color = accentColor.copy(alpha = 0.65f * alpha),
            start = Offset(center.x - innerR, center.y),
            end = Offset(center.x + innerR, center.y),
            strokeWidth = (radius * 0.08f).coerceAtLeast(1.2f)
        )
        drawLine(
            color = accentColor.copy(alpha = 0.65f * alpha),
            start = Offset(center.x, center.y - innerR),
            end = Offset(center.x, center.y + innerR),
            strokeWidth = (radius * 0.08f).coerceAtLeast(1.2f)
        )

        // Center mounting ring
        drawCircle(
            color = edgeColor.copy(alpha = alpha),
            radius = radius * 0.24f,
            center = center
        )
        drawCircle(
            color = fillColor.copy(alpha = alpha),
            radius = radius * 0.12f,
            center = center
        )
    }
}

private fun buildShurikenPath(center: Offset, radius: Float): Path {
    val cx = center.x
    val cy = center.y
    val shoulder = radius * 0.30f
    return Path().apply {
        moveTo(cx, cy - radius) // Top blade tip
        lineTo(cx + shoulder, cy - shoulder * 0.45f)
        lineTo(cx + radius, cy) // Right blade tip
        lineTo(cx + shoulder * 0.45f, cy + shoulder)
        lineTo(cx, cy + radius) // Bottom blade tip
        lineTo(cx - shoulder, cy + shoulder * 0.45f)
        lineTo(cx - radius, cy) // Left blade tip
        lineTo(cx - shoulder * 0.45f, cy - shoulder)
        close()
    }
}

@Composable
fun ShurikenIcon(
    player: PlayerSlot,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    rotationDegrees: Float = 15f
) {
    Canvas(modifier = modifier.size(size)) {
        drawNinjaShuriken(
            center = Offset(this.size.width / 2f, this.size.height / 2f),
            radius = this.size.minDimension * 0.46f,
            player = player,
            rotationDegrees = rotationDegrees,
            drawShadow = false
        )
    }
}

@Composable
fun DartCountPips(
    player: PlayerSlot,
    shotsFired: Int,
    totalDarts: Int = GameRules.DARTS_PER_PLAYER,
    modifier: Modifier = Modifier,
    pipSize: Dp = 20.dp
) {
    val remaining = (totalDarts - shotsFired).coerceIn(0, totalDarts)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until totalDarts) {
            val isAvailable = index < remaining
            Canvas(modifier = Modifier.size(pipSize)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.46f
                if (isAvailable) {
                    drawNinjaShuriken(
                        center = center,
                        radius = r,
                        player = player,
                        rotationDegrees = 18f,
                        alpha = 1f,
                        drawShadow = false
                    )
                } else {
                    drawCircle(
                        color = DojoBorder.copy(alpha = 0.5f),
                        radius = r * 0.55f,
                        center = center,
                        style = Stroke(width = 2f)
                    )
                }
            }
        }
    }
}
