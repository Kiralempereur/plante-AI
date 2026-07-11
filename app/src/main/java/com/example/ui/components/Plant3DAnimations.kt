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
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pseudo-3D animation toolkit rendered with Compose Canvas: real 3D points are
 * projected through a small perspective camera and painted back-to-front, so a
 * particle cloud reads as a sphere, orbits read as tilted rings, and a helix
 * reads as a helix — no heavyweight 3D engine required.
 */

// ---------------------------------------------------------------------------
// 3D math core
// ---------------------------------------------------------------------------

private data class V3(val x: Float, val y: Float, val z: Float)

private fun V3.rotateY(a: Float): V3 {
    val c = cos(a); val s = sin(a)
    return V3(x * c + z * s, y, -x * s + z * c)
}

private fun V3.rotateX(a: Float): V3 {
    val c = cos(a); val s = sin(a)
    return V3(x, y * c - z * s, y * s + z * c)
}

private val LIGHT = V3(-0.4f, -0.7f, 0.6f).let {
    val len = sqrt(it.x * it.x + it.y * it.y + it.z * it.z)
    V3(it.x / len, it.y / len, it.z / len)
}

private data class Projected(val pos: Offset, val depth: Float, val z: Float)

private fun V3.project(center: Offset, radiusPx: Float, fov: Float = 3.2f): Projected {
    val depth = fov / (fov - z)
    return Projected(
        pos = Offset(center.x + x * radiusPx * depth, center.y + y * radiusPx * depth),
        depth = depth,
        z = z
    )
}

private fun fibonacciSphere(n: Int): List<V3> {
    val pts = ArrayList<V3>(n)
    val phi = (PI * (3.0 - sqrt(5.0))).toFloat()
    for (i in 0 until n) {
        val y = 1f - (i / (n - 1f)) * 2f
        val r = sqrt((1f - y * y).coerceAtLeast(0f))
        val theta = phi * i
        pts.add(V3(cos(theta) * r, y, sin(theta) * r))
    }
    return pts
}

private fun lambert(normal: V3): Float {
    val d = normal.x * LIGHT.x + normal.y * LIGHT.y + normal.z * LIGHT.z
    return (0.35f + 0.65f * ((d + 1f) / 2f)).coerceIn(0.2f, 1f)
}

private fun DrawScope.drawParticleSphere(
    center: Offset,
    radiusPx: Float,
    points: List<V3>,
    rotY: Float,
    rotX: Float,
    baseColor: Color,
    highlight: Color = Color.White,
    dotRadius: Float = 3.2f
) {
    val transformed = points
        .map { it.rotateY(rotY).rotateX(rotX) }
        .map { it to it.project(center, radiusPx) }
        .sortedBy { it.second.z }

    for ((normal, p) in transformed) {
        val light = lambert(normal)
        val front = (p.z + 1f) / 2f
        val color = lerpColor(baseColor, highlight, (light - 0.6f).coerceIn(0f, 1f) * front)
        drawCircle(
            color = color.copy(alpha = (0.25f + 0.75f * front) * color.alpha),
            radius = dotRadius * p.depth,
            center = p.pos
        )
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = a.alpha + (b.alpha - a.alpha) * u
    )
}

/** A point on a unit circle (XZ plane), tilted around X then spun around Y. */
private fun orbitPoint(angle: Float, tiltX: Float, spinY: Float): V3 =
    V3(cos(angle), 0f, sin(angle)).rotateX(tiltX).rotateY(spinY)

// ---------------------------------------------------------------------------
// Diagnostic detail animations
// ---------------------------------------------------------------------------

