package com.cosninja.darts.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.cosninja.darts.game.TargetScoring
import com.cosninja.darts.model.DartHit
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.ui.theme.ChakraPetchFontFamily
import com.cosninja.darts.ui.theme.CrimsonBright
import com.cosninja.darts.ui.theme.DojoBorder
import com.cosninja.darts.ui.theme.GoldAccent
import com.cosninja.darts.ui.theme.GoldSoft
import com.cosninja.darts.ui.theme.ObsidianBg
import com.cosninja.darts.ui.theme.P1Accent
import com.cosninja.darts.ui.theme.P2Accent
import com.cosninja.darts.ui.theme.TargetOuterMat
import com.cosninja.darts.ui.theme.TargetRing1
import com.cosninja.darts.ui.theme.TargetRing10
import com.cosninja.darts.ui.theme.TargetRing2
import com.cosninja.darts.ui.theme.TargetRing5
import com.cosninja.darts.ui.theme.TargetRing8
import com.cosninja.darts.ui.theme.TextPrimary
import com.cosninja.darts.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Programmatic Ninja Dartboard Canvas with geometric rings (10/8/5/2/1/0),
 * stuck P1 black / P2 red shurikens, flying shuriken perspective animation, and impact feedback.
 */
@Composable
fun DartTargetCanvas(
    landedHits: List<DartHit>,
    activeFlight: DartHit?,
    onFlightImpact: (DartHit) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val flightProgress = remember { Animatable(1f) }
    val impactPulse = remember { Animatable(1f) }

    LaunchedEffect(activeFlight?.id) {
        val hit = activeFlight ?: return@LaunchedEffect
        val duration = TargetScoring.flightDurationMs(hit.speed)
        flightProgress.snapTo(0f)
        impactPulse.snapTo(0f)
        flightProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing)
        )
        onFlightImpact(hit)
        impactPulse.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = LinearEasing)
        )
    }

    Box(modifier = modifier.aspectRatio(1f)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val boardSize = size.minDimension
            val originX = (size.width - boardSize) / 2f
            val originY = (size.height - boardSize) / 2f
            val center = Offset(originX + boardSize * 0.5f, originY + boardSize * 0.5f)

            drawDojoTargetBoard(
                center = center,
                boardSize = boardSize,
                textMeasurer = textMeasurer
            )

            val dartRadius = boardSize * 0.038f

            // Draw all already-landed shurikens
            landedHits.forEach { hit ->
                val isCurrentlyFlying = activeFlight?.id == hit.id && flightProgress.value < 1f
                if (!isCurrentlyFlying) {
                    val pos = Offset(
                        x = originX + hit.x.coerceIn(0f, 1f) * boardSize,
                        y = originY + hit.y.coerceIn(0f, 1f) * boardSize
                    )
                    val angle = ((hit.id * 37L) % 45L).toFloat()
                    drawNinjaShuriken(
                        center = pos,
                        radius = dartRadius,
                        player = hit.player,
                        rotationDegrees = angle
                    )
                }
            }

            // Draw flying shuriken + motion trail + impact shockwave
            val flying = activeFlight
            if (flying != null) {
                val targetPos = Offset(
                    x = originX + flying.x.coerceIn(0f, 1f) * boardSize,
                    y = originY + flying.y.coerceIn(0f, 1f) * boardSize
                )
                val p = flightProgress.value
                if (p < 1f) {
                    val startX = originX + (if (flying.player == PlayerSlot.P1) 0.25f else 0.75f) * boardSize
                    val startY = originY + boardSize * 1.08f
                    val arcLift = sin(p * PI).toFloat() * boardSize * 0.14f
                    val curX = startX + (targetPos.x - startX) * p
                    val curY = startY + (targetPos.y - startY) * p - arcLift
                    val curPos = Offset(curX, curY)

                    // Motion trail
                    val trailColor = if (flying.player == PlayerSlot.P1) P1Accent else P2Accent
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, trailColor.copy(alpha = 0.75f)),
                            start = Offset(
                                x = startX + (targetPos.x - startX) * (p - 0.18f).coerceAtLeast(0f),
                                y = startY + (targetPos.y - startY) * (p - 0.18f).coerceAtLeast(0f)
                            ),
                            end = curPos
                        ),
                        start = Offset(
                            x = startX + (targetPos.x - startX) * (p - 0.18f).coerceAtLeast(0f),
                            y = startY + (targetPos.y - startY) * (p - 0.18f).coerceAtLeast(0f)
                        ),
                        end = curPos,
                        strokeWidth = dartRadius * (1.1f - p * 0.6f),
                        cap = StrokeCap.Round
                    )

                    val scale = 2.9f - 1.9f * p
                    drawNinjaShuriken(
                        center = curPos,
                        radius = dartRadius * scale,
                        player = flying.player,
                        rotationDegrees = p * 780f,
                        alpha = 1f,
                        drawShadow = false
                    )
                } else if (impactPulse.value < 1f) {
                    val pulse = impactPulse.value
                    val ringColor = when {
                        flying.points >= 10 -> GoldAccent
                        flying.points > 0 -> if (flying.player == PlayerSlot.P1) P1Accent else CrimsonBright
                        else -> TextSecondary
                    }
                    // Shockwave ring
                    drawCircle(
                        color = ringColor.copy(alpha = (1f - pulse) * 0.85f),
                        radius = dartRadius * (1.1f + pulse * 3.0f),
                        center = targetPos,
                        style = Stroke(width = (6f * (1f - pulse)).coerceAtLeast(1.5f))
                    )

                    // Floating score popup
                    val scoreLabel = if (flying.points > 0) "+${flying.points}" else "MISS"
                    val layout = textMeasurer.measure(
                        text = scoreLabel,
                        style = TextStyle(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (flying.points >= 10) 24.sp else 18.sp,
                            color = ringColor.copy(alpha = (1f - pulse * 0.85f).coerceIn(0f, 1f))
                        )
                    )
                    val popX = (targetPos.x - layout.size.width / 2f)
                        .coerceIn(originX + 8f, originX + boardSize - layout.size.width - 8f)
                    val popY = (targetPos.y - dartRadius * 2.2f - pulse * boardSize * 0.08f)
                        .coerceIn(originY + 8f, originY + boardSize - layout.size.height - 8f)
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(popX, popY)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawDojoTargetBoard(
    center: Offset,
    boardSize: Float,
    textMeasurer: TextMeasurer
) {
    val outerRadius = boardSize * 0.49f

    // Subtle dark dojo ambient glow behind target
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CrimsonBright.copy(alpha = 0.14f),
                ObsidianBg.copy(alpha = 0.0f)
            ),
            center = center,
            radius = outerRadius * 1.15f
        ),
        radius = outerRadius * 1.15f,
        center = center
    )

    // Out-of-bounds mat (0 pt zone)
    drawCircle(
        color = TargetOuterMat,
        radius = outerRadius,
        center = center
    )
    drawCircle(
        color = DojoBorder.copy(alpha = 0.65f),
        radius = outerRadius,
        center = center,
        style = Stroke(width = 2.5f)
    )

    // Concentric geometric rings matching TargetScoring radii
    TargetScoring.RINGS_OUTER_TO_INNER.forEach { ring ->
        val r = boardSize * ring.radius
        val fillColor = when (ring.points) {
            10 -> TargetRing10
            8 -> TargetRing8
            5 -> TargetRing5
            2 -> TargetRing2
            else -> TargetRing1
        }
        val strokeColor = when (ring.points) {
            10 -> GoldSoft
            8 -> CrimsonBright
            5 -> GoldAccent.copy(alpha = 0.55f)
            2 -> Color(0xFF4B5B78)
            else -> Color(0xFF3A4863)
        }

        drawCircle(color = fillColor, radius = r, center = center)
        drawCircle(
            color = strokeColor,
            radius = r,
            center = center,
            style = Stroke(width = if (ring.points >= 8) 3f else 2f)
        )
    }

    // Subtle 8-spoke radial dojo guide lines
    val maxRingR = boardSize * TargetScoring.RING_1_RADIUS
    val innerHoleR = boardSize * TargetScoring.RING_10_RADIUS
    for (i in 0 until 8) {
        val rad = (i * 45.0) * PI / 180.0
        val dx = cos(rad).toFloat()
        val dy = sin(rad).toFloat()
        drawLine(
            color = Color.White.copy(alpha = 0.08f),
            start = Offset(center.x + dx * innerHoleR, center.y + dy * innerHoleR),
            end = Offset(center.x + dx * maxRingR, center.y + dy * maxRingR),
            strokeWidth = 1.5f
        )
    }

    // Center crimson pinpoint inside bullseye
    drawCircle(
        color = CrimsonBright,
        radius = boardSize * 0.015f,
        center = center
    )

    // Ring value labels along top vertical axis
    val ringLabelSpecs = listOf(
        Triple("1", (TargetScoring.RING_1_RADIUS + TargetScoring.RING_2_RADIUS) / 2f, TextSecondary),
        Triple("2", (TargetScoring.RING_2_RADIUS + TargetScoring.RING_5_RADIUS) / 2f, TextPrimary),
        Triple("5", (TargetScoring.RING_5_RADIUS + TargetScoring.RING_8_RADIUS) / 2f, GoldSoft),
        Triple("8", (TargetScoring.RING_8_RADIUS + TargetScoring.RING_10_RADIUS) / 2f, TextPrimary),
        Triple("10", 0f, ObsidianBg)
    )

    ringLabelSpecs.forEach { (label, normalizedOffset, textColor) ->
        val measured = textMeasurer.measure(
            text = label,
            style = TextStyle(
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (label == "10") 11.sp else 12.sp,
                color = textColor
            )
        )
        val yPos = center.y - normalizedOffset * boardSize - measured.size.height / 2f
        val xPos = center.x - measured.size.width / 2f
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(xPos, yPos)
        )
    }
}
