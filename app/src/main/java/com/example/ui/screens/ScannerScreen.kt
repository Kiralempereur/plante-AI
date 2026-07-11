package com.example.ui.screens

import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.asImageBitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.content.Context
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import android.graphics.BitmapFactory
import android.graphics.Matrix
import com.example.ui.theme.*
import com.example.ui.util.SamplePlants
import com.example.ui.viewmodel.PlantiaViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

fun isNetworkAvailable(context: Context): Boolean {
    try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm != null) {
            val activeNetwork = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    } catch (e: Exception) {
        return false
    }
    return false
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ScannerScreen(
    viewModel: PlantiaViewModel,
    onNavigateToLoading: () -> Unit,
    onNavigateToResult: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // Core permission handler
    val cameraPermissionState = rememberPermissionState(android.Manifest.permission.CAMERA)

    // Scanner working state is hoisted in the ViewModel so it survives leaving
    // and returning to the tab: imported photos are never lost and no analysis
    // is ever auto-triggered on return.
    val selectedOrgan by viewModel.scannerOrgan.collectAsState()
    val capturedBitmaps by viewModel.scannerImages.collectAsState()

    var isFlashEnabled by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var manualQueryName by remember { mutableStateOf("") }
    var isOnline by remember { mutableStateOf(isNetworkAvailable(context)) }

    // React to connectivity changes via a system callback instead of polling —
    // instant, and it doesn't keep a coroutine spinning every 3 seconds.
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { isOnline = true }
            override fun onLost(network: Network) { isOnline = isNetworkAvailable(context) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                isOnline = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        try {
            cm?.registerDefaultNetworkCallback(callback)
        } catch (e: Exception) {
            isOnline = isNetworkAvailable(context)
        }
        onDispose {
            try { cm?.unregisterNetworkCallback(callback) } catch (e: Exception) {}
        }
    }
    
    // Laser scanning horizontal line animation
    val infiniteTransition = rememberInfiniteTransition(label = "laserScanner")
    val sweepProgress by infiniteTransition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserProgress"
    )

    fun addBitmap(bitmap: Bitmap) {
        val added = viewModel.addScannerImage(bitmap)
        if (!added) {
            Toast.makeText(context, "Limite de ${viewModel.maxScannerImages} photos maximum atteinte pour l'analyse horticole.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Photo ajoutée (${capturedBitmaps.size + 1}/${viewModel.maxScannerImages}). Prenez d'autres angles si besoin !", Toast.LENGTH_SHORT).show()
        }
    }

    // Photo Picker launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
                } else {
                    null
                }
                val bitmap = if (source != null) {
                    android.graphics.ImageDecoder.decodeBitmap(source)
                } else {
                    @Suppress("DEPRECATION")
                    android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                
                addBitmap(bitmap)
            } catch (e: Exception) {
                Toast.makeText(context, "Erreur lors du chargement de l'image : ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Full-resolution capture bound to the live CameraX preview (below), so the
    // photo analyzed is exactly the framed viewfinder image — not a low-res
    // system thumbnail.
    val imageCapture = remember { ImageCapture.Builder().build() }

    fun capturePhoto() {
        imageCapture.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        addBitmap(imageProxyToBitmap(image))
                    } catch (e: Exception) {
                        Toast.makeText(context, "Impossible de traiter la photo capturée.", Toast.LENGTH_SHORT).show()
                    } finally {
                        image.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Toast.makeText(context, "Échec de la capture : ${exception.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandDarkBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .statusBarsPadding()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Scanner Horticole",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = "AI Scanner Engine certification",
                    tint = BrandGreenPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            if (!isOnline) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE57373).copy(alpha = 0.15f))
                        .border(1.dp, Color(0xFFE57373), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = "Offline",
                        tint = Color(0xFFE57373),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Vous êtes actuellement hors-ligne 📡",
                            color = Color(0xFFE57373),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "L'analyse horticole d'urgence basculera automatiquement sur la base autonome locale.",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 9.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            
            // Organ selector — the 7 dedicated analysis pipelines (#6). Scrollable so
            // every organ (leaf, flower, fruit, bark, seed, stem, root) is reachable.
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(
                    listOf(
                        "leaf" to "🍃 Feuille",
                        "flower" to "🌸 Fleur",
                        "fruit" to "🍎 Fruit",
                        "bark" to "🪵 Écorce",
                        "seed" to "🌰 Graine",
                        "stem" to "🌱 Tige",
                        "root" to "🪴 Racine"
                    )
                ) { (orgKey, orgLabel) ->
                    val isSelected = selectedOrgan == orgKey
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) BrandGreenPrimary else BrandDarkSurface)
                            .border(1.dp, if (isSelected) Color.Transparent else Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .clickable { viewModel.setScannerOrgan(orgKey) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = orgLabel,
                            color = if (isSelected) BrandDarkBg else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Central Smart Viewfinder with Real Video Stream + Laser Sweep
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.dp, BrandGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    .background(BrandDarkSurface),
                contentAlignment = Alignment.Center
            ) {
                if (cameraPermissionState.status.isGranted) {
                    // Modern CameraX Viewfinder preview
                    CameraPreview(
                        modifier = Modifier.fillMaxSize(),
                        isTorchOn = isFlashEnabled,
                        imageCapture = imageCapture
                    )

                    // Compact premium floating flash activator / deactivator
                    IconButton(
                        onClick = { isFlashEnabled = !isFlashEnabled },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(BrandDarkBg.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                            .testTag("flashlight_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isFlashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = "Activer ou désactiver le flash",
                            tint = if (isFlashEnabled) BrandGreenPrimary else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Animated neon laser sweep horizontal line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .align(Alignment.TopCenter)
                            .offset(y = maxHeight * sweepProgress)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        BrandGreenPrimary.copy(alpha = 0.1f),
                                        BrandGreenPrimary,
                                        Color.White,
                                        BrandGreenPrimary,
                                        BrandGreenPrimary.copy(alpha = 0.1f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Overlay target HUD indicators
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Target grid focus",
                            tint = BrandGreenPrimary.copy(alpha = 0.7f),
                            modifier = Modifier.size(80.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(BrandDarkBg.copy(alpha = 0.75f))
                                .border(1.dp, BrandGreenPrimary.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(BrandGreenPrimary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Mise au point IA active",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    // Polite customized in-viewfinder permission proposal
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = BrandGreenPrimary.copy(alpha = 0.8f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Accès à la caméra requis",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pour diagnostiquer et identifier instantanément vos feuilles ou fleurs, Plantia a besoin d'accéder à l'appareil photo.",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { cameraPermissionState.launchPermissionRequest() },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Autoriser l'appareil photo",
                                color = BrandDarkBg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // The Botanical Presets Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Text(
                    text = "Échantillons botaniques (Analyse IA virtuelle)",
                    color = BrandGreenPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(SamplePlants.presets) { preset ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BrandDarkSurface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .width(220.dp)
                                .clickable {
                                    val bitmap = SamplePlants.loadPresetBitmap(context, preset.imageType)
                                    onNavigateToLoading()
                                    viewModel.analyzePlantImage(
                                        bitmap = bitmap,
                                        presetName = preset.name,
                                        presetType = preset.imageType
                                    ) { id ->
                                        onNavigateToResult(id)
                                    }
                                }
                                .testTag("scanner_preset_${preset.imageType}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (preset.imageType == "healthy") HealthExcellent.copy(alpha = 0.2f)
                                            else if (preset.imageType == "withered") HealthWarning.copy(alpha = 0.2f)
                                            else HealthCritical.copy(alpha = 0.2f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(preset.iconEmoji, fontSize = 20.sp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = preset.name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Analyser cet échantillon",
                                        color = BrandGreenPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Display captured multi-photo list if any
            if (capturedBitmaps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BrandDarkSurface)
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Photos capturées (${capturedBitmaps.size}/${viewModel.maxScannerImages}) :",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (capturedBitmaps.size > 1) {
                                Text(
                                    text = "L'IA combinera ces angles 🎯",
                                    color = BrandGreenPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Text(
                                text = "Tout effacer",
                                color = Color(0xFFE57373),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.clearScannerImages() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        capturedBitmaps.forEachIndexed { idx, bmp ->
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, BrandGreenPrimary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            ) {
                                androidx.compose.foundation.Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Photo $idx",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                                // Delete button — small badge, but with an
                                // expanded 32dp touch target so it is easy to hit.
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(32.dp)
                                        .clickable {
                                            viewModel.removeScannerImage(idx)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .background(Color.Red, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Supprimer la photo ${idx + 1}",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onNavigateToLoading()
                            viewModel.analyzePlantImages(capturedBitmaps, organ = selectedOrgan) { id ->
                                onNavigateToResult(id)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Analytics,
                            contentDescription = null,
                            tint = BrandDarkBg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Lancer l'analyse horticole (${capturedBitmaps.size} photo${if (capturedBitmaps.size > 1) "s" else ""})",
                            color = BrandDarkBg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(4.dp))
            
            // Troubleshooting Option / Manual entry button (No photo required)
            Button(
                onClick = { showManualDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = BrandDarkSurface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("manual_identification_btn"),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = BrandGreenPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Dépannage : Saisie Manuelle (Sans photo)",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Camera Controls Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Gallery access button
                IconButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    colors = IconButtonDefaults.iconButtonColors(containerColor = BrandDarkSurface),
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Ouvrir la galerie",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Capture shutter action
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(BrandGreenPrimary, BrandGreenPrimary.copy(alpha = 0.4f))
                            )
                        )
                        .clickable {
                            if (cameraPermissionState.status.isGranted) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                capturePhoto()
                            } else {
                                cameraPermissionState.launchPermissionRequest()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Prendre photo",
                            tint = BrandDarkBg,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Info helpful popup indicator
                IconButton(
                    onClick = {
                        Toast.makeText(
                            context,
                            "Sélectionnez un échantillon ou prenez une photo de près pour analyse.",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    colors = IconButtonDefaults.iconButtonColors(containerColor = BrandDarkSurface),
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Conseils de scan",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Custom Manual Entry Dialog for Fallbacks & Error support
        if (showManualDialog) {
            AlertDialog(
                onDismissRequest = { showManualDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Eco,
                            contentDescription = null,
                            tint = BrandGreenPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ajout Manuel Botanique",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Une erreur d'appareil photo, de mise au point ou d'éclairage ? Entrez le nom (vulgaire ou scientifique) de la plante pour en générer sa fiche d'entretien complète.",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                        OutlinedTextField(
                            value = manualQueryName,
                            onValueChange = { manualQueryName = it },
                            placeholder = { Text("Ex : Monstera Deliciosa, Ficus Lyrata, Tomate...", color = Color.White.copy(alpha = 0.4f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandGreenPrimary,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                focusedLabelColor = BrandGreenPrimary,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = BrandGreenPrimary
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_plant_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (manualQueryName.isNotBlank()) {
                                val query = manualQueryName.trim()
                                showManualDialog = false
                                manualQueryName = ""
                                onNavigateToLoading()
                                viewModel.registerPlantManually(query) { id ->
                                    onNavigateToResult(id)
                                }
                            } else {
                                Toast.makeText(context, "Veuillez saisir un nom de plante", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                        enabled = manualQueryName.isNotBlank()
                    ) {
                        Text("Rechercher & Créer", color = BrandDarkBg, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showManualDialog = false }) {
                        Text("Annuler", color = Color.White.copy(alpha = 0.6f))
                    }
                },
                containerColor = BrandDarkSurface,
                shape = RoundedCornerShape(20.dp)
            )
        }
    }
}

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    isTorchOn: Boolean = false,
    imageCapture: ImageCapture
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { androidx.camera.view.PreviewView(context).apply {
        scaleType = androidx.camera.view.PreviewView.ScaleType.FILL_CENTER
    } }

    LaunchedEffect(lifecycleOwner, isTorchOn) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageCapture
                )
                camera.cameraControl.enableTorch(isTorchOn)
            } catch (e: Exception) {
                android.util.Log.e("CameraPreview", "CameraX initialization failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

/** Converts a JPEG [ImageProxy] from ImageCapture into an upright [Bitmap]. */
private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
    val buffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    val rotation = image.imageInfo.rotationDegrees
    return if (rotation != 0) {
        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    } else {
        decoded
    }
}