/** A rotating water sphere feeds a stream of droplets that splash into ripples. */
@Composable
fun WateringAnimation3D(size: Dp = 150.dp) {
    val t = rememberInfiniteTransition(label = "water3d")
    val spin by t.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    val flow by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "flow")
    val ripple by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "ripple")
    val points = remember { fibonacciSphere(100) }
    val ring = remember { List(20) { i -> (2 * PI * i / 20).toFloat() } }

    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width * 0.5f, this.size.height * 0.34f)
        val r = this.size.minDimension * 0.2f

        drawCircle(Color(0xFF2196F3).copy(alpha = 0.10f), r * 2f, c)
        drawParticleSphere(c, r, points, spin, 0.5f, Color(0xFF1565C0), Color(0xFF9AD9FF), 3.2f)

        // Orbiting droplet ring around the sphere
        val orbit = ring.map { orbitPoint(it, 1.15f, spin * 1.4f).project(c, r * 1.5f) }.sortedBy { it.z }
        for (p in orbit) {
            val front = (p.z + 1f) / 2f
            drawCircle(Color(0xFF64B5F6).copy(alpha = 0.25f + 0.6f * front), (2f + 2f * front).dp.toPx(), p.pos)
        }

        // Stream of droplets with trailing fade
        val startY = c.y + r + 4.dp.toPx()
        val endY = this.size.height * 0.8f
        for (k in 0 until 4) {
            val prog = (flow + k * 0.25f) % 1f
            val y = startY + (endY - startY) * prog
            val a = (1f - prog).coerceIn(0.2f, 1f)
            val dr = (5.dp.toPx()) * (1f - 0.3f * prog)
            drawCircle(Color(0xFF42A5F5).copy(alpha = a), dr, Offset(c.x, y))
            drawCircle(Color.White.copy(alpha = 0.6f * a), dr * 0.35f, Offset(c.x - dr * 0.3f, y - dr * 0.3f))
        }

        // Pool + staggered ripple rings
        val poolY = this.size.height * 0.86f
        drawOval(Color(0xFF2196F3).copy(alpha = 0.18f), Offset(c.x - r * 1.6f, poolY - 5.dp.toPx()), Size(r * 3.2f, 12.dp.toPx()))
        for (k in 0 until 2) {
            val rp = (ripple + k * 0.5f) % 1f
            drawOval(
                color = Color(0xFF64B5F6).copy(alpha = (1f - rp) * 0.6f),
                topLeft = Offset(c.x - r * (0.5f + rp * 1.4f), poolY - 4.dp.toPx()),
                size = Size(r * 2f * (0.5f + rp * 1.4f), 9.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

/** A shimmering sun core with rotating volumetric rays and orbiting light sparks. */
@Composable
fun SunlightAnimation3D(size: Dp = 150.dp) {
    val t = rememberInfiniteTransition(label = "sun3d")
    val spin by t.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    val orbit by t.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart), label = "orbit")
    val pulse by t.animateFloat(0.9f, 1.12f, infiniteRepeatable(tween(1300, easing = EaseInOutSine), RepeatMode.Reverse), label = "pulse")
    val core = remember { fibonacciSphere(72) }
    val rays = remember { List(16) { i -> (2 * PI * i / 16).toFloat() } }
    val sparks = remember { List(10) { i -> (2 * PI * i / 10).toFloat() } }

    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
        val r = this.size.minDimension * 0.15f

        drawCircle(Color(0xFFFFC107).copy(alpha = 0.12f), r * 3.4f * pulse, c)
        drawCircle(Color(0xFFFFD54F).copy(alpha = 0.10f), r * 2.3f * pulse, c)

        // Volumetric rays rotating in the leaf plane
        for (a in rays) {
            val d = orbitPoint(a, 0.6f, spin)
            val inner = V3(d.x * 1.35f, d.y * 1.35f, d.z * 1.35f).project(c, r)
            val outer = V3(d.x * (2.3f + 0.3f * pulse), d.y * (2.3f + 0.3f * pulse), d.z * (2.3f + 0.3f * pulse)).project(c, r)
            val front = (d.z + 1f) / 2f
            drawLine(Color(0xFFFFB300).copy(alpha = 0.2f + 0.6f * front), inner.pos, outer.pos, (2f + 2.5f * front).dp.toPx(), StrokeCap.Round)
        }

        drawParticleSphere(c, r, core, spin, 0.55f, Color(0xFFFF8F00), Color(0xFFFFF59D), 4f)
        drawCircle(Color(0xFFFFF9C4).copy(alpha = 0.9f), r * 0.35f, Offset(c.x - r * 0.25f, c.y - r * 0.3f))

        // Orbiting light sparks on a tilted ring
        val orbitPts = sparks.map { orbitPoint(it + orbit, 1.0f, spin * 0.5f).project(c, r * 2.9f) }.sortedBy { it.z }
        for (p in orbitPts) {
            val front = (p.z + 1f) / 2f
            drawCircle(Color(0xFFFFE082).copy(alpha = 0.3f + 0.6f * front), (1.5f + 2f * front).dp.toPx(), p.pos)
        }
    }
}

