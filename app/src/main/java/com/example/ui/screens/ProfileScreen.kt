package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.PlantiaViewModel

@Composable
fun ProfileScreen(
    viewModel: PlantiaViewModel,
    onNavigateToPremium: () -> Unit
) {
    val context = LocalContext.current
    val analyses by viewModel.historyList.collectAsState()
    val isPremium by viewModel.isPremium.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    // Calculated stats
    val totalScans = analyses.size
    val avgScore = if (analyses.isEmpty()) 0 else analyses.map { it.healthScore }.average().toInt()
    val favoritesCount = analyses.count { it.isFavorite }
    
    // Care streak calculation (Mock or static simulated)
    val careStreak = if (analyses.isNotEmpty()) 12 else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Upper Header
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tableau de Bord",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = BrandGreenPrimary,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // Main body content scrollable
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Profile Card (Avatar + Achievement streak)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(BrandGreenContainer.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            tint = BrandGreenPrimary,
                            contentDescription = "Avatar user icon indicator",
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = "Cultivateur Plantia",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandGreenPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                tint = if (isPremium) Color(0xFFFFBF00) else Color.Gray,
                                contentDescription = "Premium badge status",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPremium) "Membre Premium" else "Utilisateur Gratuit",
                                fontSize = 12.sp,
                                color = if (isPremium) BrandGreenPrimary else Color.Gray,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Achievement Stats Matrix Block
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCardItem(
                    title = "Plantes",
                    value = totalScans.toString(),
                    subtitle = "Analyses",
                    icon = Icons.Rounded.Yard,
                    iconColor = BrandGreenPrimary,
                    modifier = Modifier.weight(1f)
                )

                StatCardItem(
                    title = "Moyenne",
                    value = if (totalScans == 0) "—" else "$avgScore%",
                    subtitle = "Indices",
                    icon = Icons.Rounded.OfflineBolt,
                    iconColor = HealthExcellent,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCardItem(
                    title = "Streak",
                    value = "$careStreak j",
                    subtitle = "Série active",
                    icon = Icons.Rounded.LocalFireDepartment,
                    iconColor = Color(0xFFFF5722),
                    modifier = Modifier.weight(1f)
                )

                StatCardItem(
                    title = "Coups de ❤️",
                    value = favoritesCount.toString(),
                    subtitle = "Plantes",
                    icon = Icons.Rounded.Favorite,
                    iconColor = Color.Red,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Diagnostic options & local system reset triggers
            Text(
                text = "Paramètres de votre carnet",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = BrandGreenPrimary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // Application Theme selection row
                    SettingsRowItem(
                        icon = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        iconColor = BrandGreenPrimary,
                        title = "Thème de l'application",
                        subtitle = if (isDarkTheme) "Thème Sombre actif" else "Thème Clair actif",
                        onClick = {
                            viewModel.toggleTheme()
                        }
                    )

                    Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                    // Subscription portal link toggle
                    SettingsRowItem(
                        icon = Icons.Rounded.Star,
                        iconColor = Color(0xFFFFBF00),
                        title = "Gérer mon abonnement",
                        subtitle = if (isPremium) "Plantia Premium actif" else "Passer à l'offre Premium",
                        onClick = onNavigateToPremium
                    )

                    Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                    // Simulated checkout manual setup for offline test parameters
                    SettingsRowItem(
                        icon = Icons.Rounded.Cached,
                        iconColor = BrandGreenPrimary,
                        title = "Simuler Premium (Test)",
                        subtitle = if (isPremium) "Désactiver Premium" else "Activer Premium",
                        onClick = {
                            viewModel.setPremium(!isPremium)
                            Toast.makeText(context, "Premium toggled on/off !", Toast.LENGTH_SHORT).show()
                        }
                    )

                    Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                    // Room database clear cache callbacks
                    SettingsRowItem(
                        icon = Icons.Rounded.DeleteSweep,
                        iconColor = Color.Red,
                        title = "Réinitialiser le Jardin",
                        subtitle = "Effacer définitivement l'historique",
                        onClick = {
                            viewModel.clearAllHistory()
                            Toast.makeText(context, "Historique du Jardin réinitialisé avec succès.", Toast.LENGTH_LONG).show()
                        },
                        modifier = Modifier.testTag("reset_history_row")
                    )
                }
            }

            // Legal specifications
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "Plantia AI v1.0.0 — développé par YanTech 2.0",
                color = Color.Gray,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 120.dp)
            )
        }
    }
}

@Composable
fun StatCardItem(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = Color.Gray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = icon,
                    contentDescription = "$title stats icon",
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BrandGreenPrimary,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun SettingsRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
                contentDescription = "$title icon indicator",
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = BrandGreenPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = Color.Gray,
                fontSize = 12.sp
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Ouvrir",
            tint = Color.LightGray,
            modifier = Modifier.size(20.dp)
        )
    }
}
