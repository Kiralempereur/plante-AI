package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DetectedProblem
import com.example.data.model.PlantAnalysis
import com.example.data.model.PlantCandidate
import com.example.data.model.Recommendation
import com.example.data.model.VitalityCriterion
import com.example.ui.components.FamilyAnimation3D
import com.example.ui.components.GrowthAnimation3D
import com.example.ui.components.OriginAnimation3D
import com.example.ui.components.SunlightAnimation3D
import com.example.ui.components.ToxicityAnimation3D
import com.example.ui.components.WateringAnimation3D
import com.example.ui.components.isPlantToxic
import com.example.ui.theme.*
import com.example.ui.viewmodel.PlantiaViewModel
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlin.math.roundToInt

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
    var showReportDialog by remember { mutableStateOf(false) }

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
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "animatedScoreProgress"
    )

    if (plant == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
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

    // Ranked identification candidates with confidence % (#1)
    val candidatesList = remember(plant) {
        try {
            val type = Types.newParameterizedType(List::class.java, PlantCandidate::class.java)
            moshi.adapter<List<PlantCandidate>>(type).fromJson(plant.candidatesJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Per-criterion vitality breakdown backing the explainable health score (#2)
    val vitalityCriteria = remember(plant) {
        try {
            val type = Types.newParameterizedType(List::class.java, VitalityCriterion::class.java)
            (moshi.adapter<List<VitalityCriterion>>(type).fromJson(plant.vitalityBreakdownJson) ?: emptyList())
                .filter { it.applicable }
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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = MaterialTheme.colorScheme.primary)
            }

            Text(
                text = "Diagnostic IA",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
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
                    tint = if (plant.isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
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
                                tint = MaterialTheme.colorScheme.primary,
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
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = plant.plantName,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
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

                // Confidence Match + verification state
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(BrandGreenContainer.copy(alpha = 0.3f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        val displayConfidence = if (plant.confidence > 1.0) plant.confidence.toInt() else (plant.confidence * 100).toInt()
                        Text(
                            text = "Confiance : $displayConfidence%",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (plant.isUserCorrected) {
                        val (badgeText, badgeColor) = when (plant.verificationStatus) {
                            "confirmed" -> "✓ Corrigé & vérifié" to HealthExcellent
                            "unconfirmed" -> "Corrigé (non confirmé)" to HealthWarning
                            else -> "Corrigé · vérification…" to BrandGreenSecondary
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(badgeColor.copy(alpha = 0.15f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = badgeText,
                                color = badgeColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (plant.isDemo) {
                    Spacer(modifier = Modifier.height(10.dp))
                    StatusNotice(
                        icon = Icons.Rounded.Info,
                        title = "Exemple de démonstration",
                        body = "Cette fiche illustre l'application : elle ne provient pas d'une analyse réelle."
                    )
                }

                // --- Cross-verification badge (chantier 2). Only shown when a
                //     verdict has been computed (verificationVerdict != "none").
                if (plant.verificationVerdict != "none") {
                    Spacer(modifier = Modifier.height(10.dp))
                    CrossVerificationBadge(
                        verdict = plant.verificationVerdict,
                        crossScore = plant.crossVerifiedScore,
                        reconciliationTriggered = plant.reconciliationTriggered
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Report a wrong identification
                TextButton(
                    onClick = { showReportDialog = true },
                    modifier = Modifier.testTag("report_wrong_plant")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = BrandGreenSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ce n'est pas la bonne plante ?",
                        color = BrandGreenSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Custom Drawn Vitality Gauge — only when a photo diagnosis was made.
            if (!plant.healthAssessed) {
                StatusNotice(
                    icon = Icons.Rounded.HelpOutline,
                    title = "Santé non évaluée",
                    body = "Cette fiche décrit l'espèce, mais aucun diagnostic de santé n'a été fait sur une photo. Scannez la plante pour obtenir un bilan."
                )
            } else Card(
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
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Vitalité",
                                fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Bilan global de santé établi par vision synthétisée.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- Identification confidence & plausible alternative species (#1) ---
            if (candidatesList.isNotEmpty()) {
                val certaintyLabel = when (plant.identificationCertainty) {
                    "high" -> "Identification fiable"
                    "low" -> "Identification à confirmer"
                    else -> "Identification probable"
                }
                val certaintyColor = when (plant.identificationCertainty) {
                    "high" -> HealthExcellent
                    "low" -> HealthWarning
                    else -> HealthGood
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = certaintyColor, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(certaintyLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = certaintyColor)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Espèces plausibles retenues par l'analyse :",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    candidatesList.forEachIndexed { idx, c ->
                        val conf = c.confidence.coerceIn(0.0, 100.0)
                        Column(modifier = Modifier.padding(bottom = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = (if (idx == 0) "★ " else "") + c.plantName +
                                        (if (c.scientificName.isNotBlank() && !c.scientificName.equals(c.plantName, true)) "  ·  ${c.scientificName}" else ""),
                                    fontSize = 12.sp,
                                    fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                                    color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${conf.roundToInt()}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((conf / 100.0).toFloat())
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // --- Explainable vitality breakdown, criterion by criterion (#2) ---
            if (vitalityCriteria.isNotEmpty()) {
                Text(
                    text = "Détail de la vitalité (${vitalityCriteria.size} critères évalués)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(16.dp)
                ) {
                    if (plant.vitalitySummary.isNotBlank()) {
                        Text(
                            text = plant.vitalitySummary,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            lineHeight = 17.sp
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                    vitalityCriteria.forEach { c ->
                        val col = when {
                            c.score >= 75 -> HealthExcellent
                            c.score >= 50 -> HealthGood
                            c.score >= 30 -> HealthWarning
                            else -> HealthCritical
                        }
                        Column(modifier = Modifier.padding(bottom = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = c.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${c.score}/100",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = col
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(c.score / 100f)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                )
                            }
                            if (c.note.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = c.note,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 13.sp
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Botanical Care Technical Sheet grid
            Text(
                text = "Fiche Technique Botanique (Cliquez pour details)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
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
                        value = plant.waterNeeds.substringBefore("(").trim().uppercase(),
                        icon = Icons.Rounded.WaterDrop,
                        iconColor = Color(0xFF2196F3),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeDetailItem = "Arrosage" }
                    )
                }

                AnimatedCardEntrance(index = 1, modifier = itemModifier) {
                    MetricGridItem(
                        title = "Lumière",
                        value = plant.lightNeeds.substringBefore("(").trim().uppercase(),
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
                        iconColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeDetailItem = "Croissance" }
                    )
                }

                val isToxic = isPlantToxic(plant.toxicity)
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

            // Plant-specific, animated care guide
            com.example.ui.components.CareGuideSection(plant = plant)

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
                        color = MaterialTheme.colorScheme.primary,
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
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Le Saviez-Vous ?",
                            color = MaterialTheme.colorScheme.primary,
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
                    text = "Photos de Référence & Écosystème Naturel",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                Text(
                    text = "Visualisez la plante elle-même ainsi que son port caractéristique dans son biotope naturel d'origine.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = "PDF Report",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Primary full pill advices redirect conversation call action button
                Button(
                    onClick = {
                        viewModel.sendChatMessage(
                            if (plant.healthAssessed)
                                "Entretien à propos de ma plante : ${plant.plantName} (${plant.scientificName}). Son index de santé est à ${plant.healthScore}% de vitalité. Que me recommandes-tu ?"
                            else
                                "Entretien à propos de ma plante : ${plant.plantName} (${plant.scientificName}). Que me recommandes-tu ?"
                        )
                        onNavigateToChat()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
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

    if (showReportDialog) {
        ReportCorrectionDialog(
            currentName = plant.plantName,
            currentScientificName = plant.scientificName,
            onDismiss = { showReportDialog = false },
            onSubmit = { name, sci, note ->
                viewModel.submitCorrection(plant.id, name, sci, note)
                showReportDialog = false
                Toast.makeText(
                    context,
                    "Merci ! Correction enregistrée. Vérification botanique en cours…",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }
}

@Composable
fun ReportCorrectionDialog(
    currentName: String,
    currentScientificName: String,
    onDismiss: () -> Unit,
    onSubmit: (name: String, scientificName: String, note: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var scientificName by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
        },
        title = {
            Text(
                text = "Corriger l'identification",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "L'app a proposé « $currentName » ($currentScientificName). Donnez le vrai nom : la fiche est mise à jour, vérifiée en arrière-plan, et l'app s'en souviendra.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    lineHeight = 18.sp
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom correct (ex : Pothos doré)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("correction_name_input")
                )
                OutlinedTextField(
                    value = scientificName,
                    onValueChange = { scientificName = it },
                    label = { Text("Nom scientifique (optionnel)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Infos utiles (optionnel)") },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(name.trim(), scientificName.trim(), note.trim()) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(100.dp)
            ) {
                Text("Enregistrer", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp)
    )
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
    textColor: Color = MaterialTheme.colorScheme.primary,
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    color = textColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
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
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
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
                    "Croissance" -> MaterialTheme.colorScheme.primary
                    "Toxicité" -> if (isPlantToxic(plant.toxicity)) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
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
                    color = MaterialTheme.colorScheme.primary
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
                        "Arrosage" -> WateringAnimation3D()
                        "Lumière" -> SunlightAnimation3D()
                        "Croissance" -> GrowthAnimation3D()
                        "Toxicité" -> ToxicityAnimation3D(isToxic = isPlantToxic(plant.toxicity))
                        "Famille" -> FamilyAnimation3D()
                        else -> OriginAnimation3D()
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

/**
 * Compact card that surfaces the cross-verification verdict. Semantics:
 *   verified       : Gemini + Pl@ntNet agreed on the species.
 *   reconciled     : They disagreed, a 2nd Gemini pass looked again and picked one.
 *   single_source  : Only one source (offline / API down). Confidence capped.
 *   uncertain      : Both sources weak — user is invited to retake a closer photo.
 */
@Composable
private fun CrossVerificationBadge(
    verdict: String,
    crossScore: Double,
    reconciliationTriggered: Boolean
) {
    val (title, message, icon, tint) = when (verdict) {
        "verified" -> Quadruple(
            "Identification vérifiée",
            "Gemini et Pl@ntNet concordent sur cette espèce.",
            Icons.Rounded.VerifiedUser,
            HealthExcellent
        )
        "reconciled" -> Quadruple(
            "Double vérification IA",
            "Deux hypothèses en désaccord ont été départagées par une seconde passe.",
            Icons.Rounded.CompareArrows,
            HealthGood
        )
        "single_source" -> Quadruple(
            "Source unique",
            "Une seule source d'identification disponible — confiance modérée.",
            Icons.Rounded.Info,
            HealthWarning
        )
        "uncertain" -> Quadruple(
            "Diagnostic incertain",
            "Reprenez la photo plus près, avec un meilleur éclairage, ou ajoutez un autre angle.",
            Icons.Rounded.WarningAmber,
            HealthCritical
        )
        else -> return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tint.copy(alpha = 0.10f))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = tint,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${crossScore.toInt()}%",
                color = tint,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
        if (reconciliationTriggered && verdict != "reconciled") {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Une seconde passe IA a été effectuée pour confirmer.",
                color = tint.copy(alpha = 0.9f),
                fontSize = 10.sp,
                fontStyle = FontStyle.Italic
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/** Neutral information panel used for honesty notices (demo sample, health not assessed). */
@Composable
private fun StatusNotice(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
