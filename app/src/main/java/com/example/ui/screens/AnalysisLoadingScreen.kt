package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

    // Orphan guard: react to the current loading state rather than the value captured
    // when the composable first entered composition. This avoids leaving a restored
    // loading screen visible forever when no analysis is actually running.
    LaunchedEffect(isLoading, error) {
        if (!isLoading && error == null) {
            delay(700)
            if (!isLoading && error == null) onNavigateBack()
        }
    }

    val canvasBg = if (isDarkTheme) BrandDarkBg else BrandLightBg
    val surfaceBg = if (isDarkTheme) BrandDarkSurface else Color.White
    val textPrimary = if (isDarkTheme) Color.White else Color.Black
    val textSecondary = if (isDarkTheme) Color.White.copy(alpha = 0.6f) else Color.Gray

    // These messages communicate real phases without pretending that the remote AI
    // exposes a deterministic percentage. A fake 100% counter could previously finish
    // while the network request was still running, making the app feel frozen.
    val messages = remember {
        listOf(
            "🔍 Analyse de la morphologie foliaire...",
            "🌿 Identification de l'espèce botanique...",
            "🔬 Examen de l'état sanitaire...",
            "💧 Évaluation des besoins hydriques...",
            "☀️ Analyse de l'exposition lumineuse...",
            "🦠 Recherche de pathogènes végétaux...",
            "📊 Synthèse du diagnostic...",
            "✨ Préparation de vos recommandations..."
        )
    }
    var currentMessageIndex by remember { mutableIntStateOf(0) }

    // Rotate only while work is in progress. This prevents an unnecessary infinite
    // coroutine/animation loop when the screen is retained during navigation.
    LaunchedEffect(isLoading) {
        if (isLoading) {
            currentMessageIndex = 0
            while (isLoading) {
                delay(1400)
                currentMessageIndex = (currentMessageIndex + 1) % messages.size
            }
        }
    }

    if (error != null) {
        AlertDialog(
            onDismissRequest = { /* Keep the recovery action explicit. */ },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Erreur d'analyse",
                    tint = MaterialTheme.colorScheme.error,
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
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 270.dp)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                LeafXrayScanAnimation(
                    modifier = Modifier.fillMaxSize(),
                    accent = if (isDarkTheme) Color(0xFF5EEAD4) else BrandGreenPrimary
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .testTag("analysis_status"),
                    shape = RoundedCornerShape(100.dp),
                    color = surfaceBg.copy(alpha = 0.92f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        BrandGreenPrimary.copy(alpha = 0.4f)
                    )
                ) {
                    Text(
                        text = "Analyse en cours",
                        color = if (isDarkTheme) Color(0xFF5EEAD4) else BrandGreenPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp),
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

            Spacer(modifier = Modifier.height(20.dp))

            LinearProgressIndicator(
                color = BrandGreenPrimary,
                trackColor = if (isDarkTheme) BrandDarkBg else BrandGreenContainer.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .testTag("analysis_progress")
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Le diagnostic peut prendre quelques instants selon votre connexion.",
                color = textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}
