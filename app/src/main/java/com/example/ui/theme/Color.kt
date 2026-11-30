package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// "Organic Biophilic" palette: deep leaf green, sage, and a warm amber accent.
// Tonal roles follow Material 3 so every surface/text pair meets WCAG AA in both
// themes. Screens should prefer MaterialTheme.colorScheme.* over these raw values.

// ---- Light scheme ----
val LeafPrimary = Color(0xFF1E6B45)
val LeafOnPrimary = Color(0xFFFFFFFF)
val LeafPrimaryContainer = Color(0xFFBDEFCB)
val LeafOnPrimaryContainer = Color(0xFF00210F)
val SageSecondary = Color(0xFF4E6354)
val SageSecondaryContainer = Color(0xFFD0E8D5)
val SageOnSecondaryContainer = Color(0xFF0B1F13)
val AmberTertiary = Color(0xFF8F5410)
val AmberTertiaryContainer = Color(0xFFFFDCBC)
val AmberOnTertiaryContainer = Color(0xFF2E1500)
val LightBackground = Color(0xFFF6FBF4)
val LightOnSurface = Color(0xFF171D19)
val LightSurfaceVariant = Color(0xFFDCE5DB)
val LightOnSurfaceVariant = Color(0xFF414942)
val LightOutline = Color(0xFF717971)
val LightOutlineVariant = Color(0xFFC0C9BF)

// ---- Dark scheme ----
val LeafPrimaryDark = Color(0xFF9FD5AF)
val LeafOnPrimaryDark = Color(0xFF00391E)
val LeafPrimaryContainerDark = Color(0xFF07522F)
val SageSecondaryDark = Color(0xFFB4CCBA)
val SageSecondaryContainerDark = Color(0xFF374B3D)
val AmberTertiaryDark = Color(0xFFFFB870)
val AmberTertiaryContainerDark = Color(0xFF6E3D00)
val DarkBackground = Color(0xFF0F1511)
val DarkOnSurface = Color(0xFFDEE4DD)
val DarkOnSurfaceVariant = Color(0xFFC0C9BF)
val DarkOutline = Color(0xFF8A938A)

// ---- Legacy brand names, kept so existing screens compile; mapped onto the new palette.
val BotanicalGreen80 = LeafPrimary
val MintyGreenGrey80 = SageSecondaryContainer
val SoftTeal80 = Color(0xFF1D6B5A)
val BotanicalGreen40 = Color(0xFF114224)
val MintyGreenGrey40 = Color(0xFF2E3B33)
val SoftTeal40 = Color(0xFF113E34)

val BrandGreenPrimary = LeafPrimary
val BrandGreenContainer = LeafPrimaryContainer
val BrandGreenSecondary = SageSecondary
val BrandGreenTertiary = Color(0xFF1D5D4E)
val BrandDarkBg = DarkBackground
val BrandDarkSurface = Color(0xFF171D19)
val BrandLightBg = LightBackground
val BrandLightSurface = Color(0xFFFFFFFF)

// Diagnostic semantic colours (always paired with a text label in the UI).
val HealthExcellent = Color(0xFF2E7D32)
val HealthGood = Color(0xFF558B2F)
val HealthWarning = Color(0xFFB26A00)
val HealthCritical = Color(0xFFBA1A1A)
val HealthUnknown = Color(0xFF546E7A)

// Accents used sparingly for hero surfaces and highlights.
val BrandGreenVivid = Color(0xFF2FAF78)
val BrandGreenNeon = Color(0xFF4FC98F)
val BrandLime = Color(0xFFC5E86C)
val BrandGold = Color(0xFFF2A516)
val BrandSky = Color(0xFF3B8ED6)
val GlassStroke = Color(0x1AFFFFFF)
val GlassFill = Color(0x14FFFFFF)
