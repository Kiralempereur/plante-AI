package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = BrandGreenPrimary,
    secondary = BrandGreenSecondary,
    tertiary = BrandGreenTertiary,
    background = BrandDarkBg,
    surface = BrandDarkSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFFE2E3DF),
    onSurface = Color(0xFFE2E3DF),
    surfaceVariant = Color(0xFF1B2A20),
    onSurfaceVariant = Color(0xFFC3CCC5),
    outline = Color(0xFF849188),
    primaryContainer = BrandGreenPrimary.copy(alpha = 0.3f),
    onPrimaryContainer = Color.White
  )

private val LightColorScheme =
  lightColorScheme(
    primary = BrandGreenPrimary,
    secondary = BrandGreenSecondary,
    tertiary = BrandGreenTertiary,
    background = BrandLightBg,
    surface = BrandLightSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF191C1A),
    onSurface = Color(0xFF191C1A),
    primaryContainer = BrandGreenContainer,
    onPrimaryContainer = BrandGreenPrimary
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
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

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
