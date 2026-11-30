package com.example.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import com.example.R

data class SamplePlantPreset(
    val name: String,
    val description: String,
    val iconEmoji: String,
    val imageType: String // "healthy", "diseased", "withered"
)

object SamplePlants {

    /** Real bundled photo used for each botanical sample preset. */
    fun imageResForType(type: String): Int = when (type) {
        "healthy" -> R.drawable.sample_monstera
        "withered" -> R.drawable.sample_ficus
        "diseased" -> R.drawable.sample_basil
        else -> R.drawable.sample_generic
    }

    /** Presets whose bundled drawable actually shows the matching plant. */
    private val VERIFIED_PHOTO_TYPES = setOf("healthy")

    /**
     * Loads the real bundled photo for a preset so the analysis card shows an
     * actual plant instead of a drawn glyph. Falls back to the synthetic drawing
     * if decoding ever fails, or for preset types whose bundled JPG does not
     * actually depict the plant (sample_ficus.jpg and sample_basil.jpg are
     * mismatched stock photos — a hand holding a phone and a watering can —
     * which made the AI diagnose the wrong subject with a low confidence score).
     */
    fun loadPresetBitmap(context: Context, type: String): Bitmap {
        if (type !in VERIFIED_PHOTO_TYPES) return generatePlantBitmap(type)
        return try {
            BitmapFactory.decodeResource(context.resources, imageResForType(type))
                ?: generatePlantBitmap(type)
        } catch (e: Exception) {
            generatePlantBitmap(type)
        }
    }

    val presets = listOf(
        SamplePlantPreset(
            name = "Monstera Adansonii (Sain)",
            description = "Une magnifique plante verte d'intérieur résistant à la plupart des environnements.",
            iconEmoji = "🌿",
            imageType = "healthy"
        ),
        SamplePlantPreset(
            name = "Ficus Lyrata (Taches Sèches)",
            description = "Présente des signes d'épuisement ou de déshydratation sur les bordures.",
            iconEmoji = "🍂",
            imageType = "withered"
        ),
        SamplePlantPreset(
            name = "Basilic Officinal (Pathogène)",
            description = "Feuillage aromatique touché par des tâches jaunes de mildiou ou de carence.",
            iconEmoji = "🌱",
            imageType = "diseased"
        )
    )

    fun generatePlantBitmap(type: String): Bitmap {
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = true }

        // Background - Soft botanical cream
        canvas.drawARGB(255, 245, 248, 245)

        when (type) {
            "healthy" -> {
                // Main stem
                paint.color = 0xFF145228.toInt()
                paint.strokeWidth = 8f
                canvas.drawLine(256f, 512f, 256f, 150f, paint)

                // Large green heart-shaped Monstera leaf
                paint.color = 0xFF1B6B3A.toInt()
                paint.style = Paint.Style.FILL
                val path = android.graphics.Path().apply {
                    moveTo(256f, 120f)
                    cubicTo(100f, 120f, 120f, 380f, 256f, 460f)
                    cubicTo(392f, 380f, 412f, 120f, 256f, 120f)
                    close()
                }
                canvas.drawPath(path, paint)

                // Draw some slits/cutouts in the leaf (Monstera style)
                paint.color = 0xFFF5F8F5.toInt() // background color to simulate holes
                canvas.drawOval(180f, 220f, 210f, 280f, paint)
                canvas.drawOval(300f, 220f, 330f, 280f, paint)
                canvas.drawOval(190f, 320f, 220f, 360f, paint)
                canvas.drawOval(290f, 320f, 320f, 360f, paint)
            }
            "withered" -> {
                // Secondary stem
                paint.color = 0xFF795548.toInt()
                paint.strokeWidth = 8f
                canvas.drawLine(256f, 512f, 256f, 150f, paint)

                // Large yellowing/brown withered leaf
                paint.color = 0xFF967332.toInt()
                paint.style = Paint.Style.FILL
                val path = android.graphics.Path().apply {
                    moveTo(256f, 120f)
                    cubicTo(120f, 150f, 140f, 400f, 256f, 480f)
                    cubicTo(372f, 400f, 392f, 150f, 256f, 120f)
                    close()
                }
                canvas.drawPath(path, paint)

                // Withered dark-brown borders
                paint.color = 0xFF5D4037.toInt()
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 14f
                val borderPath = android.graphics.Path().apply {
                    moveTo(256f, 120f)
                    cubicTo(120f, 150f, 140f, 400f, 256f, 480f)
                    cubicTo(372f, 400f, 392f, 150f, 256f, 120f)
                }
                canvas.drawPath(borderPath, paint)
            }
            "diseased" -> {
                // Stem
                paint.color = 0xFF1B5E20.toInt()
                paint.strokeWidth = 8f
                canvas.drawLine(256f, 512f, 256f, 150f, paint)

                // Pale Green leaf with yellow/orange spots
                paint.color = 0xFF66BB6A.toInt()
                paint.style = Paint.Style.FILL
                val path = android.graphics.Path().apply {
                    moveTo(256f, 100f)
                    cubicTo(130f, 130f, 150f, 390f, 256f, 460f)
                    cubicTo(362f, 390f, 382f, 130f, 256f, 100f)
                    close()
                }
                canvas.drawPath(path, paint)

                // Yellow spots for pathology simulation
                paint.style = Paint.Style.FILL
                paint.color = 0xFFFFD54F.toInt() // orange yellow
                canvas.drawCircle(210f, 220f, 22f, paint)
                canvas.drawCircle(300f, 250f, 18f, paint)
                canvas.drawCircle(220f, 310f, 25f, paint)
                canvas.drawCircle(280f, 180f, 15f, paint)

                paint.color = 0xFFE65100.toInt() // rust spots centers
                canvas.drawCircle(210f, 220f, 8f, paint)
                canvas.drawCircle(220f, 310f, 10f, paint)
            }
        }

        return bitmap
    }
}
