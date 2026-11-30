package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.example.data.model.PlantAnalysis
import com.example.ui.components.CareGuideSection
import com.example.ui.components.lightLevel
import com.example.ui.components.waterLevel
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class CareGuideScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  private val monstera = PlantAnalysis(
    id = "demo-monstera",
    plantName = "Monstera deliciosa",
    scientificName = "Monstera deliciosa",
    family = "Araceae",
    confidence = 92.0,
    healthScore = 84,
    healthStatus = "good",
    origin = "Amérique centrale",
    habitat = "Forêt tropicale humide",
    waterNeeds = "moderate",
    lightNeeds = "bright_indirect",
    growthRate = "fast",
    toxicity = "moderate",
    toxicityDetails = "Toxique pour les animaux domestiques.",
    commonDiseasesString = "",
    problemsJson = "[]",
    recommendationsJson = "[]",
    careWatering = "Une fois par semaine au printemps et en été, quand les 2 premiers centimètres de terre sont secs.",
    careFertilizing = "Engrais pour plantes vertes toutes les 2 semaines de mars à septembre.",
    careRepotting = "Tous les 2 ans au printemps, dans un pot un peu plus large.",
    carePruning = "Retirer les feuilles abîmées à la base avec un outil propre.",
    description = "",
    funFact = ""
  )

  private fun capture(dark: Boolean, path: String) {
    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = dark) {
        Box(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) {
          CareGuideSection(plant = monstera)
        }
      }
    }
    composeTestRule.mainClock.advanceTimeBy(700)
    composeTestRule.onRoot().captureRoboImage(filePath = path)
  }

  @Test
  fun careGuide_light() = capture(dark = false, path = "src/test/screenshots/care_guide_light.png")

  @Test
  fun careGuide_dark() = capture(dark = true, path = "src/test/screenshots/care_guide_dark.png")

  @Test
  fun levels_are_read_from_codes_and_french_text() {
    assertEquals(2, waterLevel("moderate"))
    assertEquals(3, waterLevel("high"))
    assertEquals(4, waterLevel("very_high"))
    assertEquals(1, waterLevel("Faible, laisser sécher"))
    assertEquals(3, lightLevel("bright_indirect"))
    assertEquals(4, lightLevel("direct"))
    assertEquals(4, lightLevel("Plein soleil (6 h minimum)"))
    assertEquals(1, lightLevel("low"))
  }
}
