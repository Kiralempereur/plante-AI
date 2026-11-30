package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.auth.AuthState
import com.example.ui.theme.*
import com.example.ui.viewmodel.PlantiaViewModel

@Composable
fun ProfileScreen(
    viewModel: PlantiaViewModel,
    onNavigateToPremium: () -> Unit,
    onNavigateToAuth: () -> Unit = {},
    onNavigateToAdmin: () -> Unit = {}
) {
    val context = LocalContext.current
    val analyses by viewModel.historyList.collectAsState()
    val isPremium by viewModel.isPremium.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val profilePhotoPath by viewModel.profilePhotoPath.collectAsState()
    val authState by viewModel.authState.collectAsState()

    var showNameDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    // Pick a profile photo from the gallery and persist a private copy.
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val file = java.io.File(context.filesDir, "profile_photo_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                viewModel.setProfilePhoto(file.absolutePath)
            } catch (e: Exception) {
                Toast.makeText(context, "Impossible de charger la photo.", Toast.LENGTH_SHORT).show()
            }
        }
    }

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
                color = MaterialTheme.colorScheme.onSurface,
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
            AuthStatusCard(
                state = authState,
                onSignIn = onNavigateToAuth,
                onSignOut = { viewModel.signOut() }
            )

            // Admin panel entry — visible ONLY when the signed-in user's email
            // matches BuildConfig.ADMIN_EMAIL. Non-admins never see this button.
            val currentAuth = authState
            if (currentAuth is AuthState.Authenticated && currentAuth.isAdmin) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = BrandGold.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToAdmin() }
                        .testTag("admin_panel_entry")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BrandGold.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = BrandGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Panneau d'administration",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Liste des utilisateurs, scans, suspensions",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = BrandGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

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
                    val photoFile = remember(profilePhotoPath) {
                        profilePhotoPath?.takeIf { it.isNotBlank() }?.let { java.io.File(it) }
                    }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(BrandGreenContainer.copy(alpha = 0.4f))
                            .clickable { photoPicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoFile != null && photoFile.exists()) {
                            Image(
                                painter = coil.compose.rememberAsyncImagePainter(photoFile),
                                contentDescription = "Photo de profil",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                tint = BrandGreenPrimary,
                                contentDescription = "Avatar",
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        // Camera overlay hint
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(BrandGreenPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Changer la photo",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = userName,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Modifier le nom",
                                tint = BrandGreenSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .clickable { showNameDialog = true }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                tint = if (isPremium) Color(0xFFFFBF00) else Color.Gray,
                                contentDescription = "Statut Premium",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPremium) "Membre Premium" else "Utilisateur Gratuit",
                                fontSize = 12.sp,
                                color = if (isPremium) BrandGreenNeon else Color.Gray,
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

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))

                    // Subscription portal link toggle
                    SettingsRowItem(
                        icon = Icons.Rounded.Star,
                        iconColor = Color(0xFFFFBF00),
                        title = "Gérer mon abonnement",
                        subtitle = if (isPremium) "Plantia Premium actif" else "Passer à l'offre Premium",
                        onClick = onNavigateToPremium
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))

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

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))

                    // Share the app
                    SettingsRowItem(
                        icon = Icons.Rounded.Share,
                        iconColor = BrandGreenSecondary,
                        title = "Partager Plantia",
                        subtitle = "Faites découvrir l'app à vos amis",
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Découvre Plantia AI : identifie tes plantes et diagnostique leur santé grâce à l'IA 🌿"
                                )
                            }
                            try {
                                context.startActivity(Intent.createChooser(share, "Partager Plantia"))
                            } catch (e: Exception) {
                                Toast.makeText(context, "Aucune app de partage disponible.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))

                    // Beta feedback — one tap to email us with device info prefilled.
                    SettingsRowItem(
                        icon = Icons.Rounded.RateReview,
                        iconColor = BrandSky,
                        title = "Envoyer un retour",
                        subtitle = "Aidez-nous à améliorer Plantia (bêta)",
                        onClick = {
                            val body = buildString {
                                append("\n\nMon retour :\n\n\n")
                                append("——— Infos techniques (ne pas modifier) ———\n")
                                append("App : Plantia AI v1.0.0\n")
                                append("Android : ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT})\n")
                                append("Appareil : ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
                            }
                            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = android.net.Uri.parse("mailto:")
                                // Injected from .env (SUPPORT_EMAIL) so no personal address lives in the repo.
                                putExtra(Intent.EXTRA_EMAIL, arrayOf(com.example.BuildConfig.SUPPORT_EMAIL))
                                putExtra(Intent.EXTRA_SUBJECT, "Retour bêta — Plantia AI")
                                putExtra(Intent.EXTRA_TEXT, body)
                            }
                            try {
                                context.startActivity(Intent.createChooser(emailIntent, "Envoyer un retour"))
                            } catch (e: Exception) {
                                Toast.makeText(context, "Aucune application e-mail configurée sur cet appareil.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))

                    // About
                    SettingsRowItem(
                        icon = Icons.Rounded.Info,
                        iconColor = BrandGreenPrimary,
                        title = "À propos",
                        subtitle = "Version, technologie et crédits",
                        onClick = { showAboutDialog = true }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))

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

    // Edit display name
    if (showNameDialog) {
        var draftName by remember { mutableStateOf(userName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Votre nom", fontWeight = FontWeight.Bold, color = BrandGreenPrimary) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    label = { Text("Nom du cultivateur") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandGreenPrimary,
                        focusedLabelColor = BrandGreenPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setUserName(draftName)
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                    shape = RoundedCornerShape(100.dp)
                ) { Text("Enregistrer", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Annuler", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp)
        )
    }

    // About
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = { Icon(Icons.Rounded.Spa, contentDescription = null, tint = BrandGreenPrimary, modifier = Modifier.size(32.dp)) },
            title = { Text("Plantia AI", fontWeight = FontWeight.Bold, color = BrandGreenPrimary) },
            text = {
                Text(
                    text = "Version 1.0.0\n\nIdentification et diagnostic de plantes par intelligence artificielle (Pl@ntNet, Perenual, Trefle et Gemini), avec suivi de votre jardin, conseils personnalisés et export PDF.\n\nDéveloppé par YanTech 2.0.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                    shape = RoundedCornerShape(100.dp)
                ) { Text("Fermer") }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp)
        )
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
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(GlassFill)
            .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Box(
                modifier = Modifier.size(30.dp).clip(CircleShape).background(iconColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { Icon(imageVector = icon, contentDescription = "$title", tint = iconColor, modifier = Modifier.size(17.dp)) }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = value,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = BrandGreenNeon,
            fontFamily = FontFamily.Monospace
        )
        Text(text = subtitle, fontSize = 11.sp, color = Color.Gray)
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
                color = MaterialTheme.colorScheme.onSurface,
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
            tint = Color.Gray,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Auth status header shown at the very top of the profile.
 *   - Guest       -> full-width CTA to sign in / sign up (plus keep-guest button).
 *   - Authenticated -> compact row with email, admin badge, and sign-out.
 *   - Loading     -> subtle placeholder while Firebase resolves the initial state.
 *   - Error       -> not displayed here; errors are surfaced in AuthScreen instead.
 */
@Composable
private fun AuthStatusCard(
    state: AuthState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    when (state) {
        is AuthState.Authenticated -> Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(BrandGreenPrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = if (state.isAdmin) BrandGold else BrandGreenPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.isAdmin) "Compte administrateur" else "Connecté",
                        color = if (state.isAdmin) BrandGold else BrandGreenPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.email.ifBlank { state.displayName },
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onSignOut) {
                    Text(
                        text = "Se déconnecter",
                        color = HealthCritical,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        is AuthState.Guest -> Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = BrandGreenPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Vous êtes en mode invité",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Créez un compte pour synchroniser votre jardin et retrouver vos analyses sur un autre appareil.",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onSignIn,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("profile_sign_in_btn")
                ) {
                    Text(
                        text = "Se connecter ou s'inscrire",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        AuthState.Loading -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = BrandGreenPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Vérification de la session…",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }

        is AuthState.Error -> {
            // Errors during login are surfaced inside AuthScreen; nothing to render here.
        }
    }
}
