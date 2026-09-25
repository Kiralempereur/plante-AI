package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.PlantAnalysis
import com.example.ui.theme.*
import com.example.ui.util.*
import com.example.ui.viewmodel.PlantiaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: PlantiaViewModel,
    onNavigateToScan: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToPremium: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToLoading: () -> Unit,
    onNavigateToChat: () -> Unit
) {
    val analyses by viewModel.historyList.collectAsState()
    val isPremium by viewModel.isPremium.collectAsState()
    val context = LocalContext.current

    // Search fields
    var searchPrompt by remember { mutableStateOf("") }
    var searchTabIndex by remember { mutableStateOf(0) } // 0 = Tout, 1 = Mon Jardin, 2 = Encyclopédie, 3 = Conseils
    var showOnlyFavorites by remember { mutableStateOf(false) }

    // Dialog state for clicked search items
    var selectedEncyclopediaPlant by remember { mutableStateOf<EncyclopediaPlant?>(null) }
    var selectedCareTip by remember { mutableStateOf<CareTip?>(null) }

    // Categories in search
    val searchTabs = listOf("Tout", "Mon Jardin", "Encyclopédie", "Conseils")

    // Filter results dynamically
    val filteredAnalyses = remember(analyses, searchPrompt, showOnlyFavorites) {
        analyses.filter { plant ->
            val matchesSearch = plant.plantName.contains(searchPrompt, ignoreCase = true) ||
                    plant.scientificName.contains(searchPrompt, ignoreCase = true)
            val matchesFav = !showOnlyFavorites || plant.isFavorite
            matchesSearch && matchesFav
        }
    }

    // Comprehensive multi-source search
    val searchLocalHistory = remember(analyses, searchPrompt) {
        analyses.filter { plant ->
            plant.plantName.contains(searchPrompt, ignoreCase = true) ||
            plant.scientificName.contains(searchPrompt, ignoreCase = true) ||
            plant.family.contains(searchPrompt, ignoreCase = true)
        }
    }

    val searchEncyclopedia = remember(searchPrompt) {
        if (searchPrompt.isBlank()) emptyList() else {
            BotanicalEncyclopedia.plants.filter { plant ->
                plant.name.contains(searchPrompt, ignoreCase = true) ||
                plant.scientificName.contains(searchPrompt, ignoreCase = true) ||
                plant.category.contains(searchPrompt, ignoreCase = true) ||
                plant.description.contains(searchPrompt, ignoreCase = true)
            }
        }
    }

    val searchCareTips = remember(searchPrompt) {
        if (searchPrompt.isBlank()) emptyList() else {
            BotanicalEncyclopedia.careTips.filter { tip ->
                tip.title.contains(searchPrompt, ignoreCase = true) ||
                tip.category.contains(searchPrompt, ignoreCase = true) ||
                tip.summary.contains(searchPrompt, ignoreCase = true) ||
                tip.content.contains(searchPrompt, ignoreCase = true)
            }
        }
    }

    val totalSearchResultsCount = searchLocalHistory.size + searchEncyclopedia.size + searchCareTips.size

    // Dynamic metrics computation
    val averageHealth = remember(analyses) {
        if (analyses.isEmpty()) 0 else analyses.map { it.healthScore }.average().toInt()
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToScan,
                containerColor = BrandGreenVivid,
                contentColor = Color(0xFF04120C),
                shape = Radius.ShapeXl,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                },
                text = {
                    Text(
                        text = "Scanner une plante",
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier
                    .padding(bottom = 72.dp)
                    .testTag("scan_button")
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Mon Jardin",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandGreenPrimary,
                            fontFamily = FontFamily.SansSerif
                        )
                        Text(
                            text = "Prenez soin de vos végétaux.",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Light
                        )
                    }

                    // Header buttons (Premium tag and settings/profile access)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isPremium) {
                            IconButton(
                                onClick = onNavigateToPremium,
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = BrandGreenContainer.copy(alpha = 0.4f),
                                    contentColor = BrandGreenPrimary
                                ),
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .testTag("premium_upgrade_header")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Passez Premium",
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onNavigateToProfile,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                tint = BrandGreenPrimary,
                                contentDescription = "Mon Profil",
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }

            // 2. Search Center Input Text Field
            item {
                OutlinedTextField(
                    value = searchPrompt,
                    onValueChange = { 
                        searchPrompt = it 
                        if (it.isBlank()) {
                            searchTabIndex = 0
                        }
                    },
                    placeholder = { Text("Rechercher plantes, conseils ou maladies...", color = Color.Gray) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search icon", tint = Color.Gray) },
                    trailingIcon = {
                        if (searchPrompt.isNotEmpty()) {
                            IconButton(onClick = { 
                                searchPrompt = "" 
                                searchTabIndex = 0
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = Color.Gray)
                            }
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandGreenPrimary,
                        unfocusedBorderColor = Color.LightGray,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("global_search_input")
                )
            }

            // 3. MODE: Empty search / Standard homepage dashboard
            if (searchPrompt.isBlank()) {
                // Overview/Stats Segment Cards
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Total Count Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFlorist,
                                    contentDescription = "Total Plants analyzed Icon",
                                    tint = BrandGreenPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = analyses.size.toString(),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandGreenPrimary,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Plantes scannées",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }

                        // Average Score Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = "Average Health Icon",
                                    tint = HealthExcellent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (analyses.isEmpty()) "—" else "$averageHealth%",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandGreenPrimary,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Santé Moyenne",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }

                // Dynamic view filter switch
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showOnlyFavorites) "Mes Coups de Cœur ❤️" else "Toutes mes analyses 🌿",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandGreenPrimary
                        )
                        
                        IconButton(
                            onClick = { showOnlyFavorites = !showOnlyFavorites },
                        ) {
                            Icon(
                                imageVector = if (showOnlyFavorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Filtre favoris",
                                tint = if (showOnlyFavorites) Color.Red else Color.Gray
                            )
                        }
                    }
                }

                // Core Scanned items list or beautiful empty state placeholders
                if (filteredAnalyses.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    tint = BrandGreenPrimary.copy(alpha = 0.4f),
                                    contentDescription = "Aucune plante",
                                    modifier = Modifier.size(80.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Votre Jardin est vide",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandGreenPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Appuyez sur le bouton '+' ci-dessous pour lancer votre premier scan par caméra horticole ou recherchez des espèces dans notre dictionnaire intégré en haut.",
                                    color = Color.Gray,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredAnalyses) { plant ->
                        PlantScanCard(
                            plant = plant,
                            onClick = { onNavigateToDetail(plant.id) }
                        )
                    }
                }
            } 
            // ----------------------------------------------------------------
            // MODE: Active Search Center Display
            // ----------------------------------------------------------------
            else {
                // Horizontal category selection pills
                item {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(searchTabs.size) { index ->
                            val isSelected = searchTabIndex == index
                            val label = searchTabs[index]
                            
                            val badgeText = when (index) {
                                0 -> if (totalSearchResultsCount > 0) "($totalSearchResultsCount)" else ""
                                1 -> if (searchLocalHistory.isNotEmpty()) "(${searchLocalHistory.size})" else ""
                                2 -> if (searchEncyclopedia.isNotEmpty()) "(${searchEncyclopedia.size})" else ""
                                3 -> if (searchCareTips.isNotEmpty()) "(${searchCareTips.size})" else ""
                                else -> ""
                            }

                            AssistChip(
                                onClick = { searchTabIndex = index },
                                label = { Text("$label $badgeText", fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (isSelected) BrandGreenPrimary else MaterialTheme.colorScheme.surface,
                                    labelColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) BrandGreenPrimary else Color.LightGray
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("search_tab_$index")
                            )
                        }
                    }
                }

                // Check global zero status
                if (totalSearchResultsCount == 0) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FindInPage,
                                    tint = BrandGreenPrimary.copy(alpha = 0.3f),
                                    contentDescription = "Aucun résultat",
                                    modifier = Modifier.size(80.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Aucun résultat pour \"$searchPrompt\"",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandGreenPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Rassurez-vous ! Notre intelligence artificielle horticole peut répondre à cette question en direct sur l'space d'échange.",
                                    color = Color.Gray,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                
                                Button(
                                    onClick = {
                                        viewModel.sendChatMessage("J'ai fait une recherche pour : « $searchPrompt ». Peux-tu me donner des conseils, caractéristiques et entretien sur ce sujet ?")
                                        onNavigateToChat()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Spa, contentDescription = "Spa icon", tint = Color.White)
                                        Text("Consulter Plantia AI 💬", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // 1. LOCAL HISTORIC PLANT MATCHES
                    if (searchTabIndex == 0 || searchTabIndex == 1) {
                        if (searchLocalHistory.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Dans votre Jardin (${searchLocalHistory.size})",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandGreenPrimary,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            items(searchLocalHistory) { plant ->
                                PlantScanCard(
                                    plant = plant,
                                    onClick = { onNavigateToDetail(plant.id) }
                                )
                            }
                        } else if (searchTabIndex == 1) {
                            item { EmptySearchSubcategory("Aucun scan correspondant") }
                        }
                    }

                    // 2. ENCYCLOPEDIA SPECIES MATCHES
                    if (searchTabIndex == 0 || searchTabIndex == 2) {
                        if (searchEncyclopedia.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Encyclopédie Botanique (${searchEncyclopedia.size})",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandGreenPrimary,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                                )
                            }
                            items(searchEncyclopedia) { plant ->
                                EncyclopediaPlantCard(
                                    plant = plant,
                                    onClick = { selectedEncyclopediaPlant = plant }
                                )
                            }
                        } else if (searchTabIndex == 2) {
                            item { EmptySearchSubcategory("Aucune espèce d'encyclopédie correspondante") }
                        }
                    }

                    // 3. CARE TIPS & ADVICE MATCHES
                    if (searchTabIndex == 0 || searchTabIndex == 3) {
                        if (searchCareTips.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Fiches Guides & Soins (${searchCareTips.size})",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandGreenPrimary,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                                )
                            }
                            items(searchCareTips) { tip ->
                                CareTipSearchCard(
                                    tip = tip,
                                    onClick = { selectedCareTip = tip }
                                )
                            }
                        } else if (searchTabIndex == 3) {
                            item { EmptySearchSubcategory("Aucune fiche de conseil correspondante") }
                        }
                    }
                }
            }
        }
    }

    // ----------------------------------------------------------------
    // DIALOGS & POPUPS FOR SEARCH DETAILS
    // ----------------------------------------------------------------
    
    // Plant Encyclopedia Detailed Dialog
    if (selectedEncyclopediaPlant != null) {
        val plant = selectedEncyclopediaPlant!!
        Dialog(
            onDismissRequest = { selectedEncyclopediaPlant = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(24.dp)),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    // Header close line
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = plant.category,
                            fontSize = 12.sp,
                            color = BrandGreenSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { selectedEncyclopediaPlant = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Title content focus
                        item {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(BrandGreenContainer.copy(alpha = 0.4f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = plant.iconEmoji,
                                        fontSize = 44.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = plant.name,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandGreenPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = plant.scientificName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Specification parameters badge grids
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    DetailLabelRow(Icons.Rounded.Star, "Difficulté :", plant.careLevel)
                                    DetailLabelRow(Icons.Rounded.WaterDrop, "Arrosage :", plant.waterNeeds)
                                    DetailLabelRow(Icons.Rounded.WbSunny, "Lumière :", plant.lightNeeds)
                                    DetailLabelRow(Icons.Rounded.Warning, "Toxicité :", plant.toxicity)
                                }
                            }
                        }

                        // Description
                        item {
                            Column {
                                Text("Aperçu Général", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BrandGreenPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(plant.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), lineHeight = 20.sp)
                            }
                        }

                        // Care instructions list
                        item {
                            Column {
                                Text("Conseils d'Entretien", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BrandGreenPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(plant.careInstructions, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), lineHeight = 20.sp)
                            }
                        }

                        // Diseases problems
                        item {
                            Column {
                                Text("Maladies & Facteurs à risque", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BrandGreenPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(plant.commonProblemsAndDiseases, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), lineHeight = 20.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Dialog Actions Row buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                selectedEncyclopediaPlant = null
                                onNavigateToLoading()
                                // Generate corresponding bitmap based on mapped preset
                                val sampleType = when (plant.careLevel) {
                                    "Très facile", "Facile" -> "healthy"
                                    "Moyen" -> "withered"
                                    else -> "diseased"
                                }
                                val bitmap = SamplePlants.loadPresetBitmap(context, sampleType)
                                viewModel.analyzePlantImage(
                                    bitmap = bitmap,
                                    presetName = plant.name,
                                    presetType = sampleType
                                ) { analysisId ->
                                    onNavigateToDetail(analysisId)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Scan icon", modifier = Modifier.size(16.dp))
                                Text("Simuler diagnostic", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.sendChatMessage("Peux-tu me donner des conseils très détaillés d'entretien professionnel pour un « ${plant.name} » (${plant.scientificName}) ?")
                                selectedEncyclopediaPlant = null
                                onNavigateToChat()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreenSecondary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Spa, contentDescription = "AI icon", modifier = Modifier.size(16.dp))
                                Text("Demander à l'IA", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Care Tip Detailed Dialog
    if (selectedCareTip != null) {
        val tip = selectedCareTip!!
        Dialog(onDismissRequest = { selectedCareTip = null }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(BrandGreenContainer.copy(alpha = 0.4f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(tip.category, fontSize = 11.sp, color = BrandGreenPrimary, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { selectedCareTip = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(tip.iconEmoji, fontSize = 28.sp)
                        Text(
                            text = tip.title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandGreenPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = tip.summary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = tip.content,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        lineHeight = 21.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.sendChatMessage("Sur la fiche conseil « ${tip.title} » contenant '${tip.summary}', peux-tu m'expliquer plus de détails et d'autres astuces liées ?")
                                selectedCareTip = null
                                onNavigateToChat()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreenPrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Spa, contentDescription = "Chat active representation icon", modifier = Modifier.size(16.dp))
                                Text("Approfondir avec l'IA", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailLabelRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = label, tint = BrandGreenPrimary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrandGreenSecondary, modifier = Modifier.width(100.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
    }
}

@Composable
fun EmptySearchSubcategory(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.FindInPage, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(message, fontSize = 13.sp, color = Color.Gray, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun EncyclopediaPlantCard(
    plant: EncyclopediaPlant,
    onClick: () -> Unit
) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("encyclopedia_card_${plant.scientificName}")
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BrandGreenContainer.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Text(plant.iconEmoji, fontSize = 30.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plant.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandGreenPrimary
                )
                Text(
                    text = plant.scientificName,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Light,
                    color = BrandGreenSecondary,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = plant.category,
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            // Specs level
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(BrandGreenContainer.copy(alpha = 0.3f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = plant.careLevel,
                    fontSize = 11.sp,
                    color = BrandGreenPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CareTipSearchCard(
    tip: CareTip,
    onClick: () -> Unit
) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("care_tip_card_${tip.title}")
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BrandGreenContainer.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(tip.iconEmoji, fontSize = 24.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tip.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandGreenPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BrandGreenContainer.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(tip.category, fontSize = 9.sp, color = BrandGreenPrimary, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tip.summary,
                    fontSize = 11.sp,
                    color = Color.Gray,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
fun PlantScanCard(
    plant: PlantAnalysis,
    onClick: () -> Unit
) {
    val dateString = remember(plant.analyzedAt) {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale.FRENCH)
        sdf.format(Date(plant.analyzedAt))
    }

    val healthColor = when {
        plant.healthScore >= 80 -> HealthExcellent
        plant.healthScore >= 60 -> HealthGood
        plant.healthScore >= 40 -> HealthWarning
        else -> HealthCritical
    }

    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("plant_card_${plant.id}")
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Real captured photo when available, otherwise a botanic glyph
            val imageFile = remember(plant.imageUrl) {
                plant.imageUrl?.takeIf { it.isNotBlank() }?.let { java.io.File(it) }
            }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BrandGreenContainer.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                if (imageFile != null && imageFile.exists()) {
                    androidx.compose.foundation.Image(
                        painter = coil.compose.rememberAsyncImagePainter(imageFile),
                        contentDescription = "Photo de ${plant.plantName}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = "Plante scannée",
                        tint = BrandGreenPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plant.plantName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandGreenPrimary
                )
                Text(
                    text = plant.scientificName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Light,
                    color = BrandGreenSecondary,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.EventNote,
                        contentDescription = "Scan date representation icon",
                        tint = Color.Gray,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = dateString,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }

            // Score Gauge Column representation
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(healthColor.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${plant.healthScore}%",
                        color = healthColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (plant.isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favori",
                        tint = Color.Red,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
