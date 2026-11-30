package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.auth.AuthState
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import com.example.ui.viewmodel.PlantiaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Admin-only dashboard. Displays every user document in Firestore with their
 * email, display name, sign-up date and scan count. A per-row Ban/Unban button
 * flips the `suspended` flag — the next time a suspended user tries to sign in,
 * the ViewModel signs them straight back out.
 *
 * Access control: the composable itself checks `authState.isAdmin` and shows a
 * denial view if the caller is not admin. Firestore rules do the same check
 * server-side so this is defence-in-depth, not the primary gate.
 */
@Composable
fun AdminPanelScreen(
    viewModel: PlantiaViewModel,
    onNavigateBack: () -> Unit
) {
    val authState by viewModel.authState.collectAsState()
    val users by viewModel.adminUsers.collectAsState()
    val isLoading by viewModel.isAdminLoading.collectAsState()

    val isAdmin = (authState as? AuthState.Authenticated)?.isAdmin == true
    var pendingBanUser by remember { mutableStateOf<UserProfile?>(null) }

    LaunchedEffect(isAdmin) {
        if (isAdmin) viewModel.loadUsers()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Retour",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Panneau d'administration",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (users.isEmpty()) "Chargement…" else "${users.size} utilisateur${if (users.size > 1) "s" else ""}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { viewModel.loadUsers() }) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Recharger",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

        if (!isAdmin) {
            AccessDenied()
            return@Column
        }

        if (isLoading && users.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@Column
        }

        if (users.isEmpty()) {
            EmptyAdmin()
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            item {
                SummaryStats(users = users)
                Spacer(modifier = Modifier.height(Spacing.sm))
            }
            items(users, key = { it.uid }) { user ->
                UserRow(
                    user = user,
                    onToggleBan = { pendingBanUser = user }
                )
            }
        }
    }

    pendingBanUser?.let { user ->
        BanConfirmDialog(
            user = user,
            onDismiss = { pendingBanUser = null },
            onConfirm = {
                viewModel.toggleUserSuspension(user.uid, !user.suspended)
                pendingBanUser = null
            }
        )
    }
}

@Composable
private fun SummaryStats(users: List<UserProfile>) {
    val totalScans = users.sumOf { it.scanCount }
    val activeCount = users.count { !it.suspended }
    val suspendedCount = users.count { it.suspended }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        StatChip(
            label = "Actifs",
            value = activeCount.toString(),
            color = HealthExcellent,
            modifier = Modifier.weight(1f)
        )
        StatChip(
            label = "Suspendus",
            value = suspendedCount.toString(),
            color = HealthCritical,
            modifier = Modifier.weight(1f)
        )
        StatChip(
            label = "Scans totaux",
            value = totalScans.toString(),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(Radius.ShapeLg)
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.25f), Radius.ShapeLg)
            .padding(vertical = Spacing.md, horizontal = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = value, color = color, fontSize = 20.sp, fontWeight = FontWeight.Black)
        Text(text = label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 10.sp)
    }
}

@Composable
private fun UserRow(user: UserProfile, onToggleBan: () -> Unit) {
    val dateStr = remember(user.createdAt) {
        if (user.createdAt <= 0L) "—"
        else SimpleDateFormat("dd/MM/yyyy", Locale.FRENCH).format(Date(user.createdAt))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.ShapeLg)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (user.suspended) HealthCritical.copy(alpha = 0.3f) else Color.Transparent,
                Radius.ShapeLg
            )
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar circle with initial
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    when {
                        user.isAdmin -> BrandGold.copy(alpha = 0.20f)
                        user.suspended -> HealthCritical.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            val initial = user.displayName.firstOrNull()?.uppercase()
                ?: user.email.firstOrNull()?.uppercase() ?: "?"
            Text(
                text = initial,
                color = when {
                    user.isAdmin -> BrandGold
                    user.suspended -> HealthCritical
                    else -> MaterialTheme.colorScheme.primary
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(Spacing.md))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = user.displayName.ifBlank { user.email.substringBefore('@') },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (user.isAdmin) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(Radius.ShapeSm)
                            .background(BrandGold.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(text = "ADMIN", color = BrandGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (user.suspended) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(Radius.ShapeSm)
                            .background(HealthCritical.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(text = "SUSPENDU", color = HealthCritical, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(
                text = user.email,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row {
                Text(text = "Inscrit le $dateStr", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(text = "• ${user.scanCount} scan${if (user.scanCount > 1) "s" else ""}", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.width(Spacing.sm))

        if (!user.isAdmin) {
            IconButton(onClick = onToggleBan) {
                Icon(
                    imageVector = if (user.suspended) Icons.Rounded.LockOpen else Icons.Rounded.Block,
                    contentDescription = if (user.suspended) "Réactiver" else "Suspendre",
                    tint = if (user.suspended) HealthExcellent else HealthCritical,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun BanConfirmDialog(user: UserProfile, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val isReactivating = user.suspended
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isReactivating) Icons.Rounded.LockOpen else Icons.Rounded.Block,
                contentDescription = null,
                tint = if (isReactivating) HealthExcellent else HealthCritical,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (isReactivating) "Réactiver ce compte ?" else "Suspendre ce compte ?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (isReactivating) {
                    "${user.email} pourra à nouveau se connecter à l'app."
                } else {
                    "${user.email} sera immédiatement déconnecté à sa prochaine tentative de connexion. Cette action est réversible."
                }
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isReactivating) HealthExcellent else HealthCritical
                )
            ) {
                Text(
                    text = if (isReactivating) "Réactiver" else "Suspendre",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = Radius.ShapeXl
    )
}

@Composable
private fun AccessDenied() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = HealthCritical.copy(alpha = 0.7f),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(Spacing.lg))
        Text(
            text = "Accès refusé",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(Spacing.sm))
        Text(
            text = "Ce panneau est réservé au compte administrateur.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun EmptyAdmin() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PeopleOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(Spacing.md))
        Text(text = "Aucun utilisateur inscrit", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(Spacing.xs))
        Text(
            text = "Les inscriptions apparaîtront ici en temps réel.",
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            fontSize = 11.sp
        )
    }
}
