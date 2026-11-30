package com.example.ui.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.example.data.model.PlantAnalysis
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object PdfExporter {
    fun exportToPdf(context: Context, plant: PlantAnalysis) {
        val pdfDocument = PdfDocument()
        
        // Define page size (A4 size: 595 x 842 points)
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        
        val canvas: Canvas = page.canvas
        val paint = Paint()
        
        // Background color
        paint.color = Color.WHITE
        canvas.drawRect(0f, 0f, 595f, 842f, paint)
        
        // Margins
        val marginX = 40f
        var currentY = 50f
        
        // Draw primary header
        paint.color = Color.parseColor("#1B6B3A") // BrandGreenPrimary
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Plante Rapport d'Analyse", marginX, currentY, paint)
        currentY += 30f
        
        // Draw subtitle
        paint.color = Color.DKGRAY
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        canvas.drawText("Généré par PlantiaAI - Diagnostic Intelligent Botanique", marginX, currentY, paint)
        currentY += 25f
        
        // Separator line
        paint.color = Color.LTGRAY
        paint.strokeWidth = 2f
        canvas.drawLine(marginX, currentY, 555f, currentY, paint)
        currentY += 30f
        
        // Plant Name
        paint.color = Color.parseColor("#1B6B3A")
        paint.textSize = 18f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(plant.plantName, marginX, currentY, paint)
        currentY += 20f
        
        // Scientific Name
        paint.color = Color.parseColor("#3D6B4F")
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
        canvas.drawText(plant.scientificName + " (${plant.family})", marginX, currentY, paint)
        currentY += 30f
        
        // Health overview block
        paint.color = Color.parseColor("#F3FAF5") // light green bg
        canvas.drawRect(marginX, currentY - 5f, 555f, currentY + 45f, paint)
        
        paint.color = Color.parseColor("#1B6B3A")
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(
            if (plant.healthAssessed) "Bilan de Santé : ${plant.healthStatus.uppercase()} (Score: ${plant.healthScore}%)"
            else "Bilan de Santé : non évalué (fiche sans diagnostic photo)",
            marginX + 15f, currentY + 15f, paint
        )
        
        paint.color = Color.BLACK
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 10f
        val cleanDesc = plant.description.take(190) + if (plant.description.length > 190) "..." else ""
        canvas.drawText(cleanDesc, marginX + 15f, currentY + 32f, paint)
        currentY += 65f
        
        // Care sheet details (2 Columns)
        paint.color = Color.parseColor("#1B6B3A")
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Fiche de Soins pour l'Entretien", marginX, currentY, paint)
        currentY += 20f
        
        paint.color = Color.BLACK
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        
        val cares = listOf(
            "Besoin en Eau" to plant.waterNeeds,
            "Besoin en Lumière" to plant.lightNeeds,
            "Rythme de Croissance" to plant.growthRate,
            "Toxicité" to plant.toxicity
        )
        
        for ((label, valText) in cares) {
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("$label : ", marginX + 10f, currentY, paint)
            
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val valTruncated = if (valText.length > 50) valText.take(47) + "..." else valText
            canvas.drawText(valTruncated, marginX + 130f, currentY, paint)
            currentY += 16f
        }
        currentY += 15f
        
        // Complete detailed instructions (Watering, Repotting, etc.)
        paint.color = Color.parseColor("#1B6B3A")
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Détails d'Entretien Précis", marginX, currentY, paint)
        currentY += 20f
        
        paint.color = Color.BLACK
        paint.textSize = 9.5f
        
        val detailedCares = listOf(
            "Arrosage" to plant.careWatering,
            "Fertilisation" to plant.careFertilizing,
            "Rempotage" to plant.careRepotting,
            "Taille" to plant.carePruning
        )
        
        for ((title, text) in detailedCares) {
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("• $title :", marginX + 10f, currentY, paint)
            currentY += 13f
            
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val limit = 85
            var start = 0
            while (start < text.length) {
                val end = (start + limit).coerceAtMost(text.length)
                val line = text.substring(start, end)
                canvas.drawText(line, marginX + 22f, currentY, paint)
                currentY += 12f
                start = end
            }
            currentY += 6f
        }
        currentY += 10f
        
        // Fun Fact
        paint.color = Color.parseColor("#1B6B3A")
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Le saviez-vous ?", marginX, currentY, paint)
        currentY += 20f
        
        paint.color = Color.DKGRAY
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        paint.textSize = 10f
        val factLimit = 85
        var factStart = 0
        while (factStart < plant.funFact.length) {
            val end = (factStart + factLimit).coerceAtMost(plant.funFact.length)
            val line = plant.funFact.substring(factStart, end)
            canvas.drawText(line, marginX + 10f, currentY, paint)
            currentY += 13f
            factStart = end
        }
        
        // Draw Footer
        paint.color = Color.LTGRAY
        canvas.drawLine(marginX, 800f, 555f, 800f, paint)
        paint.color = Color.GRAY
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 8f
        canvas.drawText("Rapport généré le ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.FRANCE).format(java.util.Date())} par l'application PlantiaAI.", marginX, 815f, paint)
        
        pdfDocument.finishPage(page)
        
        // Write the PDF file to external storage or MediaStore.
        // Sanitize the plant name before using it as a filename: keep only
        // safe characters so a crafted name (e.g. containing "../") cannot
        // escape the Downloads directory on pre-Q devices.
        val safeName = plant.plantName
            .replace(" ", "_")
            .replace(Regex("[^A-Za-z0-9_-]"), "")
            .take(60)
            .ifBlank { "plante" }
        val filename = "${safeName}_rapport.pdf"
        var outStream: OutputStream? = null
        var savedUri: Uri? = null

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }

                savedUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (savedUri != null) {
                    outStream = resolver.openOutputStream(savedUri)
                }
            } else {
                val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadDir.exists()) downloadDir.mkdirs()
                val file = File(downloadDir, filename)
                outStream = FileOutputStream(file)
            }

            if (outStream != null) {
                pdfDocument.writeTo(outStream)
                Toast.makeText(context, "Rapport PDF enregistré dans vos Téléchargements.", Toast.LENGTH_LONG).show()
                // Offer to open or share the freshly saved report (Android 10+),
                // where we hold a ready-to-use content Uri with no FileProvider setup.
                savedUri?.let { uri ->
                    try {
                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/pdf")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(
                            Intent.createChooser(openIntent, "Ouvrir le rapport")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                        // A missing PDF viewer is not fatal — the file is already saved.
                    }
                }
            } else {
                Toast.makeText(context, "Échec de l'exportation PDF : impossible d'ouvrir le document.", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Erreur lors de l'export PDF : ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        } finally {
            try {
                outStream?.close()
            } catch (e: Exception) {}
            pdfDocument.close()
        }
    }
}
