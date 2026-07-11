package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SplashOrb3D
import com.example.ui.theme.BrandDarkBg
import com.example.ui.theme.BrandGreenContainer
import com.example.ui.theme.BrandGreenPrimary
import com.example.ui.viewmodel.PlantiaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    viewModel: PlantiaViewModel,
    onNavigate: (String) -> Unit
) {
    // assemble: particles converge into the orb; logoReveal: 3D flip-in of the
    // leaf mark; textReveal: staggered fade-up of the wordmark and tagline.
    val assemble = remember { Animatable(0f) }
    val logoReveal = remember { Animatable(0f) }
    val textReveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            assemble.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        }
        delay(450)
        launch {
            logoReveal.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        delay(350)
        launch { textReveal.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }

        delay(1500)
        onNavigate(viewModel.checkStartDestination())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF13241A), BrandDarkBg),
                    radius = 1400f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                // 3D particle orb assembling behind the mark
                SplashOrb3D(
                    assemble = assemble.value,
                    coreColor = BrandGreenPrimary,
                    haloColor = BrandGreenContainer,
                    size = 230.dp
                )

                // Leaf mark flips in on the Y axis with a touch of perspective
                Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = "Logo Plantia",
                    tint = Color.White,
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            val reveal = logoReveal.value
                            rotationY = (1f - reveal) * -90f
                            alpha = reveal
                            scaleX = 0.6f + 0.4f * reveal
                            scaleY = 0.6f + 0.4f * reveal
                            cameraDistance = 12f * density
                        }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textReveal.value
                    translationY = (1f - textReveal.value) * 36f
                }
            ) {
                Text(
                    text = "Plantia AI",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Identifiez. Soignez. Cultivez.",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.SansSerif
                )
            }
        }
    }
}
