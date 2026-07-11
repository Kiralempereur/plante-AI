package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import com.example.ui.theme.*
import com.example.ui.viewmodel.PlantiaViewModel
import kotlinx.coroutines.launch
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.async
import kotlinx.coroutines.joinAll

@Composable
fun ChatScreen(
    viewModel: PlantiaViewModel,
    onNavigateToPremium: () -> Unit
) {
    val messages by viewModel.chatMessages.collectAsState()
    val isChatLoading by viewModel.isChatLoading.collectAsState()
    val isPremium by viewModel.isPremium.collectAsState()
    val lastPlant by viewModel.lastAnalysis.collectAsState()

    var textInput by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()

    // Smooth scroll as dialogue appends
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            lazyListState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            Surface(tonalElevation = 4.dp, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BrandGreenContainer.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Spa, contentDescription = "Plantia Chatbot Icon", tint = BrandGreenPrimary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Assistant Plantia",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isChatLoading) "Plantia réfléchit..." else "En ligne",
                                fontSize = 11.sp,
                                color = if (isChatLoading) BrandGreenPrimary else Color.Gray,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Reset conversation helper
                    IconButton(onClick = { viewModel.clearChat() }) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = "Nettoyer la conversation", tint = Color.Gray)
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // High-Empathy Premium lock banner
            if (!isPremium) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = BrandGreenContainer.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Premium item lock badge", tint = BrandGreenPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Le chat IA est une fonctionnalité Premium. Débloquez-le ainsi que des analyses horticoles illimitées.",
                            fontSize = 12.sp,
                            color = BrandGreenPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = onNavigateToPremium,
                            modifier = Modifier.testTag("chat_premium_unlock")
                        ) {
                            Text("Découvrir", color = BrandGreenPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Superimposed Last Scanned Plant Active Subject
            lastPlant?.let { plant ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!plant.imageUrl.isNullOrBlank()) {
                            val imageFile = remember(plant.imageUrl) { java.io.File(plant.imageUrl!!) }
                            if (imageFile.exists()) {
                                androidx.compose.foundation.Image(
                                    painter = coil.compose.rememberAsyncImagePainter(imageFile),
                                    contentDescription = "Image de la plante",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BrandGreenContainer.copy(alpha = 0.3f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Spa, contentDescription = null, tint = BrandGreenPrimary)
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BrandGreenContainer.copy(alpha = 0.3f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Spa, contentDescription = null, tint = BrandGreenPrimary)
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sujet : ${plant.plantName}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandGreenPrimary
                            )
                            Text(
                                text = plant.scientificName,
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic,
                                color = Color.Gray
                            )
                        }

                        IconButton(
                            onClick = { viewModel.clearLastAnalysisContext() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Retirer le sujet",
                                tint = Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Conversation Log
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.first + "_" + it.second.hashCode() + "_" + messages.indexOf(it) }) { (role, text) ->
                    val isBot = role == "model"
                    
                    val animAlpha = remember { Animatable(0f) }
                    val animSlide = remember { Animatable(24f) }
                    
                    LaunchedEffect(key1 = text) {
                        joinAll(
                            async { animAlpha.animateTo(1f, animationSpec = tween(400, easing = FastOutSlowInEasing)) },
                            async { animSlide.animateTo(0f, animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)) }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = animAlpha.value
                                translationY = animSlide.value
                            },
                        contentAlignment = if (isBot) Alignment.CenterStart else Alignment.CenterEnd
                    ) {
                        Surface(
                            color = if (isBot) MaterialTheme.colorScheme.surface else BrandGreenVivid,
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isBot) 4.dp else 18.dp,
                                bottomEnd = if (isBot) 18.dp else 4.dp
                            ),
                            tonalElevation = if (isBot) 2.dp else 0.dp,
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Text(
                                text = formatChatText(text),
                                color = if (isBot) MaterialTheme.colorScheme.onSurface else Color(0xFF04120C),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(12.dp),
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                if (isChatLoading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            JumpingDotsLoader()
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Plantia rédige ses recommandations...", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Input Text Panel docked at the bottom of the column screen
            Surface(tonalElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("Posez votre question horticole...", color = Color.Gray, fontSize = 14.sp) },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandGreenPrimary,
                            unfocusedBorderColor = Color.LightGray,
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        ),
                        singleLine = false,
                        maxLines = 4,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_text_input")
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    IconButton(
                        onClick = {
                            if (textInput.isNotBlank()) {
                                viewModel.sendChatMessage(textInput)
                                textInput = ""
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = BrandGreenVivid,
                            contentColor = Color(0xFF04120C)
                        ),
                        enabled = textInput.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .testTag("chat_send_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Envoyer le message", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun JumpingDotsLoader() {
    val infiniteTransition = rememberInfiniteTransition(label = "jumping")
    val delayOffset1 = 0
    val delayOffset2 = 150
    val delayOffset3 = 300

    @Composable
    fun animatedOffset(delay: Int): Float {
        val animationValue by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 1200
                    0f at delay using FastOutSlowInEasing
                    -12f at delay + 300 using FastOutSlowInEasing
                    0f at delay + 600 using FastOutSlowInEasing
                    0f at 1200
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "offset_$delay"
        )
        return animationValue
    }

    val offset1 = animatedOffset(delayOffset1)
    val offset2 = animatedOffset(delayOffset2)
    val offset3 = animatedOffset(delayOffset3)

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
    ) {
        val dotColor = BrandGreenPrimary
        Box(modifier = Modifier.size(8.dp).graphicsLayer { translationY = offset1 }.clip(CircleShape).background(dotColor))
        Box(modifier = Modifier.size(8.dp).graphicsLayer { translationY = offset2 }.clip(CircleShape).background(dotColor))
        Box(modifier = Modifier.size(8.dp).graphicsLayer { translationY = offset3 }.clip(CircleShape).background(dotColor))
    }
}

fun formatChatText(text: String): AnnotatedString {
    return buildAnnotatedString {
        val lines = text.trim().split("\n")
        lines.forEachIndexed { lineIndex, line ->
            var cleanLine = line.trim()
            
            val isBullet = cleanLine.startsWith("* ") || cleanLine.startsWith("- ")
            if (isBullet) {
                append("•  ")
                cleanLine = cleanLine.substring(2).trim()
            } else if (cleanLine.startsWith("*") && cleanLine.endsWith("*") && cleanLine.length > 2 && !cleanLine.startsWith("**")) {
                cleanLine = cleanLine.substring(1, cleanLine.length - 1).trim()
            }

            var i = 0
            while (i < cleanLine.length) {
                if (cleanLine.startsWith("**", i)) {
                    val endBold = cleanLine.indexOf("**", i + 2)
                    if (endBold != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        val boldText = cleanLine.substring(i + 2, endBold)
                        appendWithEmojiStyling(boldText)
                        pop()
                        i = endBold + 2
                    } else {
                        appendWithEmojiStyling(cleanLine[i].toString())
                        i++
                    }
                } else if (cleanLine.startsWith("*", i)) {
                    val endItalic = cleanLine.indexOf("*", i + 1)
                    if (endItalic != -1) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        val italicText = cleanLine.substring(i + 1, endItalic)
                        appendWithEmojiStyling(italicText)
                        pop()
                        i = endItalic + 1
                    } else {
                        appendWithEmojiStyling(cleanLine[i].toString())
                        i++
                    }
                } else {
                    val codePoint = cleanLine.codePointAt(i)
                    val charCount = Character.charCount(codePoint)
                    if (isEmoji(codePoint)) {
                        pushStyle(SpanStyle(fontSize = 18.sp))
                        append(cleanLine.substring(i, i + charCount))
                        pop()
                    } else {
                        append(cleanLine.substring(i, i + charCount))
                    }
                    i += charCount
                }
            }
            if (lineIndex < lines.size - 1) {
                append("\n")
            }
        }
    }
}

private fun AnnotatedString.Builder.appendWithEmojiStyling(text: String) {
    var j = 0
    while (j < text.length) {
        val cp = text.codePointAt(j)
        val count = Character.charCount(cp)
        if (isEmoji(cp)) {
            pushStyle(SpanStyle(fontSize = 18.sp))
            append(text.substring(j, j + count))
            pop()
        } else {
            append(text.substring(j, j + count))
        }
        j += count
    }
}

private fun isEmoji(codePoint: Int): Boolean {
    return (codePoint in 0x1F600..0x1F64F) || // Emoticons
           (codePoint in 0x1F300..0x1F5FF) || // Misc Symbols and Pictographs
           (codePoint in 0x1F680..0x1F6FF) || // Transport and Map
           (codePoint in 0x2600..0x27BF)   || // Misc Symbols, Dingbats
           (codePoint in 0x1F900..0x1F9FF) || // Supplemental Symbols
           (codePoint in 0x1F1E6..0x1F1FF) || // Flags
           (codePoint in 0x1FA70..0x1FAFF)    // Symbols Extended-A
}