/** A seed sprouts: stem grows, leaves unfurl one by one, pollen drifts up, a bud blooms. */
@Composable
fun GrowthAnimation3D(size: Dp = 150.dp) {
    val t = rememberInfiniteTransition(label = "growth3d")
    val grow by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "grow")
    val sway by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(2000, easing = EaseInOutSine), RepeatMode.Reverse), label = "sway")
    val pollen by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "pollen")

    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val baseX = w * 0.5f
        val baseY = h * 0.88f
        val swayX = sway * 10.dp.toPx()

        // Soil mound
        drawOval(Color(0xFF5D4037).copy(alpha = 0.5f), Offset(baseX - w * 0.3f, baseY - 8.dp.toPx()), Size(w * 0.6f, 18.dp.toPx()))
        drawOval(Color(0xFF6D4C41).copy(alpha = 0.35f), Offset(baseX - w * 0.22f, baseY - 4.dp.toPx()), Size(w * 0.44f, 10.dp.toPx()))

        val stemTopY = baseY - (h * 0.6f * grow)
        // Curved stem
        val stem = androidx.compose.ui.graphics.Path().apply {
            moveTo(baseX, baseY)
            quadraticBezierTo(baseX + swayX * 0.5f, (baseY + stemTopY) / 2f, baseX + swayX, stemTopY)
        }
        drawPath(stem, Color(0xFF2E7D32), style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))

        // Leaves unfurl sequentially along the stem
        val leaves = 5
        for (i in 0 until leaves) {
            val stage = (i + 1) / (leaves + 1f)
            val local = ((grow - stage * 0.7f) / 0.3f).coerceIn(0f, 1f)
            if (local <= 0f) continue
            val ly = baseY - (h * 0.6f * grow) * stage
            val lx = baseX + swayX * stage
            val side = if (i % 2 == 0) 1f else -1f
            rotate(degrees = side * 32f * local + sway * 4f, pivot = Offset(lx, ly)) {
                drawOval(
                    color = lerpColor(Color(0xFF43A047), Color(0xFF81C784), i / leaves.toFloat()),
                    topLeft = Offset(if (side > 0) lx else lx - 30.dp.toPx() * local, ly - 8.dp.toPx() * local),
                    size = Size(30.dp.toPx() * local, 16.dp.toPx() * local)
                )
                // leaf midrib
                drawLine(Color(0xFF2E7D32).copy(alpha = 0.6f), Offset(lx, ly), Offset(lx + side * 28.dp.toPx() * local, ly), 1.5.dp.toPx(), StrokeCap.Round)
            }
        }

        // Blooming bud at the tip
        if (grow > 0.85f) {
            val bloom = ((grow - 0.85f) / 0.15f).coerceIn(0f, 1f)
            for (p in 0 until 6) {
                val a = (2 * PI * p / 6).toFloat()
                drawOval(
                    color = Color(0xFFF06292).copy(alpha = 0.9f),
                    topLeft = Offset(baseX + swayX + cos(a) * 7.dp.toPx() * bloom - 4.dp.toPx(), stemTopY + sin(a) * 7.dp.toPx() * bloom - 4.dp.toPx()),
                    size = Size(8.dp.toPx() * bloom, 8.dp.toPx() * bloom)
                )
            }
            drawCircle(Color(0xFFFFD54F), 4.dp.toPx() * bloom, Offset(baseX + swayX, stemTopY))
        }

        // Drifting pollen particles
        for (k in 0 until 5) {
            val prog = (pollen + k * 0.2f) % 1f
            val px = baseX + swayX + (k - 2) * 12.dp.toPx()
            val py = baseY - h * 0.7f * prog
            drawCircle(Color(0xFFC5E1A5).copy(alpha = (1f - prog) * 0.7f), 2.dp.toPx(), Offset(px, py))
        }
    }
}

/** A 3D atom: a glowing nucleus with electrons orbiting on three tilted rings.
 *  Red + warning glyph when toxic, green + check when safe. */
