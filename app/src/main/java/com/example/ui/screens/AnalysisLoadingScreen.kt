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
import com.example.ui.components.LeafXrayScanAnimation
import com.example.ui.viewmodel.PlantiaViewModel
import kotlinx.coroutines.delay

@Composable
fun AnalysisLoadingScreen(
    viewModel: PlantiaViewModel,
    onNavigateBack: () -> Unit
) {
    val error by viewModel.error.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    // Orphan-guard: if this screen is shown without an analysis actually running
    // (e.g. it was restored when tapping the Scanner tab again), leave right away
    // instead of displaying a loader that would never complete.
    LaunchedEffect(Unit) {
        delay(700)
        if (!isLoading && error == null) {
            onNavigateBack()
        }
    }

    // Adaptive canvas color mapping
    val canvasBg = if (isDarkTheme) BrandDarkBg else BrandLightBg
    val surfaceBg = if (isDarkTheme) BrandDarkSurface else Color.White
    val textPrimary = if (isDarkTheme) Color.White else Color.Black
    val textSecondary = if (isDarkTheme) Color.White.copy(alpha = 0.6f) else Color.Gray
    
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
            // Bio-luminescent leaf X-ray scan hero
            Box(
                modifier = Modifier.size(270.dp),
                contentAlignment = Alignment.Center
            ) {
                LeafXrayScanAnimation(
                    modifier = Modifier.fillMaxSize(),
                    accent = if (isDarkTheme) Color(0xFF5EEAD4) else BrandGreenPrimary
                )

                // Live progress readout, docked at the base of the leaf
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(100.dp))
                        .background(surfaceBg.copy(alpha = 0.88f))
                        .border(1.dp, BrandGreenPrimary.copy(alpha = 0.4f), RoundedCornerShape(100.dp))
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "$progressNumber%",
                        color = if (isDarkTheme) Color(0xFF5EEAD4) else BrandGreenPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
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
