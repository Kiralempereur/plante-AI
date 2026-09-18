package com.example

import com.example.ui.util.BotanicalEncyclopedia
import com.example.ui.util.SamplePlants
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Suite de tests unitaires et audit de la base de connaissances botaniques locale de l'application Plantia AI.
 *
 * Some integrity checks exercise SamplePlants, which creates Android Bitmap/Canvas objects.
 * Running this suite with Robolectric gives those tests a real Android-compatible JVM runtime
 * instead of relying on the non-functional android.jar stubs used by plain local unit tests.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testEncyclopediaIntegrity() {
    val plants = BotanicalEncyclopedia.plants
    assertNotNull("L'encyclopédie botanique locale ne doit pas être nulle", plants)
    assertTrue("L'encyclopédie doit contenir au moins 3 plantes par défaut", plants.size >= 3)

    for (plant in plants) {
      assertFalse("Chaque plante doit avoir un nom valide", plant.name.isBlank())
      assertFalse("La nomenclature scientifique de la plante doit être renseignée", plant.scientificName.isBlank())
      assertFalse("Une catégorie horticole doit être spécifiée", plant.category.isBlank())
      assertFalse("L'icône emoji de la plante ne doit pas être vide", plant.iconEmoji.isBlank())
      assertFalse("La description botanique de la plante ne doit pas être vide", plant.description.isBlank())
      assertFalse("La fiche conseil d'entretien de la plante ne doit pas être vide", plant.careInstructions.isBlank())
    }
  }

  @Test
  fun testCareTipsIntegrity() {
    val tips = BotanicalEncyclopedia.careTips
    assertNotNull("La base de données de guides d'entretien ne doit pas être nulle", tips)
    assertTrue("La liste de conseils horticoles doit inclure des articles par défaut", tips.isNotEmpty())

    for (tip in tips) {
      assertFalse("Chaque guide d'entretien doit porter un titre clair", tip.title.isBlank())
      assertFalse("Chaque guide doit être affecté à une catégorie", tip.category.isBlank())
      assertFalse("Le résumé de l'article ne doit pas être vide", tip.summary.isBlank())
      assertFalse("Le contenu détaillé du guide ne doit pas être vide", tip.content.isBlank())
      assertFalse("Le guide d'entretien doit contenir une icône ou un emoji représentatif", tip.iconEmoji.isBlank())
    }
  }

  @Test
  fun testPresetPlantsSimulation() {
    val sampleTypes = listOf("healthy", "withered", "diseased")
    for (type in sampleTypes) {
      val simulatedBitmap = SamplePlants.generatePlantBitmap(type)
      assertNotNull("Le générateur d'images doit créer valablement un bitmap pour le statut: $type", simulatedBitmap)
      assertTrue("Le bitmap horticole généré doit avoir des dimensions minimales", simulatedBitmap.width > 0 && simulatedBitmap.height > 0)
    }
  }
}