@Composable
fun ToxicityAnimation3D(isToxic: Boolean, size: Dp = 150.dp) {
    val t = rememberInfiniteTransition(label = "tox3d")
    val spin by t.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    val e by t.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "electrons")
    val pulse by t.animateFloat(0.9f, 1.12f, infiniteRepeatable(tween(1100, easing = EaseInOutSine), RepeatMode.Reverse), label = "pulse")
    val nucleus = remember { fibonacciSphere(40) }
    val ringPts = remember { List(28) { i -> (2 * PI * i / 28).toFloat() } }

    val base = if (isToxic) Color(0xFFD32F2F) else Color(0xFF2E7D32)
    val glow = if (isToxic) Color(0xFFFF8A80) else Color(0xFFA5D6A7)

    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
        val R = this.size.minDimension * 0.34f

        drawCircle(base.copy(alpha = 0.10f), R * 1.15f * pulse, c)

        // Three orbital rings with different tilts; electrons ride each ring
        val tilts = listOf(0.5f, 1.6f, 2.5f)
        val phases = listOf(0f, 2.1f, 4.2f)
        tilts.forEachIndexed { idx, tilt ->
            val path = ringPts.map { orbitPoint(it, tilt, spin + idx).project(c, R) }.sortedBy { it.z }
            for (p in path) {
                val front = (p.z + 1f) / 2f
                drawCircle(glow.copy(alpha = (0.05f + 0.22f * front)), 1.4.dp.toPx(), p.pos)
            }
            // electron
            val ep = orbitPoint(e + phases[idx], tilt, spin + idx).project(c, R)
            val front = (ep.z + 1f) / 2f
            drawCircle(glow.copy(alpha = 0.3f), 6.dp.toPx() * front + 2.dp.toPx(), ep.pos)
            drawCircle(base, 3.dp.toPx() * (0.6f + 0.4f * front), ep.pos)
        }

        // Nucleus
        drawParticleSphere(c, R * 0.32f, nucleus, spin * 2f, 0.4f, base, glow, 3f)

        // Verdict glyph
        val g = R * 0.22f
        if (isToxic) {
            drawLine(Color.White, Offset(c.x - g, c.y - g), Offset(c.x + g, c.y + g), 3.dp.toPx(), StrokeCap.Round)
            drawLine(Color.White, Offset(c.x + g, c.y - g), Offset(c.x - g, c.y + g), 3.dp.toPx(), StrokeCap.Round)
        } else {
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(c.x - g, c.y)
                lineTo(c.x - g * 0.2f, c.y + g * 0.9f)
                lineTo(c.x + g * 1.1f, c.y - g * 0.9f)
            }
            drawPath(p, Color.White, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/** A rotating 3D DNA double helix with connecting rungs — the "genetic family". */
@Composable
fun FamilyAnimation3D(size: Dp = 150.dp) {
    val t = rememberInfiniteTransition(label = "family3d")
    val spin by t.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    val turns = 2.4f
    val nodes = 26

    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
        val helixR = this.size.minDimension * 0.2f
        val halfH = this.size.minDimension * 0.34f

        data class Dot(val pos: Offset, val z: Float, val strand: Int, val idx: Int)
        val dots = ArrayList<Dot>()
        for (i in 0 until nodes) {
            val f = i / (nodes - 1f)
            val y = -halfH + 2f * halfH * f
            val ang = spin + f * turns * 2f * PI.toFloat()
            for (s in 0..1) {
                val a = ang + if (s == 1) PI.toFloat() else 0f
                val x = cos(a) * helixR
                val z = sin(a)
                val depth = 3.2f / (3.2f - z)
                dots.add(Dot(Offset(c.x + x * depth, c.y + y * depth * 0.5f + y * 0.5f), z, s, i))
            }
        }
        // Rungs
        for (i in 0 until nodes) {
            val aA = dots.first { it.idx == i && it.strand == 0 }
            val bB = dots.first { it.idx == i && it.strand == 1 }
            if (i % 2 == 0) {
                val front = ((aA.z + bB.z) / 2f + 1f) / 2f
                drawLine(Color(0xFF80CBC4).copy(alpha = 0.2f + 0.5f * front), aA.pos, bB.pos, 2.dp.toPx())
            }
        }
        // Strand dots back-to-front
        for (d in dots.sortedBy { it.z }) {
            val front = (d.z + 1f) / 2f
            val col = if (d.strand == 0) Color(0xFF2E7D32) else Color(0xFF00897B)
            val depth = 3.2f / (3.2f - d.z)
            drawCircle(col.copy(alpha = 0.35f + 0.65f * front), (4.dp.toPx()) * depth * (0.6f + 0.4f * front), d.pos)
            drawCircle(Color.White.copy(alpha = 0.4f * front), 1.2.dp.toPx() * depth, Offset(d.pos.x - 1.5f, d.pos.y - 1.5f))
        }
    }
}

