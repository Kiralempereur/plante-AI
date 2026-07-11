package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * "X-ray" scan of a leaf: the leaf outline and its vein network are drawn faintly,
 * then a horizontal beam sweeps up and down. Veins near the beam flare with a
 * bioluminescent glow — as if the plant's inner structure were lighting up under a
 * medical scanner — while an energy spark travels along the midrib. Used as the
 * analysis loading hero.
 */
@Composable
fun LeafXrayScanAnimation(
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFF5EEAD4)
) {
    val t = rememberInfiniteTransition(label = "leafScan")
    val beam by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "beam"
    )
    val spark by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "spark"
    )
    val ambient by t.animateFloat(
        0.6f, 1f,
        infiniteRepeatable(tween(1300, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "ambient"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val topY = h * 0.10f
        val baseY = h * 0.90f
        val leafLen = baseY - topY
        val maxHalf = w * 0.30f

        // frac: 0 at base, 1 at tip
        fun yAt(frac: Float) = baseY - leafLen * frac
        fun halfWidthAt(frac: Float) = maxHalf * sin((PI.toFloat() * frac)).coerceAtLeast(0f)

        val beamY = topY + (baseY - topY) * beam
        fun glowAt(y: Float): Float = (1f - (abs(y - beamY) / (h * 0.32f))).coerceIn(0f, 1f)

        // --- Leaf outline ---
        val outline = Path().apply {
            moveTo(cx, baseY)
            cubicTo(cx - maxHalf * 1.15f, baseY - leafLen * 0.28f, cx - maxHalf * 0.75f, topY + leafLen * 0.16f, cx, topY)
            cubicTo(cx + maxHalf * 0.75f, topY + leafLen * 0.16f, cx + maxHalf * 1.15f, baseY - leafLen * 0.28f, cx, baseY)
            close()
        }
        drawPath(outline, color = accent.copy(alpha = 0.08f))
        drawPath(outline, color = accent.copy(alpha = 0.45f * ambient), style = Stroke(width = 2.dp.toPx()))

        // --- Midrib (segmented so it can glow near the beam) ---
        val segs = 26
        for (i in 0 until segs) {
            val f0 = 0.04f + (i / segs.toFloat()) * 0.9f
            val f1 = 0.04f + ((i + 1) / segs.toFloat()) * 0.9f
            val y0 = yAt(f0)
            val y1 = yAt(f1)
            val g = glowAt((y0 + y1) * 0.5f)
            drawLine(
                color = accent.copy(alpha = 0.18f + 0.82f * g),
                start = Offset(cx, y0),
                end = Offset(cx, y1),
                strokeWidth = (2f + 3f * g).dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // --- Lateral veins (both sides), with a small sub-vein when lit ---
        val veinFracs = listOf(0.18f, 0.30f, 0.42f, 0.54f, 0.66f, 0.78f)
        for (vf in veinFracs) {
            val yStart = yAt(vf)
            val hw = halfWidthAt(vf)
            val yEnd = yAt(vf + 0.12f)
            val g = glowAt(yStart)
            for (side in listOf(-1f, 1f)) {
                val end = Offset(cx + side * hw * 0.88f, yEnd)
                drawLine(
                    color = accent.copy(alpha = 0.13f + 0.77f * g),
                    start = Offset(cx, yStart),
                    end = end,
                    strokeWidth = (1.2f + 2.2f * g).dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (g > 0.45f) {
                    val mid = Offset((cx + end.x) * 0.5f, (yStart + end.y) * 0.5f)
                    drawLine(
                        color = accent.copy(alpha = 0.5f * g),
                        start = mid,
                        end = Offset(mid.x + side * hw * 0.18f, mid.y - leafLen * 0.05f),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // --- Scan beam + soft glow band ---
        drawRect(
            color = accent.copy(alpha = 0.12f),
            topLeft = Offset(cx - maxHalf * 1.2f, beamY - 11.dp.toPx()),
            size = Size(maxHalf * 2.4f, 22.dp.toPx())
        )
        drawLine(
            color = Color.White.copy(alpha = 0.9f),
            start = Offset(cx - maxHalf * 1.18f, beamY),
            end = Offset(cx + maxHalf * 1.18f, beamY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // --- Energy spark travelling up the midrib ---
        val sparkY = baseY - leafLen * (0.04f + spark * 0.9f)
        drawCircle(accent.copy(alpha = 0.5f), 7.dp.toPx(), Offset(cx, sparkY))
        drawCircle(Color.White, 3.dp.toPx(), Offset(cx, sparkY))
    }
}
