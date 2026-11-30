package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
  primary = LeafPrimary,
  onPrimary = LeafOnPrimary,
  primaryContainer = LeafPrimaryContainer,
  onPrimaryContainer = LeafOnPrimaryContainer,
  secondary = SageSecondary,
  onSecondary = Color.White,
  secondaryContainer = SageSecondaryContainer,
  onSecondaryContainer = SageOnSecondaryContainer,
  tertiary = AmberTertiary,
  onTertiary = Color.White,
  tertiaryContainer = AmberTertiaryContainer,
  onTertiaryContainer = AmberOnTertiaryContainer,
  background = LightBackground,
  onBackground = LightOnSurface,
  surface = LightBackground,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFF0F5EE),
  surfaceContainer = Color(0xFFEAEFE8),
  surfaceContainerHigh = Color(0xFFE5EAE3),
  surfaceContainerHighest = Color(0xFFDFE4DD),
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
  error = Color(0xFFBA1A1A),
  onError = Color.White,
  errorContainer = Color(0xFFFFDAD6),
  onErrorContainer = Color(0xFF410002),
)

private val DarkColorScheme = darkColorScheme(
  primary = LeafPrimaryDark,
  onPrimary = LeafOnPrimaryDark,
  primaryContainer = LeafPrimaryContainerDark,
  onPrimaryContainer = LeafPrimaryContainer,
  secondary = SageSecondaryDark,
  onSecondary = Color(0xFF203527),
  secondaryContainer = SageSecondaryContainerDark,
  onSecondaryContainer = SageSecondaryContainer,
  tertiary = AmberTertiaryDark,
  onTertiary = Color(0xFF4A2500),
  tertiaryContainer = AmberTertiaryContainerDark,
  onTertiaryContainer = AmberTertiaryContainer,
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkBackground,
  onSurface = DarkOnSurface,
  surfaceVariant = LightOnSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  surfaceContainerLowest = Color(0xFF0A0F0C),
  surfaceContainerLow = Color(0xFF171D19),
  surfaceContainer = Color(0xFF1B211D),
  surfaceContainerHigh = Color(0xFF252B27),
  surfaceContainerHighest = Color(0xFF303631),
  outline = DarkOutline,
  outlineVariant = LightOnSurfaceVariant,
  error = Color(0xFFFFB4AB),
  onError = Color(0xFF690005),
  errorContainer = Color(0xFF93000A),
  onErrorContainer = Color(0xFFFFDAD6),
)

/** Soft, organic corner scale shared by cards, sheets and chips. */
private val PlantiaShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic colour stays off: the botanical palette is part of the brand.
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, shapes = PlantiaShapes, content = content)
}
