package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PlantAnalysis
import com.example.ui.theme.Radius
import com.example.ui.theme.Spacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** One care topic shown in the guide. */
private data class CareTopic(
    val label: String,
    val icon: ImageVector,
    val headline: String,
    val advice: String,
    /** 1 (low) .. 4 (very high); null when the topic has no intensity. */
    val level: Int?,
    val levelLabel: String?,
    val scene: CareScene
)

private enum class CareScene { Water, Light, Fertilize, Prune, Repot }

/** Reads the 1..4 watering intensity from a code ("moderate") or French free text. */
internal fun waterLevel(raw: String): Int {
    val s = raw.lowercase()
    return when {
        "very_high" in s || "très" in s -> 4
        "high" in s || "élev" in s || "fréquent" in s || "abondant" in s -> 3
        "low" in s || "faible" in s || "peu" in s || "minimum" in s -> 1
        else -> 2
    }
}

/** Reads the 1..4 light intensity. `bright_indirect` must be tested before `direct`. */
internal fun lightLevel(raw: String): Int {
    val s = raw.lowercase()
    return when {
        "bright_indirect" in s || "lumineu" in s || "vive" in s -> 3
        "indirect" in s || "mi-ombre" in s || "tamis" in s -> 2
        "direct" in s || "plein soleil" in s -> 4
        "low" in s || "ombre" in s || "faible" in s -> 1
        else -> 3
    }
}

private val WATER_LABELS = listOf("Faible", "Modéré", "Élevé", "Très élevé")
private val LIGHT_LABELS = listOf("Ombre légère", "Lumière tamisée", "Vive, indirecte", "Plein soleil")

/** True when the user turned animations off in the system settings. */
@Composable
private fun reducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * Plant-specific care guide: pick a topic, see a short looping illustration of the
 * gesture and the advice for *this* plant. Animations are calm (2-3 s loops), carry
 * meaning (water falls into the pot, light reaches the leaves) and stop when the
 * system "remove animations" setting is on.
 */
