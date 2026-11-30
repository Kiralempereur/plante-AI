package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.billing.PlantiaBilling
import com.example.data.billing.PremiumPlan
import com.example.ui.theme.*
import com.example.ui.viewmodel.PlantiaViewModel

@Composable
fun PremiumScreen(
    viewModel: PlantiaViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val isPremium by viewModel.isPremium.collectAsState()

    var selectedPlanId by remember { mutableStateOf(PlantiaBilling.defaultPlan.id) }
    val selectedPlan = PlantiaBilling.byId(selectedPlanId)
    var showCheckoutModal by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top bar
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
                modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surface)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = BrandGreenNeon)
            }
            Text("Plantia Premium", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Box(Modifier.size(44.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(6.dp))

            // ---------- Hero ----------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(listOf(BrandGreenVivid, BrandGreenTertiary, BrandSky.copy(alpha = 0.55f)))
                    )
                    .padding(24.dp)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(listOf(BrandLime, BrandGold))),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color(0xFF04120C), modifier = Modifier.size(30.dp)) }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Toute l'intelligence de vos plantes, sans limite",
                        color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 30.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Analyses illimitées, diagnostics sanitaires complets, assistant botaniste, rappels intelligents et exports PDF.",
                        color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, lineHeight = 18.sp
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // ---------- Benefits ----------
            Text("Inclus dans Premium", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            GlassColumn {
                FeatureRow("Scans illimités", "Diagnostic sanitaire complet à chaque analyse")
                FeatureDivider()
                FeatureRow("Assistant botaniste 24/7", "Conseils personnalisés en illimité")
                FeatureDivider()
                FeatureRow("Suivi & rappels d'entretien", "Ne ratez plus jamais un arrosage")
                FeatureDivider()
                FeatureRow("Exports PDF & sans publicité", "Fiches élégantes à partager ou imprimer")
            }

            Spacer(Modifier.height(24.dp))

            // ---------- Plans ----------
            Text("Choisissez votre formule", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PlantiaBilling.plans.forEach { plan ->
                    PlanRow(
                        plan = plan,
                        selected = plan.id == selectedPlanId,
                        onSelect = { selectedPlanId = plan.id }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = if (selectedPlan.trialDays > 0)
                    "Essai gratuit de ${selectedPlan.trialDays} jours, puis ${selectedPlan.priceLabel} ${selectedPlan.periodLabel}. Annulable à tout moment."
                else
                    "Paiement unique de ${selectedPlan.priceLabel}. Accès à vie, sans abonnement.",
                color = Color.Gray, fontSize = 11.5.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            )

            Spacer(Modifier.height(120.dp))
        }

        // ---------- Sticky CTA ----------
        Surface(
            tonalElevation = 8.dp, shadowElevation = 18.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.navigationBarsPadding().fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isPremium) {
                    Button(
                        onClick = {
                            viewModel.setPremium(false)
                            Toast.makeText(context, "Abonnement désactivé (mode test).", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text("Gérer / résilier l'abonnement", color = Color.White, fontWeight = FontWeight.Bold) }
                } else {
                    Button(
                        onClick = { showCheckoutModal = true },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreenVivid),
                        modifier = Modifier.fillMaxWidth().height(56.dp).testTag("subscribe_cta_button")
                    ) {
                        Text(
                            text = if (selectedPlan.trialDays > 0)
                                "Commencer l'essai gratuit de ${selectedPlan.trialDays} jours"
                            else "Débloquer à vie · ${selectedPlan.priceLabel}",
                            color = Color(0xFF04120C), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Restaurer un achat  ·  Conditions",
                        color = Color.Gray, fontSize = 11.sp,
                        style = LocalTextStyle.current.copy(textDecoration = TextDecoration.Underline),
                        modifier = Modifier.clickable {
                            Toast.makeText(context, "Aucun achat précédent à restaurer sur ce compte.", Toast.LENGTH_LONG).show()
                        }
                    )
                }
            }
        }
    }

    if (showCheckoutModal) {
        AlertDialog(
            onDismissRequest = { showCheckoutModal = false },
            icon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = BrandGreenVivid, modifier = Modifier.size(48.dp)) },
            title = { Text("Bienvenue chez Premium !", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
            text = {
                Text(
                    "Formule ${selectedPlan.title} activée. Vous profitez désormais des analyses illimitées, de l'assistant botaniste et des exports PDF.",
                    fontSize = 13.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Production: BillingManager.purchase(selectedPlan) then grant on success.
                        viewModel.setPremium(true)
                        showCheckoutModal = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreenVivid),
                    modifier = Modifier.testTag("confirm_checkout_success")
                ) { Text("Génial, merci !", color = Color(0xFF04120C), fontWeight = FontWeight.Bold) }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
private fun PlanRow(plan: PremiumPlan, selected: Boolean, onSelect: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.985f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "planScale"
    )
    val border = if (selected) BrandGreenNeon else GlassStroke
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsScale(scale)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) BrandGreenVivid.copy(alpha = 0.14f) else GlassFill)
            .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(22.dp))
            .clickable(onClick = onSelect)
            .testTag(if (plan.id == "annual") "select_annual_button" else "select_${plan.id}_button")
            .padding(16.dp),
    ) {
        // Column, not an overlaid Box+align: the "POPULAIRE" ribbon used to sit
        // absolutely positioned at TopEnd directly on top of the price column
        // (also right-aligned), so on the annual plan the price/period/savings
        // text was rendered underneath the ribbon. Stacking them in normal flow
        // makes the ribbon push the row down instead of overlapping it.
        Column {
            if (plan.isBestValue) {
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .clip(RoundedCornerShape(bottomStart = 12.dp, topEnd = 8.dp))
                        .background(BrandGreenNeon)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) { Text("POPULAIRE", color = Color(0xFF04120C), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold) }
                Spacer(Modifier.height(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Selection indicator
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .border(2.dp, if (selected) BrandGreenNeon else Color.Gray, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) Box(Modifier.size(12.dp).clip(CircleShape).background(BrandGreenNeon))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(plan.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    plan.perMonthLabel?.let {
                        Text(it, color = BrandGreenNeon, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(plan.priceLabel, color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text(plan.periodLabel, color = Color.Gray, fontSize = 10.5.sp)
                    plan.savingsLabel?.let {
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(BrandGreenVivid).padding(horizontal = 6.dp, vertical = 1.dp)
                        ) { Text(it, color = Color(0xFF04120C), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(GlassFill)
            .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 4.dp),
        content = content
    )
}

@Composable
private fun FeatureRow(title: String, subtitle: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(30.dp).clip(CircleShape).background(BrandGreenVivid.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Check, contentDescription = null, tint = BrandGreenNeon, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color.Gray, fontSize = 11.5.sp)
        }
    }
}

@Composable
private fun FeatureDivider() {
    HorizontalDivider(color = GlassStroke, thickness = 1.dp)
}

/** Small helper so a plain Box can scale without importing graphicsLayer everywhere. */
private fun Modifier.graphicsScale(scale: Float): Modifier =
    this.then(Modifier.graphicsLayer(scaleX = scale, scaleY = scale))
