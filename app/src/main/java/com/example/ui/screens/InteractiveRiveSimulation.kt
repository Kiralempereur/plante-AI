package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun InteractiveRiveSimulationSection(
    plantToxicity: String = "Medium",
    lightNeeds: String = "high",
    waterNeeds: String = "moderate"
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Arrosage 💧", "Radar Toxicité ⚠️", "Écorché 🔬", "Croissance 🌱")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Animation,
                    contentDescription = "Interactive engine icon",
                    tint = BrandGreenPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Simulateur Interactif Rive",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandGreenPrimary
                )
            }
            Text(
                text = "Animations & State Machines interactives (Compose + Dart-Rive Specs disponibles)",
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                divider = {},
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = BrandGreenPrimary
                        )
                    }
                },
                edgePadding = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) BrandGreenPrimary else Color.DarkGray
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedTab) {
                0 -> WateringStatusWidget(waterNeeds = waterNeeds)
                1 -> ToxicityRadarWidget(plantToxicity = plantToxicity)
                2 -> PlantVascularSystemWidget()
                3 -> GrowthSimulatorWidget()
            }
        }
    }
}

// ==========================================
// 1. WateringStatusWidget Component
// ==========================================
@Composable
fun WateringStatusWidget(waterNeeds: String) {
    var waterLevel by remember { mutableStateOf(45f) }
    var isThirsty by remember { mutableStateOf(false) }
    var weatherMode by remember { mutableStateOf("Soleil ☀️") }

    LaunchedEffect(waterLevel) {
        // Automatically mark thin threshold level as thirsty
        isThirsty = waterLevel < 35f
    }

    val scaffoldState = rememberInfiniteTransition(label = "plant_bounce")
    val bounceAnim by scaffoldState.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Animation Box drawing State Machine levels
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    when (weatherMode) {
                        "Soleil ☀️" -> Brush.verticalGradient(listOf(Color(0xFFFFF9C4), Color(0xFFE8F5E9)))
                        "Pluie 🌧️" -> Brush.verticalGradient(listOf(Color(0xFFCFD8DC), Color(0xFFECEFF1)))
                        else -> Brush.verticalGradient(listOf(Color(0xFFE0F7FA), Color(0xFFE2F0E7)))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasWidth = size.width
                val canvasHeight = size.height

                // Draw clouds if cloudy or rainy
                if (weatherMode != "Soleil ☀️") {
                    drawCircle(Color.LightGray.copy(alpha = 0.5f), radius = 40.dp.toPx(), center = Offset(50.dp.toPx(), 40.dp.toPx()))
                    drawCircle(Color.LightGray.copy(alpha = 0.4f), radius = 30.dp.toPx(), center = Offset(90.dp.toPx(), 45.dp.toPx()))
                } else {
                    // Draw Sun
                    drawCircle(Color(0xFFFFB300), radius = 24.dp.toPx(), center = Offset(canvasWidth - 50.dp.toPx(), 40.dp.toPx()))
                }

                // Draw water wave container representing waterLevel
                val waveHeight = (waterLevel / 100f) * 120.dp.toPx()
                val path = Path().apply {
                    moveTo(0f, canvasHeight)
                    lineTo(0f, canvasHeight - waveHeight)
                    // Cosine wave drawing
                    for (x in 0..(canvasWidth.toInt()) step 10) {
                        val waveOffset = sin((x.toFloat() / canvasWidth) * 4 * PI + (bounceAnim * PI)).toFloat() * 6.dp.toPx()
                        lineTo(x.toFloat(), canvasHeight - waveHeight + waveOffset)
                    }
                    lineTo(canvasWidth, canvasHeight)
                    close()
                }
                drawPath(path, color = Color(0xFF2196F3).copy(alpha = 0.25f))
            }

            // Central Drooping/Upright plant representation
            val stemAngle = if (isThirsty) 35f else 0f
            val plantTint = if (isThirsty) Color(0xFF8D6E63) else BrandGreenPrimary
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .graphicsLayer {
                        // Rotation anchors drooping
                        this.rotationZ = stemAngle + (bounceAnim * 2f)
                    }
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(plantTint.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFlorist,
                        contentDescription = "Plante animée",
                        tint = plantTint,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp, 24.dp)
                        .background(Color(0xFF795548), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                )
            }

            // Bottom Left status pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(100.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isThirsty) "Besoin d'arrosage 🪵 (Terre sèche)" else "Terreau bien hydraté ✨",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isThirsty) HealthCritical else HealthExcellent
                )
            }

            // Bottom Right status pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(100.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "waterLevel : ${waterLevel.toInt()}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0D47A1)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Interactivity Sliders & Configurations
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Humidité simulée (waterLevel)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
            Text("${waterLevel.toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandGreenPrimary)
        }
        Slider(
            value = waterLevel,
            onValueChange = { waterLevel = it },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = BrandGreenPrimary,
                activeTrackColor = BrandGreenPrimary,
                inactiveTrackColor = BrandGreenContainer.copy(alpha = 0.4f)
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Weather modifier selects
            val weathers = listOf("Soleil ☀️", "Pluie 🌧️", "Nuageux ☁️")
            weathers.forEach { weather ->
                IconButton(
                    onClick = { 
                        weatherMode = weather
                        if (weather == "Pluie 🌧️") {
                            waterLevel = (waterLevel + 15f).coerceAtMost(100f)
                        } else if (weather == "Soleil ☀️") {
                            waterLevel = (waterLevel - 10f).coerceAtLeast(0f)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (weatherMode == weather) BrandGreenContainer.copy(alpha = 0.5f) else Color(0xFFF5F5F5))
                        .border(1.dp, if (weatherMode == weather) BrandGreenPrimary else Color.Transparent, RoundedCornerShape(8.dp))
                ) {
                    Text(weather, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                // Instantly trigger watering animation adding +30
                waterLevel = (waterLevel + 30f).coerceAtMost(100f)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.WaterDrop, contentDescription = "Arroser", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Actionner Arrosage (+30%) 💧", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

// ==========================================
// 2. ToxicityRadarWidget Component
// ==========================================
data class HouseholdProfile(val hasCats: Boolean, val hasDogs: Boolean, val hasKids: Boolean)

@Composable
fun ToxicityRadarWidget(plantToxicity: String) {
    var hasCats by remember { mutableStateOf(true) }
    var hasDogs by remember { mutableStateOf(false) }
    var hasKids by remember { mutableStateOf(true) }

    // Computes dangerLevel (0 to 3) mathematically depending on properties
    val dangerLevel = remember(hasCats, hasDogs, hasKids, plantToxicity) {
        val isPlantsToxic = plantToxicity.lowercase() != "none" && plantToxicity.lowercase() != "low"
        if (!isPlantsToxic) 0 else {
            var score = 0
            if (hasCats) score += 1
            if (hasDogs) score += 1
            if (hasKids) score += 1
            score.coerceIn(0, 3)
        }
    }

    // Infinite radar pings animation
    val pulseState = rememberInfiniteTransition(label = "radar_pings")
    val pulseRadius by pulseState.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseOutQuad),
            repeatMode = RepeatMode.Restart
        ),
        label = "ping"
    )

    val sonarSweepAngle by pulseState.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    val dangerColor = when (dangerLevel) {
        0 -> Color(0xFF2E7D32) // Soft Green
        1 -> Color(0xFFFBC02D) // Yellow Amber
        2 -> Color(0xFFF57C00) // Orange Warning
        else -> Color(0xFFD32F2F) // Critical Red
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Radar Graphics Screen
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BrandDarkBg),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radiusMax = size.minDimension / 2
                    val center = Offset(size.width / 2, size.height / 2)

                    // Draw concentric rings
                    drawCircle(Color.Green.copy(alpha = 0.1f), radius = radiusMax * 0.33f, center = center, style = Stroke(1.dp.toPx()))
                    drawCircle(Color.Green.copy(alpha = 0.1f), radius = radiusMax * 0.66f, center = center, style = Stroke(1.dp.toPx()))
                    drawCircle(Color.Green.copy(alpha = 0.1f), radius = radiusMax * 1.0f, center = center, style = Stroke(1.dp.toPx()))

                    // Draw Radar ping pulse
                    drawCircle(
                        color = dangerColor.copy(alpha = (1.0f - pulseRadius) * 0.5f),
                        radius = radiusMax * pulseRadius,
                        center = center,
                        style = Stroke(3.dp.toPx())
                    )

                    // Draw sonar radial divider
                    val lineLength = radiusMax
                    val angleRad = (sonarSweepAngle * PI / 180f).toFloat()
                    val lineEnd = Offset(
                        center.x + lineLength * sin(angleRad),
                        center.y - lineLength * kotlin.math.cos(angleRad)
                    )
                    drawLine(
                        color = dangerColor.copy(alpha = 0.4f),
                        start = center,
                        end = lineEnd,
                        strokeWidth = 2.dp.toPx()
                    )

                    // Central glowing core
                    drawCircle(dangerColor, radius = 6.dp.toPx(), center = center)
                }

                // Small badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(6.dp)
                        .background(dangerColor.copy(alpha = 0.9f), RoundedCornerShape(100.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("DANGER : $dangerLevel/3", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Information and Profile Selector
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Profil Foyer Cohorte",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BrandGreenPrimary
                )
                Text(
                    text = "L'index Rive 'dangerLevel' se recalcule dynamiquement.",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                // Selectors as Row items
                ProfileRowItem(label = "Chats", checked = hasCats, onValueChange = { hasCats = it })
                ProfileRowItem(label = "Chiens", checked = hasDogs, onValueChange = { hasDogs = it })
                ProfileRowItem(label = "Enfants", checked = hasKids, onValueChange = { hasKids = it })
            }
        }

        // Descriptive diagnostic details
        Card(
            colors = CardDefaults.cardColors(containerColor = dangerColor.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, dangerColor.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = when (dangerLevel) {
                        0 -> "✅ ESPÈCE INOFFENSIVE"
                        1 -> "⚠️ DANGER MINIME"
                        2 -> "🚨 TOXICITÉ SÉVÈRE POUR VOS PROCHES"
                        else -> "☠️ CRITIQUE : VÉGÉTAL ULTRA-TOXIQUE"
                    },
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    color = dangerColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when (dangerLevel) {
                        0 -> "Cette plante (${plantToxicity}) ne pose aucun risque d'intoxication, même pour les animaux curieux."
                        1 -> "La toxicité est légère. Écartez simplement la plante du passage pour éviter des irritations bénignes."
                        2 -> "Ingestion dangereuse. Le contact avec des sécrétions peut générer d'importants désordres hépatiques."
                        else -> "Urgente mise hors de portée requise ! Des risques d'asphyxie et de paralysie grave existent pour les félins ou jeunes enfants."
                    },
                    fontSize = 11.sp,
                    color = Color.DarkGray,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
fun ProfileRowItem(label: String, checked: Boolean, onValueChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.DarkGray)
        Checkbox(
            checked = checked,
            onCheckedChange = onValueChange,
            colors = CheckboxDefaults.colors(checkedColor = BrandGreenPrimary)
        )
    }
}

// ==========================================
// 3. PlantVascularSystemWidget Component
// ==========================================
@Composable
fun PlantVascularSystemWidget() {
    var rootHealth by remember { mutableStateOf(80f) }
    var triggerHealAnimation by remember { mutableStateOf(false) }
    var healProgress by remember { mutableStateOf(0f) }
    val scope = rememberCoroutineScope()

    val coroutineTransition = rememberInfiniteTransition(label = "pulse_flow")
    val flowOffset by coroutineTransition.animateFloat(
        initialValue = 0f,
        targetValue = 180f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fluid_flow"
    )

    // Animated color depending on root health
    val vascularColor by animateColorAsState(
        targetValue = when {
            rootHealth > 75f -> Color(0xFF4CAF50) // Healthy Green
            rootHealth > 35f -> Color(0xFFFFB300) // Moderate Amber
            else -> Color(0xFFE53935) // Sickly Red
        },
        animationSpec = tween(500),
        label = "color_shift"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BrandDarkSurface),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f

                // Draw Plant Anatomical Vascular map lines
                // 1. Root structure at the bottom
                val rootPath = Path().apply {
                    moveTo(cx, cy + 20.dp.toPx())
                    // Left main root branch
                    cubicTo(cx - 20.dp.toPx(), cy + 40.dp.toPx(), cx - 40.dp.toPx(), cy + 50.dp.toPx(), cx - 50.dp.toPx(), cy + 80.dp.toPx())
                    // Right main root branch
                    moveTo(cx, cy + 20.dp.toPx())
                    cubicTo(cx + 20.dp.toPx(), cy + 40.dp.toPx(), cx + 45.dp.toPx(), cy + 55.dp.toPx(), cx + 55.dp.toPx(), cy + 85.dp.toPx())
                    // Center taproot
                    moveTo(cx, cy + 25.dp.toPx())
                    lineTo(cx, cy + 90.dp.toPx())
                }
                drawPath(rootPath, color = vascularColor, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))

                // 2. Central trunk / vascular tubes
                drawLine(
                    color = vascularColor,
                    start = Offset(cx, cy + 20.dp.toPx()),
                    end = Offset(cx, cy - 50.dp.toPx()),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // 3. Leaf veins and leaves
                val branchesPath = Path().apply {
                    // Left branch
                    moveTo(cx, cy - 20.dp.toPx())
                    quadraticTo(cx - 30.dp.toPx(), cy - 40.dp.toPx(), cx - 50.dp.toPx(), cy - 45.dp.toPx())
                    // Right branch
                    moveTo(cx, cy - 30.dp.toPx())
                    quadraticTo(cx + 35.dp.toPx(), cy - 52.dp.toPx(), cx + 55.dp.toPx(), cy - 58.dp.toPx())
                }
                drawPath(branchesPath, color = vascularColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

                // Animated glowing mineral fluid particles rising up the vascular tubes
                if (!triggerHealAnimation) {
                    val flowRadius = 4.dp.toPx()
                    drawCircle(Color.Cyan, radius = flowRadius, center = Offset(cx, (cy + 75.dp.toPx() - flowOffset % 150.dp.toPx())))
                } else {
                    // Draw localized green circular healing pulse rings moving upwards
                    val ringY = (cy + 90.dp.toPx()) - (healProgress * 150.dp.toPx())
                    drawCircle(
                        color = Color.Cyan.copy(alpha = 0.8f),
                        radius = 16.dp.toPx(),
                        center = Offset(cx, ringY),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(Color.Cyan, radius = 6.dp.toPx(), center = Offset(cx, ringY))
                }
            }

            // Overlay labels
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(100.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("Écorché de circulation de sève", fontSize = 10.sp, color = Color.White)
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(100.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Santé des Racines (rootHealth) : ${rootHealth.toInt()}%",
                    fontSize = 11.sp,
                    color = vascularColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Slider for manual rootHealth adjustments
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("État racinaire (rootHealth)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
            Text("${rootHealth.toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = vascularColor)
        }
        Slider(
            value = rootHealth,
            onValueChange = { rootHealth = it },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = vascularColor,
                activeTrackColor = vascularColor,
                inactiveTrackColor = Color.LightGray
            )
        )

        // Trigger onHeal animation button
        Button(
            onClick = {
                if (!triggerHealAnimation) {
                    scope.launch {
                        triggerHealAnimation = true
                        healProgress = 0f
                        // Phase 1: Animate wave rising
                        while (healProgress < 1f) {
                            healProgress += 0.05f
                            delay(40)
                        }
                        // Phase 2: smoothly restore rootState to 100
                        val targetHealth = 100f
                        val startHealth = rootHealth
                        val steps = 20
                        for (i in 1..steps) {
                            rootHealth = startHealth + (targetHealth - startHealth) * (i.toFloat() / steps)
                            delay(30)
                        }
                        triggerHealAnimation = false
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = "onHeal", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Déclencher Guérison (onHeal Trigger) ✨", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

// ==========================================
// 4. GrowthSimulatorWidget Component
// ==========================================
@Composable
fun GrowthSimulatorWidget() {
    var yearsPassed by remember { mutableStateOf(1f) }

    val infiniteSwayTransition = rememberInfiniteTransition(label = "breeze_sway")
    val swayCorrection by infiniteSwayTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breeze_offset"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.radialGradient(listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9)))),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 12.dp)
            ) {
                val cx = size.width / 2
                val cy = size.height

                // Growth parameter conversions
                val heightScale = 40.dp.toPx() + (yearsPassed * 22.dp.toPx())
                val trunkThickness = 3.dp.toPx() + (yearsPassed * 1.5f.dp.toPx())

                // Draw central trunk
                drawLine(
                    color = Color(0xFF795548),
                    start = Offset(cx, cy),
                    end = Offset(cx + swayCorrection, cy - heightScale),
                    strokeWidth = trunkThickness,
                    cap = StrokeCap.Round
                )

                // Render branching stems depending on yearsPassed
                val branchCount = yearsPassed.toInt().coerceIn(0, 5)
                for (i in 1..branchCount) {
                    val angleOffset = if (i % 2 == 0) -40f else 40f
                    val branchHeight = cy - (heightScale * (i.toFloat() / branchCount))
                    val branchEnd = Offset(
                        cx + angleOffset.dp.toPx() * 0.4f + (swayCorrection * 0.5f),
                        branchHeight - 15.dp.toPx()
                    )

                    // Side Branch line
                    drawLine(
                        color = Color(0xFF795548),
                        start = Offset(cx, branchHeight),
                        end = branchEnd,
                        strokeWidth = trunkThickness * 0.7f,
                        cap = StrokeCap.Round
                    )

                    // Side leaf oval
                    drawOval(
                        color = BrandGreenPrimary,
                        topLeft = Offset(branchEnd.x - 8.dp.toPx(), branchEnd.y - 4.dp.toPx()),
                        size = Size(16.dp.toPx(), 8.dp.toPx())
                    )
                }

                // Sprout beautiful blossoms when yearsPassed >= 3
                if (yearsPassed >= 3f) {
                    val topPoint = Offset(cx + swayCorrection, cy - heightScale)
                    val bloomRadius = (yearsPassed - 2f) * 6.dp.toPx()
                    // Draw central flower
                    drawCircle(Color(0xFFE91E63), radius = bloomRadius, center = topPoint)
                    // Flower design details
                    drawCircle(Color(0xFFFFEB3B), radius = bloomRadius * 0.4f, center = topPoint)
                }
            }

            // Year details marker badge overlay
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = when {
                        yearsPassed < 1f -> "Jeune Pousse 🌱"
                        yearsPassed < 3f -> "Développement Moyen 🌿"
                        else -> "Floraison Adulte 🌸"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandGreenPrimary
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(100.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("SMINumber yearsPassed = ${"%.1f".format(yearsPassed)}", fontSize = 10.sp, color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Double-labeled Slider Control
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Simulateur Années (yearsPassed)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
            Text("${yearsPassed.toInt()} ans", fontSize = 13.sp, fontWeight = FontWeight.Black, color = BrandGreenPrimary)
        }
        
        Slider(
            value = yearsPassed,
            onValueChange = { yearsPassed = it },
            valueRange = 0f..5f,
            steps = 4,
            colors = SliderDefaults.colors(
                thumbColor = BrandGreenPrimary,
                activeTrackColor = BrandGreenPrimary,
                inactiveTrackColor = Color.LightGray
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Aujourd'hui (0)", fontSize = 10.sp, color = Color.Gray)
            Text("+1 an", fontSize = 10.sp, color = Color.Gray)
            Text("+2 ans", fontSize = 10.sp, color = Color.Gray)
            Text("+3 ans", fontSize = 10.sp, color = Color.Gray)
            Text("+4 ans", fontSize = 10.sp, color = Color.Gray)
            Text("Dans 5 ans", fontSize = 10.sp, color = Color.Gray)
        }
    }
}

// ==========================================
// 5. Exporter widget explaining Rive setup
// ==========================================
@Composable
fun FlutterRiveCodeExport() {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val codeText = """
import 'package:flutter/material.dart';
import 'package:rive/rive.dart';

/// 1. WATERING STATUS WIDGET WITH RIVE
class WateringStatusWidget extends StatefulWidget {
  final double humidity;
  final bool isThirsty;

  const WateringStatusWidget({
    Key? key,
    required this.humidity,
    required this.isThirsty,
  }) : super(key: key);

  @override
  _WateringStatusWidgetState createState() => _WateringStatusWidgetState();
}

class _WateringStatusWidgetState extends State<WateringStatusWidget> {
  SMINumber? _waterLevelInput;
  SMIBool? _isThirstyInput;
  StateMachineController? _controller;

  void _onRiveInit(Artboard artboard) {
    _controller = StateMachineController.fromArtboard(
      artboard, 
      'WateringStateMachine'
    );
    if (_controller != null) {
      artboard.addController(_controller!);
      _waterLevelInput = _controller!.findInput<double>('waterLevel') as SMINumber?;
      _isThirstyInput = _controller!.findInput<bool>('isThirsty') as SMIBool?;
      _updateRiveInputs();
    }
  }

  void _updateRiveInputs() {
    _waterLevelInput?.value = widget.humidity;
    _isThirstyInput?.value = widget.isThirsty;
  }

  @override
  void didUpdateWidget(covariant WateringStatusWidget oldWidget) {
    super.didUpdateWidget(oldWidget);
    _updateRiveInputs();
  }

  @override
  void dispose() {
    _controller?.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      height: 200,
      child: RiveAnimation.asset(
        'assets/rive/plant_watering.riv',
        onInit: _onRiveInit,
        fit: BoxFit.contain,
      ),
    );
  }
}

/// 2. TOXICITY RADAR WIDGET WITH RIVE
class ToxicityRadarWidget extends StatefulWidget {
  final int dangerLevel; // 0 to 3

  const ToxicityRadarWidget({Key? key, required this.dangerLevel}) : super(key: key);

  @override
  _ToxicityRadarWidgetState createState() => _ToxicityRadarWidgetState();
}

class _ToxicityRadarWidgetState extends State<ToxicityRadarWidget> {
  SMINumber? _dangerInput;
  StateMachineController? _controller;

  void _onInit(Artboard artboard) {
    _controller = StateMachineController.fromArtboard(artboard, 'ToxicityStateMachine');
    if (_controller != null) {
      artboard.addController(_controller!);
      _dangerInput = _controller!.findInput<double>('dangerLevel') as SMINumber?;
      _dangerInput?.value = widget.dangerLevel.toDouble();
    }
  }

  @override
  void didUpdateWidget(ToxicityRadarWidget oldWidget) {
    super.didUpdateWidget(oldWidget);
    _dangerInput?.value = widget.dangerLevel.toDouble();
  }

  @override
  void dispose() {
    _controller?.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      height: 180,
      child: RiveAnimation.asset(
        'assets/rive/toxicity_radar.riv',
        onInit: _onInit,
      ),
    );
  }
}
"""

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
            border = BorderStroke(1.dp, Color(0xFFC8E6C9)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "⚙️ Instructions de Configuration Rive",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = BrandGreenPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                BulletRule("Créez vos machines d'état dans Rive avec les noms de machine respectifs : 'WateringStateMachine', 'ToxicityStateMachine', 'VascularStateMachine', 'GrowthStateMachine'.")
                BulletRule("Configurez rigoureusement les inputs suivants : 'waterLevel' (SMINumber, 0-100), 'isThirsty' (SMIBool), 'dangerLevel' (SMINumber, 0-3), 'rootHealth' (SMINumber, 0-100), 'onHeal' (SMITrigger) et 'yearsPassed' (SMINumber, 0-5).")
                BulletRule("Garantissez des transitions fluides à l'aide d'interpolations (Easing) directement dans Rive pour des rendus à 60fps/120fps.")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Code Dart/Flutter complet Rive", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
            
            TextButton(
                onClick = {
                    clipboard.setText(AnnotatedString(codeText))
                    Toast.makeText(context, "Code copié dans le presse-papier !", Toast.LENGTH_SHORT).show()
                }
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy code", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copier le code Dart", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(Color(0xFF263238), RoundedCornerShape(8.dp))
                .padding(12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = codeText,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = Color(0xFFECEFF1)
            )
        }
    }
}

@Composable
fun BulletRule(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text("•", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BrandGreenPrimary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, fontSize = 11.sp, color = Color.DarkGray, lineHeight = 15.sp)
    }
}
