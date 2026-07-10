package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DetectedProblem
import com.example.data.model.PlantAnalysis
import com.example.data.model.Recommendation
import com.example.ui.theme.*
import com.example.ui.viewmodel.PlantiaViewModel
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalysisResultScreen(
    analysisId: String,
    viewModel: PlantiaViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToChat: () -> Unit
) {
    val context = LocalContext.current
    var activeDetailItem by remember { mutableStateOf<String?>(null) }
    
    // Load selected analysis
    LaunchedEffect(analysisId) {
        viewModel.loadSelectedAnalysis(analysisId)
    }

    val plantState by viewModel.selectedAnalysis.collectAsState()
    val plant = plantState

    var animationTriggered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(plant) {
        if (plant != null) {
            animationTriggered = true
        }
    }
    val animatedScore by animateFloatAsState(
        targetValue = if (animationTriggered && plant != null) plant.healthScore.toFloat() else 0f,
        animationSpec = tween(durationMillis = 1600, easing = EaseOutBack),
        label = "animatedScoreProgress"
    )

    if (plant == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = BrandGreenPrimary)
        }
        return
    }

    // Safely parse JSON properties (strings in Room entities)
    val moshi = remember { Moshi.Builder().add(KotlinJsonAdapterFactory()).build() }
    val problemsList = remember(plant) {
        try {
            val type = Types.newParameterizedType(List::class.java, DetectedProblem::class.java)
            moshi.adapter<List<DetectedProblem>>(type).fromJson(plant.problemsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    val recommendationsList = remember(plant) {
        try {
            val type = Types.newParameterizedType(List::class.java, Recommendation::class.java)
            moshi.adapter<List<Recommendation>>(type).fromJson(plant.recommendationsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Parse natural ecosystem images JSON
    val ecosystemImages = remember(plant) {
        try {
            val type = Types.newParameterizedType(List::class.java, String::class.java)
            val parsed = moshi.adapter<List<String>>(type).fromJson(plant.ecosystemImagesJson) ?: emptyList()
            if (parsed.isEmpty()) {
                // Return high-quality fallback botanical photos
                listOf(
                    "https://images.unsplash.com/photo-1463936575829-25148e1db1b8?auto=format&fit=crop&w=500&q=80",
                    "https://images.unsplash.com/photo-1520412099521-638f582bb302?auto=format&fit=crop&w=500&q=80",
                    "https://images.unsplash.com/photo-1518531933037-91b2f5f229cc?auto=format&fit=crop&w=500&q=80"
                )
            } else {
                parsed
            }
        } catch (e: Exception) {
            listOf(
                "https://images.unsplash.com/photo-1463936575829-25148e1db1b8?auto=format&fit=crop&w=500&q=80",
                "https://images.unsplash.com/photo-1520412099521-638f582bb302?auto=format&fit=crop&w=500&q=80",
                "https://images.unsplash.com/photo-1518531933037-91b2f5f229cc?auto=format&fit=crop&w=500&q=80"
            )
        }
    }

    val healthColor = when {
        plant.healthScore >= 80 -> HealthExcellent
        plant.healthScore >= 60 -> HealthGood
        plant.healthScore >= 40 -> HealthWarning
        else -> HealthCritical
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App top bar
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Retour", tint = BrandGreenPrimary)
            }

            Text(
                text = "Diagnostic IA",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = BrandGreenPrimary
            )

            IconButton(
                onClick = { viewModel.toggleFavorite(plant.id, !plant.isFavorite) },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .testTag("favorite_button")
            ) {
                Icon(
                    imageVector = if (plant.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favori toggle",
                    tint = if (plant.isFavorite) Color.Red else Color.Gray
                )
            }
        }

        // Scrollable content body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Visual Header (with either real user photo or generic icon)
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!plant.imageUrl.isNullOrBlank()) {
                    val imageFile = remember(plant.imageUrl) { java.io.File(plant.imageUrl!!) }
                    if (imageFile.exists()) {
                        androidx.compose.foundation.Image(
                            painter = coil.compose.rememberAsyncImagePainter(imageFile),
                            contentDescription = "Photo de l'analyse",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(18.dp)),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(BrandGreenContainer.copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFlorist,
                                contentDescription = "Botanical species icon",
                                tint = BrandGreenPrimary,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(BrandGreenContainer.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFlorist,
                            contentDescription = "Botanical species icon",
                            tint = BrandGreenPrimary,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = plant.plantName,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandGreenPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = plant.scientificName,
                    fontSize = 15.sp,
                    fontStyle = FontStyle.Italic,
                    color = BrandGreenSecondary,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Light
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Confidence Match
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(BrandGreenContainer.copy(alpha = 0.3f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    val displayConfidence = if (plant.confidence > 1.0) plant.confidence.toInt() else (plant.confidence * 100).toInt()
                    Text(
                        text = "Confiance : $displayConfidence% match",
                        color = BrandGreenPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Custom Drawn Vitality Gauge
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = healthColor.copy(alpha = 0.15f),
                                radius = size.minDimension / 2,
                                style = Stroke(width = 8.dp.toPx())
                            )
                            drawArc(
                                color = healthColor,
                                startAngle = -90f,
                                sweepAngle = (animatedScore * 3.6f),
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${animatedScore.toInt()}%",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = BrandGreenPrimary
                            )
                            Text(
                                text = "Vitalité",
                                fontSize = 8.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    Column {
                        Text(
                            text = if (plant.healthScore >= 85) "Plante Excellente" else "Entretien Recommandé",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandGreenPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Bilan global de santé établi par vision synthétisée.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Botanical Care Technical Sheet grid
            Text(
                text = "Fiche Technique Botanique (Cliquez pour details)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = BrandGreenPrimary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val itemModifier = Modifier
                    .weight(1f)
                    .padding(bottom = 12.dp)

                AnimatedCardEntrance(index = 0, modifier = itemModifier) {
                    MetricGridItem(
                        title = "Arrosage",
                        value = plant.waterNeeds.uppercase(),
                        icon = Icons.Rounded.WaterDrop,
                        iconColor = Color(0xFF2196F3),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeDetailItem = "Arrosage" }
                    )
                }

                AnimatedCardEntrance(index = 1, modifier = itemModifier) {
                    MetricGridItem(
                        title = "Lumière",
                        value = plant.lightNeeds.uppercase(),
                        icon = Icons.Rounded.WbSunny,
                        iconColor = Color(0xFFFFBF00),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeDetailItem = "Lumière" }
                    )
                }

                AnimatedCardEntrance(index = 2, modifier = itemModifier) {
                    MetricGridItem(
                        title = "Croissance",
                        value = plant.growthRate.uppercase(),
                        icon = Icons.Rounded.TrendingUp,
                        iconColor = BrandGreenPrimary,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeDetailItem = "Croissance" }
                    )
                }

                val isToxic = plant.toxicity.lowercase() != "none"
                AnimatedCardEntrance(index = 3, modifier = itemModifier) {
                    MetricGridItem(
                        title = "Toxicité",
                        value = plant.toxicity.uppercase(),
                        icon = if (isToxic) Icons.Rounded.ReportProblem else Icons.Rounded.CheckCircle,
                        iconColor = if (isToxic) Color(0xFFD32F2F) else Color(0xFF388E3C),
                        containerColor = if (isToxic) Color(0xFFFFF1F1) else Color(0xFFF1F8E9),
                        textColor = if (isToxic) Color(0xFFD32F2F) else Color(0xFF388E3C),
                        borderColor = if (isToxic) Color(0xFFFFCDCD) else Color(0xFFDCEDC8),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeDetailItem = "Toxicité" }
                    )
                }

                AnimatedCardEntrance(index = 4, modifier = itemModifier) {
                    MetricGridItem(
                        title = "Famille",
                        value = plant.family,
                        icon = Icons.Rounded.Category,
                        iconColor = SoftTeal80,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeDetailItem = "Famille" }
                    )
                }

                AnimatedCardEntrance(index = 5, modifier = itemModifier) {
                    MetricGridItem(
                        title = "Biome d'origine",
                        value = plant.origin,
                        icon = Icons.Rounded.Public,
                        iconColor = BrandGreenSecondary,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeDetailItem = "Biome d'origine" }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Simulation Rive section
            InteractiveRiveSimulationSection(
                plantToxicity = plant.toxicity,
                lightNeeds = plant.lightNeeds,
                waterNeeds = plant.waterNeeds
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Description card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Description",
                        color = BrandGreenPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = plant.description,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            // Fun Fact
            Card(
                colors = CardDefaults.cardColors(containerColor = BrandGreenContainer.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("💡", fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Le Saviez-Vous ?",
                            color = BrandGreenPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = plant.funFact,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Natural ecosystem gallery section
            if (ecosystemImages.isNotEmpty()) {
                Text(
                    text = "Photos de Référence & Écosystème Naturel 🌿",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandGreenPrimary,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                Text(
                    text = "Visualisez la plante elle-même ainsi que son port caractéristique dans son biotope naturel d'origine.",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 120.dp), // Safe bottom margin above actions toolbar
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ecosystemImages.forEach { url ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .width(180.dp)
                                .height(120.dp)
                        ) {
                            coil.compose.AsyncImage(
                                model = url,
                                contentDescription = "Écosystème naturel",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }

        // Persistent command navigation bar docked at the bottom
        Surface(
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Return button / Delete circular icon with smooth tag
                IconButton(
                    onClick = {
                        viewModel.deleteAnalysis(plant.id)
                        Toast.makeText(context, "Analyse retirée", Toast.LENGTH_SHORT).show()
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Red.copy(alpha = 0.08f))
                        .border(1.dp, Color.Red.copy(alpha = 0.2f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Supprimer l'analyse",
                        tint = Color.Red,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // PDF details circular download button
                IconButton(
                    onClick = {
                        com.example.ui.util.PdfExporter.exportToPdf(context, plant)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(BrandGreenPrimary.copy(alpha = 0.08f))
                        .border(1.dp, BrandGreenPrimary.copy(alpha = 0.2f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = "PDF Report",
                        tint = BrandGreenPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Primary full pill advices redirect conversation call action button
                Button(
                    onClick = {
                        viewModel.sendChatMessage("Entretien à propos de ma plante : ${plant.plantName} (${plant.scientificName}). Son index de santé est à ${plant.healthScore}% de vitalité. Que me recommandes-tu ?")
                        onNavigateToChat()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("chat_ai_cta")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "Conseils de l'IA", tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Conseils", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Modal Care Detail Dialog with active kid animations
    if (activeDetailItem != null) {
        CareDetailDialog(
            itemType = activeDetailItem!!,
            plant = plant,
            onDismiss = { activeDetailItem = null }
        )
    }
}

@Composable
fun AnimatedCardEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!visible) {
            kotlinx.coroutines.delay(index * 75L)
            visible = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(450, easing = LinearOutSlowInEasing),
        label = "alpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )
    val slideY by animateFloatAsState(
        targetValue = if (visible) 0f else 24f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "slideY"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha
                this.scaleX = scale
                this.scaleY = scale
                this.translationY = slideY
            }
    ) {
        content()
    }
}

@Composable
fun MetricGridItem(
    title: String,
    value: String,
    icon: ImageVector,
    iconColor: Color,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    textColor: Color = BrandGreenPrimary,
    borderColor: Color? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cardModifier = if (borderColor != null) {
        modifier
            .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable { onClick() }
    } else {
        modifier.clickable { onClick() }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(16.dp),
        modifier = cardModifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "$title icon",
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    color = Color.Gray,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = value,
                    color = textColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CareDetailDialog(
    itemType: String,
    plant: PlantAnalysis,
    onDismiss: () -> Unit
) {
    val dialogAnimate = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        dialogAnimate.animateTo(
            1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.graphicsLayer {
            scaleX = dialogAnimate.value
            scaleY = dialogAnimate.value
            alpha = dialogAnimate.value.coerceIn(0f, 1f)
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                shape = RoundedCornerShape(100.dp)
            ) {
                Text("Compris !", fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val icon = when (itemType) {
                    "Arrosage" -> Icons.Rounded.WaterDrop
                    "Lumière" -> Icons.Rounded.WbSunny
                    "Croissance" -> Icons.Rounded.TrendingUp
                    "Toxicité" -> Icons.Rounded.Block
                    "Famille" -> Icons.Rounded.Category
                    else -> Icons.Rounded.Public
                }
                val iconColor = when (itemType) {
                    "Arrosage" -> Color(0xFF2196F3)
                    "Lumière" -> Color(0xFFFFBF00)
                    "Croissance" -> BrandGreenPrimary
                    "Toxicité" -> if (plant.toxicity.lowercase() != "none") Color.Red else Color.Gray
                    "Famille" -> SoftTeal80
                    else -> BrandGreenSecondary
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = itemType,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandGreenPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Interactive fluid Canvas animation container
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BrandGreenContainer.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    when (itemType) {
                        "Arrosage" -> WateringAnimation()
                        "Lumière" -> SunlightAnimation()
                        "Croissance" -> GrowthAnimation()
                        "Toxicité" -> ToxicityAnimation(isToxic = plant.toxicity.lowercase() != "none")
                        "Famille" -> FamilyAnimation()
                        else -> OriginAnimation()
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val detailedText = when (itemType) {
                    "Arrosage" -> {
                        "Besoin : ${plant.waterNeeds.uppercase()}\n\n" +
                        "Comment arroser :\n" +
                        "1. Versez de l'eau tiède au pied de la plante.\n" +
                        "2. Humidifiez bien la terre sans la détremper.\n" +
                        "3. Visez toujours l'eau résiduelle accumulée dans la coupelle pour éviter l'asphyxie et le pourrissement des racines !"
                    }
                    "Lumière" -> {
                        "Besoin : ${plant.lightNeeds.uppercase()}\n\n" +
                        "Exposition optimale :\n" +
                        "Placez la plante à proximité d'un vitrage tamisé. Elle a besoin d'une lumière vive diffuse mais craint les rayons solaires brûlants de l'après-midi."
                    }
                    "Croissance" -> {
                        "Rythme : ${plant.growthRate.uppercase()}\n\n" +
                        "Développement :\n" +
                        "Sa croissance est principalement active de mars à septembre. Appliquez de l'engrais organique léger une fois par mois pour soutenir sa structure."
                    }
                    "Toxicité" -> {
                        "Statut : ${plant.toxicity.uppercase()}\n\n" +
                        "Détails : ${plant.toxicityDetails}\n\n" +
                        "Consignes de prudence : Gardez cette plante de préférence sur un meuble élevé si vous possédez des animaux curieux !"
                    }
                    "Famille" -> {
                        "Famille botanique : ${plant.family}\n\n" +
                        "Caractéristiques :\n" +
                        "Cette classe végétale regroupe des espèces partageant des mécanismes similaires de reproduction et de structuration du feuillage."
                    }
                    else -> {
                        "Habitat d'origine : ${plant.origin}\n\n" +
                        "À savoir :\n" +
                        "Provient naturellement de biomes tropicalisés ou humides. Elle apprécie une bonne ventilation et une pulvérisation d'eau non calcaire sur ses feuilles."
                    }
                }

                Text(
                    text = detailedText,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
fun WateringAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "watering")
    val tiltAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )
    val dropTranslation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drops"
    )

    Canvas(modifier = Modifier.size(120.dp)) {
        val w = size.width
        val h = size.height

        // Little pot at bottom
        val potPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.4f, h * 0.78f)
            lineTo(w * 0.6f, h * 0.78f)
            lineTo(w * 0.65f, h * 0.95f)
            lineTo(w * 0.35f, h * 0.95f)
            close()
        }
        drawPath(
            path = potPath,
            color = Color(0xFF8D6E63)
        )
        // Green plant sprout in pot
        drawCircle(
            color = Color(0xFF4CAF50),
            radius = 12.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.72f)
        )

        // Watering can body rotated by tiltAngle
        rotate(degrees = tiltAngle, pivot = androidx.compose.ui.geometry.Offset(w * 0.3f, h * 0.4f)) {
            // Main body
            drawRoundRect(
                color = Color(0xFF00ACC1),
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.15f, h * 0.25f),
                size = androidx.compose.ui.geometry.Size(w * 0.3f, h * 0.25f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            // Spout
            val spoutPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.45f, h * 0.35f)
                lineTo(w * 0.68f, h * 0.24f)
                lineTo(w * 0.68f, h * 0.29f)
                lineTo(w * 0.45f, h * 0.42f)
                close()
            }
            drawPath(path = spoutPath, color = Color(0xFF00ACC1))
        }

        // Water droplets flowing down from spout output
        val dripStart = androidx.compose.ui.geometry.Offset(w * 0.64f, h * 0.32f)
        val dripEnd = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.68f)
        
        val currX = dripStart.x + (dripEnd.x - dripStart.x) * dropTranslation
        val currY = dripStart.y + (dripEnd.y - dripStart.y) * dropTranslation

        if (tiltAngle > 10f) {
            drawCircle(
                color = Color(0xFF2196F3),
                radius = 5.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(currX, currY)
            )
            drawCircle(
                color = Color(0xFF2196F3).copy(alpha = 0.6f),
                radius = 4.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(
                    dripStart.x + (dripEnd.x - dripStart.x) * ((dropTranslation + 0.33f) % 1.0f),
                    dripStart.y + (dripEnd.y - dripStart.y) * ((dropTranslation + 0.33f) % 1.0f)
                )
            )
            drawCircle(
                color = Color(0xFF2196F3).copy(alpha = 0.4f),
                radius = 3.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(
                    dripStart.x + (dripEnd.x - dripStart.x) * ((dropTranslation + 0.66f) % 1.0f),
                    dripStart.y + (dripEnd.y - dripStart.y) * ((dropTranslation + 0.66f) % 1.0f)
                )
            )
        }
    }
}

@Composable
fun SunlightAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "sunlight")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = Modifier.size(120.dp)) {
        val w = size.width
        val h = size.height

        rotate(degrees = angle, pivot = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.35f)) {
            for (i in 0 until 8) {
                rotate(degrees = i * 45f, pivot = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.35f)) {
                    drawLine(
                        color = Color(0xFFFFB300),
                        start = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.18f),
                        end = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.12f),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Sun globe pulsing
        drawCircle(
            color = Color(0xFFFFD54F),
            radius = 20.dp.toPx() * pulseScale,
            center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.35f)
        )

        // Leaf receiving sunlight at bottom
        drawCircle(
            color = Color(0xFF81C784),
            radius = 16.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.8f)
        )
    }
}

@Composable
fun GrowthAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "growth")
    val growthValue by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scale"
    )

    Canvas(modifier = Modifier.size(120.dp)) {
        val w = size.width
        val h = size.height

        // Soil
        drawRect(
            color = Color(0xFF6D4C41),
            topLeft = androidx.compose.ui.geometry.Offset(0f, h * 0.85f),
            size = androidx.compose.ui.geometry.Size(w, h * 0.15f)
        )

        // Stem
        val stemTopY = h * 0.85f - (h * 0.55f * growthValue)
        drawLine(
            color = Color(0xFF2E7D32),
            start = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.85f),
            end = androidx.compose.ui.geometry.Offset(w * 0.5f, stemTopY),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Sprouting leaves
        if (growthValue > 0.5f) {
            drawOval(
                color = Color(0xFF4CAF50),
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.68f),
                size = androidx.compose.ui.geometry.Size(16.dp.toPx(), 8.dp.toPx())
            )
        }
        if (growthValue > 0.8f) {
            drawOval(
                color = Color(0xFF4CAF50),
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.5f - 16.dp.toPx(), h * 0.52f),
                size = androidx.compose.ui.geometry.Size(16.dp.toPx(), 8.dp.toPx())
            )
        }
    }
}

@Composable
fun ToxicityAnimation(isToxic: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "toxicity")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = Modifier.size(120.dp)) {
        val w = size.width
        val h = size.height
        val shieldColor = if (isToxic) Color(0xFFE53935) else Color(0xFF4CAF50)

        // Shield glowing background
        drawCircle(
            color = shieldColor.copy(alpha = 0.15f),
            radius = 35.dp.toPx() * pulseScale,
            center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f)
        )

        drawCircle(
            color = shieldColor,
            radius = 20.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = 4.dp.toPx())
        )

        if (isToxic) {
            drawLine(
                color = Color(0xFFE53935),
                start = androidx.compose.ui.geometry.Offset(w * 0.44f, h * 0.44f),
                end = androidx.compose.ui.geometry.Offset(w * 0.56f, h * 0.56f),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFE53935),
                start = androidx.compose.ui.geometry.Offset(w * 0.56f, h * 0.44f),
                end = androidx.compose.ui.geometry.Offset(w * 0.44f, h * 0.56f),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        } else {
            val checkPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.43f, h * 0.5f)
                lineTo(w * 0.48f, h * 0.56f)
                lineTo(w * 0.59f, h * 0.42f)
            }
            drawPath(
                path = checkPath,
                color = Color(0xFF4CAF50),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun FamilyAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "family")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Canvas(modifier = Modifier.size(120.dp)) {
        val w = size.width
        val h = size.height

        // Branching stem skeleton
        drawLine(
            color = Color(0xFF5D4037),
            start = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.85f),
            end = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawLine(
            color = Color(0xFF5D4037),
            start = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.6f),
            end = androidx.compose.ui.geometry.Offset(w * 0.32f, h * 0.42f),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawLine(
            color = Color(0xFF5D4037),
            start = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.55f),
            end = androidx.compose.ui.geometry.Offset(w * 0.68f, h * 0.4f),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Pulsing leaves
        drawCircle(
            color = Color(0xFF4CAF50).copy(alpha = alpha),
            radius = 12.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(w * 0.32f, h * 0.4f)
        )
        drawCircle(
            color = Color(0xFF4CAF50).copy(alpha = alpha),
            radius = 14.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(w * 0.68f, h * 0.38f)
        )
        drawCircle(
            color = Color(0xFF81C784).copy(alpha = alpha),
            radius = 15.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.45f)
        )
    }
}

@Composable
fun OriginAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "origin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate"
    )

    Canvas(modifier = Modifier.size(120.dp)) {
        val w = size.width
        val h = size.height

        drawCircle(
            color = Color(0xFF00ACC1).copy(alpha = 0.1f),
            radius = 45.dp.toPx()
        )

        drawCircle(
            color = Color(0xFF00ACC1),
            radius = 35.dp.toPx(),
            style = Stroke(width = 3.dp.toPx())
        )

        withTransform({
            rotate(degrees = rotation, pivot = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f))
        }) {
            drawCircle(
                color = Color(0xFF4DD0E1),
                radius = 20.dp.toPx(),
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            )
            drawCircle(
                color = Color.Red,
                radius = 5.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f)
            )
        }
    }
}
