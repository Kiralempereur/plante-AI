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
    surfaceVariant = Color(0xFF26332D),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFFF1F4F1),
    onSurface = Color(0xFFF1F4F1),
    onSurfaceVariant = Color(0xFFD5E0D9),
    primaryContainer = Color(0xFF174D35),
    onPrimaryContainer = Color(0xFFD8FFE8),
    outline = Color(0xFF8A9B91),
    outlineVariant = Color(0xFF425149),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = BrandGreenPrimary,
    secondary = BrandGreenSecondary,
    tertiary = BrandGreenTertiary,
    background = BrandLightBg,
    surface = BrandLightSurface,
    surfaceVariant = Color(0xFFE6F0E9),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF172019),
    onSurface = Color(0xFF172019),
    onSurfaceVariant = Color(0xFF3E4A42),
    primaryContainer = BrandGreenContainer,
    onPrimaryContainer = Color(0xFF002112),
    outline = Color(0xFF6E7B72),
    outlineVariant = Color(0xFFBDC9C0),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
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