@Composable
fun CareGuideSection(plant: PlantAnalysis, modifier: Modifier = Modifier) {
    val water = waterLevel(plant.waterNeeds)
    val light = lightLevel(plant.lightNeeds)
    val topics = remember(plant.id) {
        listOf(
            CareTopic("Arrosage", Icons.Rounded.Opacity, "Arroser au bon rythme", plant.careWatering, water, WATER_LABELS[water - 1], CareScene.Water),
            CareTopic("Lumière", Icons.Rounded.WbSunny, "Bien placer la plante", plant.lightNeeds.humanLight(), light, LIGHT_LABELS[light - 1], CareScene.Light),
            CareTopic("Engrais", Icons.Rounded.Grass, "Nourrir en saison", plant.careFertilizing, null, null, CareScene.Fertilize),
            CareTopic("Taille", Icons.Rounded.ContentCut, "Tailler proprement", plant.carePruning, null, null, CareScene.Prune),
            CareTopic("Rempotage", Icons.Rounded.LocalFlorist, "Rempoter sans stress", plant.careRepotting, null, null, CareScene.Repot)
        ).filter { it.advice.isNotBlank() }
    }
    if (topics.isEmpty()) return

    var selected by rememberSaveable(plant.id) { mutableIntStateOf(0) }
    val still = reducedMotion()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = Radius.ShapeXxl,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(Spacing.xl)) {
            Text("Guide d'entretien", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "Les bons gestes pour ${plant.plantName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Spacing.lg))

            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                topics.forEachIndexed { index, topic ->
                    FilterChip(
                        selected = index == selected,
                        onClick = { selected = index },
                        label = { Text(topic.label) },
                        leadingIcon = { Icon(topic.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
            Spacer(Modifier.height(Spacing.lg))

            AnimatedContent(
                targetState = topics[selected.coerceIn(topics.indices)],
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                label = "careTopic"
            ) { topic ->
                Column {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .semantics { contentDescription = "Illustration : ${topic.headline}" }
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = Radius.ShapeXl,
                            modifier = Modifier.fillMaxWidth().height(168.dp)
                        ) {}
                        CareSceneCanvas(topic.scene, topic.level ?: 2, still, Modifier.size(156.dp))
                    }
                    Spacer(Modifier.height(Spacing.lg))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            topic.headline,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (topic.level != null && topic.levelLabel != null) {
                            LevelMeter(topic.level, topic.levelLabel)
                        }
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    Text(topic.advice, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Four-step intensity meter with its text label (never colour alone). */
@Composable
private fun LevelMeter(level: Int, label: String) {
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.outlineVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Intensité : $label" }
    ) {
        Canvas(Modifier.size(width = 44.dp, height = 12.dp)) {
            val w = (size.width - 3 * 3.dp.toPx()) / 4
            repeat(4) { i ->
                drawRoundRect(
                    color = if (i < level) on else off,
                    topLeft = Offset(i * (w + 3.dp.toPx()), 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
        }
        Spacer(Modifier.width(Spacing.sm))
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
    }
}

private fun String.humanLight(): String = when (lightLevel(this)) {
    4 -> "Plein soleil : plusieurs heures de soleil direct par jour, près d'une fenêtre orientée sud."
    3 -> "Beaucoup de lumière, mais sans soleil direct brûlant : à 1 m d'une fenêtre lumineuse ou derrière un voilage."
    2 -> "Lumière tamisée : une pièce claire, loin des rayons directs."
    else -> "Tolère l'ombre légère : évitez tout de même les coins sombres."
}.let { generic -> if (this.length > 20) this else generic }

// ---------------------------------------------------------------------------
// Scenes — each drawn on a Canvas with theme colours so dark mode just works.
// ---------------------------------------------------------------------------

@Composable
private fun CareSceneCanvas(scene: CareScene, level: Int, still: Boolean, modifier: Modifier) {
    val t = if (still) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "care")
        val v by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
            label = "careLoop"
        )
        v
    }
    val sway = if (still) 0f else {
        val transition = rememberInfiniteTransition(label = "sway")
        val v by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "swayLoop"
        )
        v
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = ScenePalette(
        leaf = MaterialTheme.colorScheme.primary,
        leafLight = if (dark) Color(0xFF6FB98A) else Color(0xFF3F9A5F),
        pot = if (dark) Color(0xFFB0694A) else Color(0xFFB85F3A),
        soil = if (dark) Color(0xFF4A3426) else Color(0xFF5B3F2C),
        water = Color(0xFF3B8ED6),
        sun = Color(0xFFF2A516),
        ink = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Canvas(modifier) {
        when (scene) {
            CareScene.Water -> drawWatering(t, level, palette, sway)
            CareScene.Light -> drawLight(t, level, palette, sway)
            CareScene.Fertilize -> drawFertilize(t, palette, sway)
            CareScene.Prune -> drawPrune(t, palette, sway)
            CareScene.Repot -> drawRepot(t, palette, sway)
        }
    }
}

private class ScenePalette(
    val leaf: Color, val leafLight: Color, val pot: Color, val soil: Color,
    val water: Color, val sun: Color, val ink: Color
)

/** Pot + plant shared by every scene. [grow] scales the stem (0..1). */
private fun DrawScope.drawPottedPlant(p: ScenePalette, sway: Float, grow: Float = 1f, potWidth: Float = 0.46f) {
    val w = size.width; val h = size.height
    val potTop = h * 0.66f; val potBottom = h * 0.94f
    val half = w * potWidth / 2; val cx = w / 2
    val pot = Path().apply {
        moveTo(cx - half, potTop)
        lineTo(cx + half, potTop)
        lineTo(cx + half * 0.78f, potBottom)
        lineTo(cx - half * 0.78f, potBottom)
        close()
    }
    drawPath(pot, p.pot)
    drawRoundRect(p.pot, Offset(cx - half * 1.08f, potTop - h * 0.035f), Size(half * 2.16f, h * 0.05f), CornerRadius(6f))
    drawOval(p.soil, Offset(cx - half * 0.92f, potTop - h * 0.012f), Size(half * 1.84f, h * 0.035f))

    val stemTop = potTop - h * 0.42f * grow
    rotate(sway * 3f, pivot = Offset(cx, potTop)) {
        drawLine(p.leaf, Offset(cx, potTop), Offset(cx, stemTop), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
        val leaves = listOf(0.35f to -1f, 0.55f to 1f, 0.78f to -1f, 0.95f to 1f)
        leaves.forEach { (at, side) ->
            if (at <= grow + 0.05f) {
                val y = potTop - (potTop - stemTop) * (at / grow.coerceAtLeast(0.01f)).coerceAtMost(1f)
                drawLeaf(Offset(cx, y), side, w * 0.17f, if (side > 0) p.leaf else p.leafLight)
            }
        }
    }
}

private fun DrawScope.drawLeaf(base: Offset, side: Float, length: Float, color: Color) {
    val tip = Offset(base.x + side * length, base.y - length * 0.45f)
    val leaf = Path().apply {
        moveTo(base.x, base.y)
        quadraticBezierTo(base.x + side * length * 0.45f, base.y - length * 0.75f, tip.x, tip.y)
        quadraticBezierTo(base.x + side * length * 0.6f, base.y + length * 0.05f, base.x, base.y)
        close()
    }
    drawPath(leaf, color)
}

private fun DrawScope.drawWatering(t: Float, level: Int, p: ScenePalette, sway: Float) {
    drawPottedPlant(p, sway)
    val w = size.width; val h = size.height
    // Watering can, tilting in for the first half of the loop.
    val tilt = -18f - 14f * sin(t * PI.toFloat())
    val canCenter = Offset(w * 0.2f, h * 0.22f)
    rotate(tilt, pivot = canCenter) {
        drawRoundRect(p.water.copy(alpha = 0.9f), Offset(canCenter.x - w * 0.13f, canCenter.y - h * 0.08f), Size(w * 0.24f, h * 0.17f), CornerRadius(10f))
        drawLine(p.water, Offset(canCenter.x + w * 0.1f, canCenter.y), Offset(canCenter.x + w * 0.26f, canCenter.y - h * 0.08f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
        drawArc(p.water, 200f, 140f, false, Offset(canCenter.x - w * 0.1f, canCenter.y - h * 0.17f), Size(w * 0.16f, h * 0.14f), style = Stroke(w * 0.02f))
    }
    // Drops: more and denser for thirstier plants.
    val drops = 2 + level
    val spout = Offset(w * 0.42f, h * 0.2f)
    repeat(drops) { i ->
        val phase = (t + i.toFloat() / drops) % 1f
        val x = spout.x + (w * 0.5f - spout.x) * phase + i * 2f
        val y = spout.y + (h * 0.6f - spout.y) * phase
        drawCircle(p.water.copy(alpha = 1f - phase * 0.6f), radius = w * 0.018f, center = Offset(x, y))
    }
}

private fun DrawScope.drawLight(t: Float, level: Int, p: ScenePalette, sway: Float) {
    val w = size.width; val h = size.height
    val sun = Offset(w * 0.8f, h * 0.2f)
    val glow = 0.25f + 0.1f * level
    drawCircle(p.sun.copy(alpha = glow * 0.5f), radius = w * (0.12f + 0.025f * level) * (1f + 0.06f * sin(t * 2 * PI.toFloat())), center = sun)
    drawCircle(p.sun, radius = w * 0.08f, center = sun)
    val rays = 4 + level * 2
    repeat(rays) { i ->
        val a = (i.toFloat() / rays + t * 0.08f) * 2 * PI.toFloat()
        val inner = w * 0.11f; val outer = w * (0.15f + 0.02f * level)
        drawLine(p.sun.copy(alpha = 0.8f), Offset(sun.x + cos(a) * inner, sun.y + sin(a) * inner), Offset(sun.x + cos(a) * outer, sun.y + sin(a) * outer), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
    }
    // Light beam reaching the leaves; stronger for sun lovers.
    val beam = Path().apply {
        moveTo(sun.x, sun.y)
        lineTo(w * 0.36f, h * 0.38f)
        lineTo(w * 0.6f, h * 0.62f)
        close()
    }
    drawPath(beam, p.sun.copy(alpha = 0.06f * level))
    drawPottedPlant(p, sway * 0.5f)
}

private fun DrawScope.drawFertilize(t: Float, p: ScenePalette, sway: Float) {
    drawPottedPlant(p, sway)
    val w = size.width; val h = size.height
    repeat(6) { i ->
        val phase = (t + i / 6f) % 1f
        val x = w * (0.38f + 0.04f * i)
        val y = h * 0.1f + (h * 0.55f) * phase
        drawCircle(p.sun.copy(alpha = 1f - phase), radius = w * 0.014f, center = Offset(x, y))
    }
}

private fun DrawScope.drawPrune(t: Float, p: ScenePalette, sway: Float) {
    drawPottedPlant(p, sway)
    val w = size.width; val h = size.height
    // Scissors closing on a dry leaf tip, then opening again.
    val open = 0.5f + 0.5f * cos(t * 2 * PI.toFloat())
    val pivot = Offset(w * 0.74f, h * 0.3f)
    listOf(1f, -1f).forEach { s ->
        rotate(s * (8f + 22f * open), pivot = pivot) {
            drawLine(p.ink, pivot, Offset(pivot.x - w * 0.2f, pivot.y), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
            drawCircle(p.ink, radius = w * 0.04f, center = Offset(pivot.x + w * 0.06f, pivot.y + s * h * 0.03f), style = Stroke(w * 0.016f))
        }
    }
    val fall = (t * 1.4f).coerceAtMost(1f)
    if (open < 0.3f || fall > 0.2f) {
        drawCircle(p.soil, radius = w * 0.02f, center = Offset(w * 0.56f, h * 0.32f + h * 0.3f * fall))
    }
}

private fun DrawScope.drawRepot(t: Float, p: ScenePalette, sway: Float) {
    // The plant grows, then moves to a wider pot: grow (0..0.6), settle (0.6..1).
    val grow = (0.45f + t * 1.0f).coerceAtMost(1f)
    val widen = ((t - 0.6f) / 0.4f).coerceIn(0f, 1f)
    drawPottedPlant(p, sway, grow = grow, potWidth = 0.38f + 0.12f * widen)
}
