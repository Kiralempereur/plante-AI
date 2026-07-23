package com.example.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lightweight window-size classifier for responsive layouts.
 * No dependency on androidx.compose.material3.windowsizeclass — we only need
 * the width bucket for our own breakpoints on this project.
 *
 * Standard Material breakpoints:
 *   Compact  : < 600 dp  (phone portrait)
 *   Medium   : 600 - 840 (phone landscape, small tablet, foldable open)
 *   Expanded : >= 840    (tablet landscape, large foldable, desktop)
 */
enum class WindowWidthSize { Compact, Medium, Expanded }

fun classifyWidth(maxWidth: Dp): WindowWidthSize = when {
  maxWidth < 600.dp -> WindowWidthSize.Compact
  maxWidth < 840.dp -> WindowWidthSize.Medium
  else -> WindowWidthSize.Expanded
}
