package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.PlantiaViewModel

private enum class AuthTab { SignIn, SignUp }

/**
 * Optional-login gateway. Two tabs (Connexion / Inscription), a "Continuer en invité"
 * escape hatch, and a "Mot de passe oublié" flow. Firebase failures surface as inline
 * errors read from [PlantiaViewModel.authError].
 */
@Composable
fun AuthScreen(
    viewModel: PlantiaViewModel,
    onAuthenticated: () -> Unit,
    onContinueAsGuest: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(AuthTab.SignIn) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val authError by viewModel.authError.collectAsState()
    val isLoading by viewModel.isAuthLoading.collectAsState()
    val configured = viewModel.isFirebaseConfigured
    val context = LocalContext.current

    // Clear any lingering error when the user switches tab or edits inputs.
    LaunchedEffect(selectedTab) { viewModel.clearAuthError() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandDarkBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.xl, vertical = Spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuthHeader()
            Spacer(modifier = Modifier.height(Spacing.xxl))

            if (!configured) {
                FirebaseUnconfiguredNotice()
                Spacer(modifier = Modifier.height(Spacing.lg))
            }

            SegmentedTabs(
                selected = selectedTab,
                onSelect = { selectedTab = it }
            )
            Spacer(modifier = Modifier.height(Spacing.xl))

            if (selectedTab == AuthTab.SignUp) {
                AuthTextField(
                    value = displayName,
                    onChange = { displayName = it; viewModel.clearAuthError() },
                    label = "Nom d'affichage",
                    icon = Icons.Rounded.Person,
                    keyboard = KeyboardType.Text,
                    testTag = "auth_name_field"
                )
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            AuthTextField(
                value = email,
                onChange = { email = it; viewModel.clearAuthError() },
                label = "Adresse email",
                icon = Icons.Rounded.Email,
                keyboard = KeyboardType.Email,
                testTag = "auth_email_field"
            )
            Spacer(modifier = Modifier.height(Spacing.md))

            AuthTextField(
                value = password,
                onChange = { password = it; viewModel.clearAuthError() },
                label = "Mot de passe",
                icon = Icons.Rounded.Lock,
                keyboard = KeyboardType.Password,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    val visibilityIcon = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = visibilityIcon,
                            contentDescription = if (passwordVisible) "Masquer" else "Afficher",
                            tint = Color.White.copy(alpha = 0.6f)
                        )
                    }
                },
                testTag = "auth_password_field"
            )

            AnimatedVisibility(visible = authError != null, enter = fadeIn(), exit = fadeOut()) {
                Column {
                    Spacer(modifier = Modifier.height(Spacing.md))
                    Text(
                        text = authError ?: "",
                        color = HealthCritical,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (selectedTab == AuthTab.SignIn) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = {
                            viewModel.sendPasswordReset(email) {
                                Toast.makeText(
                                    context,
                                    "Un email de réinitialisation a été envoyé à $email.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        enabled = configured && !isLoading
                    ) {
                        Text(
                            text = "Mot de passe oublié ?",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            Button(
                onClick = {
                    if (selectedTab == AuthTab.SignIn) {
                        viewModel.signIn(email, password, onAuthenticated)
                    } else {
                        viewModel.signUp(email, password, displayName, onAuthenticated)
                    }
                },
                enabled = configured && !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = Radius.ShapeLg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("auth_submit_btn")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = BrandDarkBg,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (selectedTab == AuthTab.SignIn) "Se connecter" else "Créer mon compte",
                        color = BrandDarkBg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = Spacing.xxl),
                color = Color.White.copy(alpha = 0.1f)
            )

            Spacer(modifier = Modifier.height(Spacing.lg))

            TextButton(
                onClick = onContinueAsGuest,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("continue_guest_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonOutline,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = "Continuer en invité",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            Text(
                text = "L'accès invité est complet : votre historique reste local. Créez un compte pour synchroniser et retrouver vos plantes sur un autre appareil.",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 10.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Spacing.md)
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Sub-composables
// -----------------------------------------------------------------------------

@Composable
private fun AuthHeader() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Eco,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(Spacing.md))
        Text(
            text = "Plantia AI",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(Spacing.xs))
        Text(
            text = "Diagnostic botanique par intelligence artificielle",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FirebaseUnconfiguredNotice() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.ShapeMd)
            .background(HealthWarning.copy(alpha = 0.10f))
            .border(1.dp, HealthWarning.copy(alpha = 0.35f), Radius.ShapeMd)
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = HealthWarning,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(Spacing.sm))
        Column {
            Text(
                text = "Firebase non configuré",
                color = HealthWarning,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "google-services.json est absent. Utilisez le mode invité en attendant la configuration.",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 10.sp,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
private fun SegmentedTabs(selected: AuthTab, onSelect: (AuthTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.ShapeLg)
            .background(BrandDarkSurface)
            .padding(Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        AuthTab.values().forEach { tab ->
            val isSelected = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(Radius.ShapeMd)
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(vertical = Spacing.md),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (tab == AuthTab.SignIn) "Connexion" else "Inscription",
                    color = if (isSelected) BrandDarkBg else Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboard: KeyboardType,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        trailingIcon = trailingIcon,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = visualTransformation,
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = MaterialTheme.colorScheme.primary
        ),
        shape = Radius.ShapeMd
    )
}
