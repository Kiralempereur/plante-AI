package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Plantia 2026 surface geometry.
 *
 * The scale deliberately keeps compact controls restrained while giving cards,
 * sheets and immersive surfaces a softer botanical silhouette. Keeping these
 * values centralized avoids one-off radii drifting between screens.
 */
object Radius {
  val sm = 10.dp
  val md = 14.dp
  val lg = 20.dp
  val xl = 28.dp
  val xxl = 36.dp
  val pill = 999.dp

  val ShapeSm = RoundedCornerShape(sm)
  val ShapeMd = RoundedCornerShape(md)
  val ShapeLg = RoundedCornerShape(lg)
  val ShapeXl = RoundedCornerShape(xl)
  val ShapeXxl = RoundedCornerShape(xxl)
  val ShapePill = RoundedCornerShape(pill)
}
