package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandGreenContainer
import com.example.ui.theme.BrandGreenPrimary
import com.example.ui.theme.BrandDarkBg
import com.example.ui.theme.BrandDarkSurface
import com.example.ui.theme.BrandLightBg
import com.example.ui.viewmodel.PlantiaViewModel
import kotlinx.coroutines.delay

@Composable
fun AnalysisLoadingScreen(
    viewModel: PlantiaViewModel,
    onNavigateBack: () -> Unit
) {
    val error by viewModel.error.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    // Adaptive canvas color mapping
    val canvasBg = if (isDarkTheme) BrandDarkBg else BrandLightBg
    val surfaceBg = if (isDarkTheme) BrandDarkSurface else Color.White
    val textPrimary = if (isDarkTheme) Color.White else Color.Black
    val textSecondary = if (isDarkTheme) Color.White.copy(alpha = 0.6f) else Color.Gray
    
    // Core loader rotation
    val infiniteTransition = rememberInfiniteTransition(label = "cinematicInfinite")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "coreRotation"
    )

    // Cinematic organic breathing/pulsing factor
    val scalePulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathingScale"
    )

    // Interactive custom real-time incremental progress counter (0 - 100%)
    var progressNumber by remember { mutableIntStateOf(0) }
    LaunchedEffect(key1 = true) {
        val totalDuration = 4000L
        val interval = 40L
        val steps = (totalDuration / interval).toInt()
        for (i in 0..steps) {
            progressNumber = (i * 100) / steps
            delay(interval)
        }
        progressNumber = 100
    }

    // Interactive visual rotation of professional diagnostic messages
    val messages = listOf(
        "🔍 Analyse de la morphologie foliaire...",
        "🌿 Identification de l'espèce botanique...",
        "🔬 Examen de l'état sanitaire...",
        "💧 Évaluation des besoins hydriques...",
        "☀️ Analyse de l'exposition lumineuse...",
        "🦠 Recherche de pathogènes végétaux...",
        "📊 Calcul du score de santé global...",
        "✨ Finalisation de votre carnet d'entretien..."
    )

    var currentMessageIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(key1 = true) {
        while (true) {
            delay(1200)
            currentMessageIndex = (currentMessageIndex + 1) % messages.size
        }
    }

    // Beautifully themed Defensive error overlay
    if (error != null) {
        AlertDialog(
            onDismissRequest = { /* Persistent state */ },
            icon = { 
                Icon(
                    imageVector = Icons.Rounded.Warning, 
                    contentDescription = "Error status", 
                    tint = Color.Red, 
                    modifier = Modifier.size(40.dp)
                ) 
            },
            title = { 
                Text(
                    text = "Échec de l'analyse", 
                    fontWeight = FontWeight.Bold, 
                    color = textPrimary,
                    fontSize = 18.sp
                ) 
            },
            text = { 
                Text(
                    text = error ?: "Une erreur est survenue lors de l'appel au service de diagnostic.",
                    fontSize = 14.sp,
                    color = textSecondary,
                    textAlign = TextAlign.Center
                ) 
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearError()
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Retour au scanner", color = Color.White)
                }
            },
            containerColor = surfaceBg,
            shape = RoundedCornerShape(24.dp)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            // Cinematic Concentric Pulsing Rings & Rotators
            Box(
                modifier = Modifier.size(240.dp),
                contentAlignment = Alignment.Center
            ) {
                // Ring 1: Massive soft glow pulse
                Box(
                    modifier = Modifier
                        .size(200.dp * scalePulse)
                        .clip(CircleShape)
                        .background(BrandGreenPrimary.copy(alpha = if (isDarkTheme) 0.05f else 0.08f))
                        .border(1.dp, BrandGreenPrimary.copy(alpha = if (isDarkTheme) 0.12f else 0.18f), CircleShape)
                )

                // Ring 2: Core medium scanning pulse
                Box(
                    modifier = Modifier
                        .size(150.dp * (scalePulse * 0.96f))
                        .clip(CircleShape)
                        .background(BrandGreenPrimary.copy(alpha = if (isDarkTheme) 0.12f else 0.16f))
                        .border(1.5.dp, BrandGreenPrimary.copy(alpha = if (isDarkTheme) 0.25f else 0.35f), CircleShape)
                )

                // Central high-tech tactile core
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(surfaceBg)
                        .border(2.dp, BrandGreenPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Spa,
                            contentDescription = "Rotating diagnostic leaf core",
                            tint = BrandGreenPrimary,
                            modifier = Modifier
                                .size(32.dp)
                                .rotate(rotation)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$progressNumber%",
                            color = BrandGreenPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Text message box with top-notch slide-fade transition
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = messages[currentMessageIndex],
                    transitionSpec = {
                        slideInVertically { height -> height } + fadeIn() togetherWith
                                slideOutVertically { height -> -height } + fadeOut()
                    },
                    label = "messageTransition"
                ) { targetText ->
                    Text(
                        text = targetText,
                        color = if (isDarkTheme) Color.White else BrandGreenPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loading_message")
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Double track High fidelity horizontal loader
            LinearProgressIndicator(
                color = BrandGreenPrimary,
                trackColor = if (isDarkTheme) BrandDarkBg else BrandGreenContainer.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(6.dp)
                    .clip(CircleShape)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "L'intelligence artificielle examine votre plante...",
                color = textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}
