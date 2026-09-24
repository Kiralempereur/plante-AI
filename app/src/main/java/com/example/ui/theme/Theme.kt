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

private val DarkColorScheme = darkColorScheme(
  primary = BrandGreenVivid,
  secondary = BrandGreenSecondary,
  tertiary = BrandGreenTertiary,
  background = BrandDarkBg,
  surface = BrandDarkSurface,
  surfaceVariant = Color(0xFF1D2C22),
  surfaceContainerLow = Color(0xFF0D1811),
  surfaceContainer = BrandDarkSurface,
  surfaceContainerHigh = Color(0xFF1B2B20),
  surfaceContainerHighest = Color(0xFF24362A),
  onPrimary = Color(0xFF03150D),
  onSecondary = Color.White,
  onTertiary = Color.White,
  onBackground = Color(0xFFE5F0E8),
  onSurface = Color(0xFFE5F0E8),
  onSurfaceVariant = Color(0xFFBAC9BE),
  outline = Color(0xFF84968A),
  outlineVariant = Color(0xFF3D5043),
  primaryContainer = Color(0xFF123C29),
  onPrimaryContainer = Color(0xFFB9F6D2),
  error = Color(0xFFFFB4AB),
  errorContainer = Color(0xFF6A1B16),
  onError = Color(0xFF690005),
  onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColorScheme = lightColorScheme(
  primary = BrandGreenPrimary,
  secondary = BrandGreenSecondary,
  tertiary = BrandGreenTertiary,
  background = BrandLightBg,
  surface = BrandLightSurface,
  surfaceVariant = Color(0xFFE1ECE4),
  surfaceContainerLow = Color(0xFFF0F7F2),
  surfaceContainer = Color(0xFFEAF3EC),
  surfaceContainerHigh = Color(0xFFE2ECE5),
  surfaceContainerHighest = Color(0xFFDAE6DD),
  onPrimary = Color.White,
  onSecondary = Color.White,
  onTertiary = Color.White,
  onBackground = Color(0xFF172019),
  onSurface = Color(0xFF172019),
  onSurfaceVariant = Color(0xFF405147),
  outline = Color(0xFF687A6F),
  outlineVariant = Color(0xFFC0CEC4),
  primaryContainer = BrandGreenContainer,
  onPrimaryContainer = Color(0xFF062F1A),
  error = Color(0xFFBA1A1A),
  errorContainer = Color(0xFFFFDAD6),
  onError = Color.White,
  onErrorContainer = Color(0xFF410002)
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }
  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
