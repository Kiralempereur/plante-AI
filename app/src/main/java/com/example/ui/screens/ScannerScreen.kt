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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.Dp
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
    val haptic = LocalHapticFeedback.current

    val cameraPermissionState = rememberPermissionState(android.Manifest.permission.CAMERA)

    val selectedOrgan by viewModel.scannerOrgan.collectAsState()
    val capturedBitmaps by viewModel.scannerImages.collectAsState()

    var isFlashEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var manualQueryName by remember { mutableStateOf("") }
    var isOnline by remember { mutableStateOf(isNetworkAvailable(context)) }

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

    val imageCapture = remember { ImageCapture.Builder().build() }

    fun addBitmap(bitmap: Bitmap) {
        val added = viewModel.addScannerImage(bitmap)
        if (!added) {
            Toast.makeText(context, "Limite de ${viewModel.maxScannerImages} photos maximum atteinte pour l'analyse horticole.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Photo ajoutée (${capturedBitmaps.size + 1}/${viewModel.maxScannerImages}). Prenez d'autres angles si besoin !", Toast.LENGTH_SHORT).show()
        }
    }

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
                        isCapturing = false
                    }
                }
                override fun onError(exception: ImageCaptureException) {
                    Toast.makeText(context, "Échec de la capture : ${exception.localizedMessage}", Toast.LENGTH_SHORT).show()
                    isCapturing = false
                }
            }
        )
    }

    // CameraX only accepts one in-flight takePicture() call at a time; a second
    // tap while a capture is still processing was previously silently dropped
    // (no photo added, no feedback). This flag disables the shutter until the
    // previous capture's callback fires, so every tap either captures or is
    // visibly ignored via the disabled state, never lost silently.
    val onCapture: () -> Unit = {
        if (!cameraPermissionState.status.isGranted) {
            cameraPermissionState.launchPermissionRequest()
        } else if (!isCapturing) {
            isCapturing = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            capturePhoto()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandDarkBg)
    ) {
        val widthClass = classifyWidth(maxWidth)
        val isWide = widthClass != WindowWidthSize.Compact

        // Viewfinder dimensions adapt to available space:
        //   Compact  -> aspect 3/4 with a comfortable min height
        //   Medium/Expanded -> larger min height, still bounded so it never eats the screen
        val viewfinderMinHeight: Dp = when (widthClass) {
            WindowWidthSize.Compact -> 260.dp
            WindowWidthSize.Medium -> 320.dp
            WindowWidthSize.Expanded -> 380.dp
        }
        val viewfinderMaxHeight: Dp = when (widthClass) {
            WindowWidthSize.Compact -> 400.dp
            WindowWidthSize.Medium -> 480.dp
            WindowWidthSize.Expanded -> 560.dp
        }

        // ---------- Composables shared between the two layouts ----------
        val header: @Composable () -> Unit = {
            ScannerHeader()
        }
        val offlineBanner: @Composable () -> Unit = {
            if (!isOnline) {
                OfflineBanner()
                Spacer(modifier = Modifier.height(Spacing.sm))
            }
        }
        val organSelector: @Composable () -> Unit = {
            OrganSelector(
                selectedOrgan = selectedOrgan,
                onSelect = { viewModel.setScannerOrgan(it) }
            )
        }
        val viewfinder: @Composable () -> Unit = {
            Viewfinder(
                cameraGranted = cameraPermissionState.status.isGranted,
                onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
                imageCapture = imageCapture,
                isFlashEnabled = isFlashEnabled,
                onToggleFlash = { isFlashEnabled = !isFlashEnabled },
                minHeight = viewfinderMinHeight,
                maxHeight = viewfinderMaxHeight
            )
        }
        val botanicalPresets: @Composable () -> Unit = {
            BotanicalPresets(
                onSelectPreset = { preset ->
                    val bitmap = SamplePlants.loadPresetBitmap(context, preset.imageType)
                    onNavigateToLoading()
                    viewModel.analyzePlantImage(
                        bitmap = bitmap,
                        presetName = preset.name,
                        presetType = preset.imageType
                    ) { id -> onNavigateToResult(id) }
                }
            )
        }
        val capturedStrip: @Composable () -> Unit = {
            if (capturedBitmaps.isNotEmpty()) {
                CapturedPhotosStrip(
                    bitmaps = capturedBitmaps,
                    maxImages = viewModel.maxScannerImages,
                    onRemove = { viewModel.removeScannerImage(it) },
                    onClear = { viewModel.clearScannerImages() },
                    onAnalyze = {
                        onNavigateToLoading()
                        viewModel.analyzePlantImages(capturedBitmaps, organ = selectedOrgan) { id ->
                            onNavigateToResult(id)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(Spacing.sm))
            }
        }
        val manualEntryButton: @Composable () -> Unit = {
            ManualEntryButton(onClick = { showManualDialog = true })
        }
        val cameraControls: @Composable () -> Unit = {
            CameraControls(
                onOpenGallery = { galleryLauncher.launch("image/*") },
                onCapture = onCapture,
                isCapturing = isCapturing,
                onShowInfo = {
                    Toast.makeText(
                        context,
                        "Sélectionnez un échantillon ou prenez une photo de près pour analyse.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        }

        if (!isWide) {
            // ---------------- Compact (phone portrait) ----------------
            // Column scrollable so the captured-photos section can appear without
            // shrinking the viewfinder. THIS is the fix for the reported bug.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .statusBarsPadding()
                    .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                header()
                Spacer(modifier = Modifier.height(Spacing.md))
                offlineBanner()
                organSelector()
                Spacer(modifier = Modifier.height(Spacing.md))
                viewfinder()
                Spacer(modifier = Modifier.height(Spacing.lg))
                botanicalPresets()
                Spacer(modifier = Modifier.height(Spacing.md))
                capturedStrip()
                manualEntryButton()
                Spacer(modifier = Modifier.height(Spacing.md))
                cameraControls()
                Spacer(modifier = Modifier.height(Spacing.md))
            }
        } else {
            // ------------- Medium / Expanded (tablet / landscape / foldable) -------------
            // Two-column layout:  Viewfinder on the left, controls stack on the right.
            // Right column has its own scroll so viewfinder height stays stable.
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .statusBarsPadding()
                    .padding(Spacing.xl),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
            ) {
                Column(
                    modifier = Modifier
                        .weight(if (widthClass == WindowWidthSize.Expanded) 0.6f else 0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    header()
                    Spacer(modifier = Modifier.height(Spacing.md))
                    offlineBanner()
                    organSelector()
                    Spacer(modifier = Modifier.height(Spacing.md))
                    viewfinder()
                    Spacer(modifier = Modifier.height(Spacing.md))
                    cameraControls()
                    Spacer(modifier = Modifier.height(Spacing.md))
                }
                Column(
                    modifier = Modifier
                        .weight(if (widthClass == WindowWidthSize.Expanded) 0.4f else 0.45f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    capturedStrip()
                    botanicalPresets()
                    Spacer(modifier = Modifier.height(Spacing.md))
                    manualEntryButton()
                    Spacer(modifier = Modifier.height(Spacing.md))
                }
            }
        }

        if (showManualDialog) {
            ManualEntryDialog(
                value = manualQueryName,
                onValueChange = { manualQueryName = it },
                onDismiss = { showManualDialog = false },
                onConfirm = {
                    val query = manualQueryName.trim()
                    if (query.isNotBlank()) {
                        showManualDialog = false
                        manualQueryName = ""
                        onNavigateToLoading()
                        viewModel.registerPlantManually(query) { id -> onNavigateToResult(id) }
                    } else {
                        Toast.makeText(context, "Veuillez saisir un nom de plante", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }
}

// =========================================================================
// Sub-composables — split for readability and testability.
// =========================================================================

@Composable
private fun ScannerHeader() {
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
}

@Composable
private fun OfflineBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.ShapeMd)
            .background(Color(0xFFE57373).copy(alpha = 0.15f))
            .border(1.dp, Color(0xFFE57373), Radius.ShapeMd)
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = "Offline",
            tint = Color(0xFFE57373),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(Spacing.sm))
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

@Composable
private fun OrganSelector(selectedOrgan: String, onSelect: (String) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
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
                    .clip(Radius.ShapeMd)
                    .background(if (isSelected) BrandGreenPrimary else BrandDarkSurface)
                    .border(
                        1.dp,
                        if (isSelected) Color.Transparent else Color.White.copy(alpha = 0.15f),
                        Radius.ShapeMd
                    )
                    .clickable { onSelect(orgKey) }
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
}

@Composable
private fun Viewfinder(
    cameraGranted: Boolean,
    onRequestPermission: () -> Unit,
    imageCapture: ImageCapture,
    isFlashEnabled: Boolean,
    onToggleFlash: () -> Unit,
    minHeight: Dp,
    maxHeight: Dp
) {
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

    // heightIn MUST come before aspectRatio: aspectRatio resolves its height from the
    // incoming constraints, so applying it first locks a tight height purely from the
    // width (width / 0.75), and the heightIn that followed had nothing left to clamp —
    // that's why the frame could balloon well past viewfinderMaxHeight. Bounding the
    // constraints first lets aspectRatio pick 3:4 only when it actually fits.
    // No .weight, no SpaceBetween  ->  size is stable when other sections appear.
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight, max = maxHeight)
            .aspectRatio(3f / 4f)
            .clip(Radius.ShapeXxl)
            .border(2.dp, BrandGreenPrimary.copy(alpha = 0.5f), Radius.ShapeXxl)
            .background(BrandDarkSurface),
        contentAlignment = Alignment.Center
    ) {
        // Actual measured height of the viewfinder — used to animate the laser
        // sweep so it stays within the frame regardless of screen size.
        val measuredHeight = this.maxHeight
        if (cameraGranted) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                isTorchOn = isFlashEnabled,
                imageCapture = imageCapture
            )
            IconButton(
                onClick = onToggleFlash,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacing.lg)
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = measuredHeight * sweepProgress)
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
                Spacer(modifier = Modifier.height(Spacing.md))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(Radius.ShapeXl)
                        .background(BrandDarkBg.copy(alpha = 0.75f))
                        .border(1.dp, BrandGreenPrimary.copy(alpha = 0.3f), Radius.ShapeXl)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(BrandGreenPrimary)
                    )
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Text(
                        text = "Mise au point IA active",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    tint = BrandGreenPrimary.copy(alpha = 0.8f),
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(Spacing.md))
                Text(
                    text = "Accès à la caméra requis",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(Spacing.sm))
                Text(
                    text = "Pour diagnostiquer et identifier instantanément vos feuilles ou fleurs, Plantia a besoin d'accéder à l'appareil photo.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(Spacing.xl))
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                    shape = Radius.ShapeMd,
                    contentPadding = PaddingValues(horizontal = Spacing.xl, vertical = Spacing.md)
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
}

@Composable
private fun BotanicalPresets(onSelectPreset: (com.example.ui.util.SamplePlantPreset) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Échantillons botaniques (Analyse IA virtuelle)",
            color = BrandGreenPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = Spacing.sm)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(SamplePlants.presets) { preset ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = BrandDarkSurface),
                    shape = Radius.ShapeLg,
                    modifier = Modifier
                        .width(220.dp)
                        .clickable { onSelectPreset(preset) }
                        .testTag("scanner_preset_${preset.imageType}")
                ) {
                    Row(
                        modifier = Modifier.padding(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    when (preset.imageType) {
                                        "healthy" -> HealthExcellent.copy(alpha = 0.2f)
                                        "withered" -> HealthWarning.copy(alpha = 0.2f)
                                        else -> HealthCritical.copy(alpha = 0.2f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(preset.iconEmoji, fontSize = 20.sp)
                        }
                        Spacer(modifier = Modifier.width(Spacing.sm))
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
}

@Composable
private fun CapturedPhotosStrip(
    bitmaps: List<Bitmap>,
    maxImages: Int,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
    onAnalyze: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.ShapeLg)
            .background(BrandDarkSurface)
            .border(1.dp, Color.White.copy(alpha = 0.1f), Radius.ShapeLg)
            .padding(Spacing.md)
    ) {
        // Header used to be one Row with three competing texts (count label,
        // "L'IA combinera ces angles" hint, "Tout effacer"). Once the hint text
        // appeared at 2+ photos, the combined content no longer fit the card
        // width and "Tout effacer" wrapped across 3 lines, ballooning this
        // card's height right when a 2nd photo was added. The hint now sits on
        // its own line below, so the top row only ever holds two short texts.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Photos capturées (${bitmaps.size}/$maxImages) :",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f, fill = false)
            )
            Text(
                text = "Tout effacer",
                color = Color(0xFFE57373),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .clip(Radius.ShapeSm)
                    .clickable { onClear() }
                    .padding(horizontal = Spacing.sm, vertical = Spacing.xxs)
            )
        }
        if (bitmaps.size > 1) {
            Spacer(modifier = Modifier.height(Spacing.xxs))
            Text(
                text = "L'IA combinera ces angles 🎯",
                color = BrandGreenPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(Spacing.md))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            bitmaps.forEachIndexed { idx, bmp ->
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(Radius.ShapeSm)
                        .border(1.dp, BrandGreenPrimary.copy(alpha = 0.3f), Radius.ShapeSm)
                ) {
                    androidx.compose.foundation.Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Photo $idx",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(32.dp)
                            .clickable { onRemove(idx) },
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
        Spacer(modifier = Modifier.height(Spacing.md))
        Button(
            onClick = onAnalyze,
            colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
            shape = Radius.ShapeMd,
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
            Spacer(modifier = Modifier.width(Spacing.sm))
            Text(
                text = "Lancer l'analyse horticole (${bitmaps.size} photo${if (bitmaps.size > 1) "s" else ""})",
                color = BrandDarkBg,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun ManualEntryButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = BrandDarkSurface),
        shape = Radius.ShapeLg,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("manual_identification_btn"),
        contentPadding = PaddingValues(horizontal = Spacing.lg)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = BrandGreenPrimary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(Spacing.sm))
        Text(
            text = "Dépannage : Saisie Manuelle (Sans photo)",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CameraControls(
    onOpenGallery: () -> Unit,
    onCapture: () -> Unit,
    onShowInfo: () -> Unit,
    isCapturing: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        IconButton(
            onClick = onOpenGallery,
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
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(BrandGreenPrimary, BrandGreenPrimary.copy(alpha = 0.4f))
                    )
                )
                .clickable(enabled = !isCapturing) { onCapture() },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                if (isCapturing) {
                    CircularProgressIndicator(
                        color = BrandDarkBg,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = "Prendre photo",
                        tint = BrandDarkBg,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
        IconButton(
            onClick = onShowInfo,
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

@Composable
private fun ManualEntryDialog(
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Eco,
                    contentDescription = null,
                    tint = BrandGreenPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = "Ajout Manuel Botanique",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(
                    text = "Une erreur d'appareil photo, de mise au point ou d'éclairage ? Entrez le nom (vulgaire ou scientifique) de la plante pour en générer sa fiche d'entretien complète.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = {
                        Text(
                            "Ex : Monstera Deliciosa, Ficus Lyrata, Tomate...",
                            color = Color.White.copy(alpha = 0.4f)
                        )
                    },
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
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                enabled = value.isNotBlank()
            ) {
                Text("Rechercher & Créer", color = BrandDarkBg, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = Color.White.copy(alpha = 0.6f))
            }
        },
        containerColor = BrandDarkSurface,
        shape = Radius.ShapeXl
    )
}

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    isTorchOn: Boolean = false,
    imageCapture: ImageCapture
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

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
