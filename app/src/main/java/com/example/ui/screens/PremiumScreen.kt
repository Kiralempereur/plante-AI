package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.PlantiaViewModel

@Composable
fun PremiumScreen(
    viewModel: PlantiaViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val isPremium by viewModel.isPremium.collectAsState()
    
    var isAnnualSelection by remember { mutableStateOf(true) }
    var showCheckoutModal by remember { mutableStateOf(false) }

    val computedPrice = if (isAnnualSelection) "34,99 €/an" else "4,99 €/mois"
    val computedSavingTag = if (isAnnualSelection) "Économisez 40% (2,91 €/mois)" else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App Nav Bar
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
                    .background(Color.White)
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Retour", tint = BrandGreenPrimary)
            }

            Text(
                text = "Plantia Premium",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = BrandGreenPrimary
            )

            IconButton(
                onClick = {},
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
            ) {
                Icon(Icons.Rounded.Star, contentDescription = "Premium info", tint = Color(0xFFFFBF00))
            }
        }

        // Scrollable content elements
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Visually appealing promotional hero banner with Linear Gradients
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(BrandGreenPrimary, SoftTeal80, BrandGreenTertiary)
                        )
                    )
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(Color.White.copy(alpha = 0.2f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "OFFRE SPÉCIALE DES COMPAGNONS",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Libérez la pleine intelligence de vos plantes",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 32.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Analyses illimitées par IA, exports PDF certifiés, chatbot horticole 24h/24, et suivi de croissance.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Features Comparison block segment
            Text(
                text = "Pourquoi passer à Plantia Premium ?",
                color = BrandGreenPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ComparisonRowItem(text = "Scans de plantes illimités par IA", freeSupport = "5 / jour", premiumSupport = "Illimité")
                ComparisonRowItem(text = "Analyse approfondie du feuillage (Gemini HD)", freeSupport = "Standard", premiumSupport = "HD Pro")
                ComparisonRowItem(text = "Chatbot horticole conseils 24h/24", freeSupport = "Indisponible", premiumSupport = "Accès Complet")
                ComparisonRowItem(text = "Exportation de rapports PDF horticoles", freeSupport = "Indisponible", premiumSupport = "Inclus")
                ComparisonRowItem(text = "Suivi de croissance & Rappels arrosage", freeSupport = "Indisponible", premiumSupport = "Inclus")
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Billing model plan selections with Toggle
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Choisissez votre formule",
                        color = BrandGreenPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))

                    // Simulated sliding toggle options
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(100.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { isAnnualSelection = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isAnnualSelection) Color.White else Color.Transparent,
                                contentColor = if (!isAnnualSelection) BrandGreenPrimary else Color.Gray
                            ),
                            shape = RoundedCornerShape(100.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = if (!isAnnualSelection) 2.dp else 0.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Mensuel", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { isAnnualSelection = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isAnnualSelection) Color.White else Color.Transparent,
                                contentColor = if (isAnnualSelection) BrandGreenPrimary else Color.Gray
                            ),
                            shape = RoundedCornerShape(100.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = if (isAnnualSelection) 2.dp else 0.dp),
                            modifier = Modifier.weight(1.3f).testTag("select_annual_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Annuel", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(BrandGreenPrimary)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("-40%", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = computedPrice,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandGreenPrimary,
                        fontFamily = FontFamily.SansSerif
                    )

                    computedSavingTag?.let { tag ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tag,
                            color = HealthExcellent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Essai gratuit de 7 jours, puis renouvelable. Annulation en un clic.",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Social Proof customer feedback ratings
            Text(
                text = "Ce qu'en disent les botanistes ⭐",
                color = BrandGreenPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 120.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Audrey M. — Passionnée d'aracées",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandGreenPrimary
                        )
                        Row {
                            repeat(5) {
                                Icon(Icons.Rounded.Star, contentDescription = "Star", tint = Color(0xFFFFBF00), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "« Plantia a sauvé mon Ficus. Grâce aux diagnostics précis de l'IA et au chatbot horticole hyper réactif, je sais exactement comment adapter mes arrosages. »",
                        fontSize = 12.sp,
                        color = Color.Black.copy(alpha = 0.7f),
                        fontStyle = FontStyle.Italic,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Checkout Trigger Footer Bar
        Surface(
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isPremium) {
                    Button(
                        onClick = {
                            viewModel.setPremium(false)
                            Toast.makeText(context, "Abonnement Premium désactivé (Simulateur)", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Résilier l'abonnement Premium", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { showCheckoutModal = true },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("subscribe_cta_button")
                    ) {
                        Text(
                            text = "Commencer l'essai gratuit de 7 jours",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Restauration d'achat | Mentions légales",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        style = LocalTextStyle.current.copy(textDecoration = TextDecoration.Underline),
                        modifier = Modifier.clickable {
                            viewModel.setPremium(true)
                            Toast.makeText(context, "Premium activé par restauration d'achat !", Toast.LENGTH_LONG).show()
                        }
                    )
                }
            }
        }
    }

    // Success Checkout Confirmation Sheet
    if (showCheckoutModal) {
        AlertDialog(
            onDismissRequest = { showCheckoutModal = false },
            icon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = "Success billing confirmation icon", tint = BrandGreenPrimary, modifier = Modifier.size(48.dp)) },
            title = {
                Text(
                    text = "Abonnement souscrit !",
                    fontWeight = FontWeight.Bold,
                    color = BrandGreenPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Félicitations ! Vous êtes désormais membre Plantia Premium.",
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Vous bénéficiez d'analyses illimitées par Gemini, du chatbot horticole complet et d'exports PDF.",
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = Color.Gray
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setPremium(true)
                        showCheckoutModal = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                    modifier = Modifier.testTag("confirm_checkout_success")
                ) {
                    Text("Super, Merci !")
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
fun ComparisonRowItem(
    text: String,
    freeSupport: String,
    premiumSupport: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Compare support bullet",
            tint = BrandGreenPrimary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = Color.Black.copy(alpha = 0.75f),
            fontSize = 13.sp,
            modifier = Modifier.weight(1.8f)
        )
        Text(
            text = freeSupport,
            color = Color.Gray,
            fontSize = 12.sp,
            modifier = Modifier.weight(0.7f),
            textAlign = TextAlign.End
        )
        Text(
            text = premiumSupport,
            color = BrandGreenPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(0.9f),
            textAlign = TextAlign.End
        )
    }
}
