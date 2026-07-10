package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GeminiAnalysisResponse(
    val plant_name: String = "Inconnu",
    val scientific_name: String = "Inconnu",
    val family: String = "Inconnu",
    val confidence: Double = 0.0,
    val health_score: Int = 100,
    val health_status: String = "excellent",
    val origin: String = "Non spécifiée",
    val habitat: String = "Non spécifié",
    val water_needs: String = "moderate",
    val light_needs: String = "indirect",
    val growth_rate: String = "moderate",
    val toxicity: String = "none",
    val toxicity_details: String = "Aucune toxicité identifiée",
    val common_diseases: List<String> = emptyList(),
    val detected_problems: List<GeminiDetectedProblem> = emptyList(),
    val recommendations: List<GeminiRecommendation> = emptyList(),
    val care_instructions: GeminiCareInstructions? = null,
    val description: String = "",
    val fun_fact: String = "",
    val error: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiDetectedProblem(
    val type: String,
    val severity: String,
    val description: String
)

@JsonClass(generateAdapter = true)
data class GeminiRecommendation(
    val priority: String,
    val action: String,
    val timing: String
)

@JsonClass(generateAdapter = true)
data class GeminiCareInstructions(
    val watering_frequency: String = "Selon les besoins du sol",
    val fertilizing: String = "Période de croissance",
    val repotting: String = "Tous les 1-2 ans",
    val pruning: String = "Lorsque nécessaire"
)