/** A rotating wireframe globe with a star field, orbiting satellite and a pinging marker. */
@Composable
fun OriginAnimation3D(size: Dp = 150.dp) {
    val t = rememberInfiniteTransition(label = "origin3d")
    val spin by t.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    val sat by t.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart), label = "sat")
    val ping by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "ping")

    val grid = remember {
        val pts = ArrayList<V3>()
        for (lat in -60..60 step 30) {
            val phi = (lat * PI / 180).toFloat()
            for (lon in 0 until 360 step 12) {
                val th = (lon * PI / 180).toFloat()
                pts.add(V3(cos(phi) * cos(th), sin(phi), cos(phi) * sin(th)))
            }
        }
        for (lon in 0 until 360 step 30) {
            val th = (lon * PI / 180).toFloat()
            for (lat in -78..78 step 12) {
                val phi = (lat * PI / 180).toFloat()
                pts.add(V3(cos(phi) * cos(th), sin(phi), cos(phi) * sin(th)))
            }
        }
        pts
    }
    val stars = remember { List(26) { Offset((it * 97 % 100) / 100f, (it * 53 % 100) / 100f) } }
    val marker = remember { V3(cos(0.6f) * cos(1f), sin(0.6f), cos(0.6f) * sin(1f)) }

    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
        val r = this.size.minDimension * 0.3f

        // Star field
        for ((i, s) in stars.withIndex()) {
            val tw = 0.3f + 0.7f * abs(sin(spin * 2f + i))
            drawCircle(Color.White.copy(alpha = 0.15f + 0.35f * tw), 1.2.dp.toPx(), Offset(s.x * this.size.width, s.y * this.size.height))
        }

        drawCircle(Color(0xFF00ACC1).copy(alpha = 0.12f), r * 1.3f, c)
        drawCircle(Color(0xFF00ACC1).copy(alpha = 0.5f), r, c, style = Stroke(width = 1.5.dp.toPx()))

        val projected = grid.map { it.rotateY(spin).rotateX(0.5f).project(c, r) }.sortedBy { it.z }
        for (p in projected) {
            val front = (p.z + 1f) / 2f
            drawCircle(Color(0xFF4DD0E1).copy(alpha = 0.12f + 0.7f * front), (1.3f + 1.2f * front).dp.toPx(), p.pos)
        }

        // Location marker with ping
        val m = marker.rotateY(spin).rotateX(0.5f)
        if (m.z > -0.15f) {
            val mp = m.project(c, r)
            drawCircle(Color(0xFFFF5252).copy(alpha = (1f - ping) * 0.6f), (14.dp.toPx()) * ping, mp.pos, style = Stroke(width = 2.dp.toPx()))
            drawCircle(Color(0xFFFF5252), 4.dp.toPx() * mp.depth, mp.pos)
        }

        // Orbiting satellite
        val sp = orbitPoint(sat, 1.2f, spin * 0.3f).project(c, r * 1.35f)
        drawCircle(Color.White, 3.dp.toPx() * sp.depth, sp.pos)
        drawCircle(Color(0xFF80DEEA).copy(alpha = 0.5f), 5.dp.toPx() * sp.depth, sp.pos)
    }
}

// ---------------------------------------------------------------------------
// Splash hero
// ---------------------------------------------------------------------------

/**
 * Branded 3D orb for the splash: a sphere of particles that assembles from a
 * scattered cloud, wrapped by a brighter counter-rotating orbital ring.
 * [assemble] (0..1) drives the intro convergence.
 */
@Composable
fun SplashOrb3D(
    assemble: Float,
    coreColor: Color,
    haloColor: Color,
    size: Dp = 220.dp
) {
    val t = rememberInfiniteTransition(label = "splashOrb")
    val spin by t.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    val ringSpin by t.animateFloat((2f * PI).toFloat(), 0f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "ringSpin")
    val breathe by t.animateFloat(0.97f, 1.05f, infiniteRepeatable(tween(2600, easing = EaseInOutSine), RepeatMode.Reverse), label = "breathe")
    val corePoints = remember { fibonacciSphere(150) }
    val ringPoints = remember { List(48) { i -> (2 * PI * i / 48).toFloat() } }

    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
        val baseR = this.size.minDimension * 0.3f * breathe
        val scatter = 1f + (1f - assemble) * 1.6f
        val r = baseR * scatter

        drawCircle(haloColor.copy(alpha = 0.10f * assemble), baseR * 1.9f, c)
        drawCircle(coreColor.copy(alpha = 0.08f * assemble), baseR * 1.4f, c)

        drawParticleSphere(c, r, corePoints, spin, 0.42f, coreColor.copy(alpha = 0.35f + 0.65f * assemble), haloColor, 3.0f)

        val ring = ringPoints.map { orbitPoint(it, 1.15f, ringSpin).project(c, baseR * 1.25f) }.sortedBy { it.z }
        for (p in ring) {
            val front = (p.z + 1f) / 2f
            drawCircle(haloColor.copy(alpha = (0.2f + 0.8f * front) * assemble), (1.6f + 1.6f * front).dp.toPx(), p.pos)
        }
    }
}
