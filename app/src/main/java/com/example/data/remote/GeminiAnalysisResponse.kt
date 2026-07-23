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

// ---------------------------------------------------------------------------
// Comprehensive, reliability-focused analysis response. A single grounded call
// returns: the vegetal gate (#7), a stable identification with ranked candidates
// (#1), a per-criterion vitality breakdown (#2) and organ-aware findings (#6).
// ---------------------------------------------------------------------------
@JsonClass(generateAdapter = true)
data class GeminiComprehensiveResponse(
    // Gate (#7)
    val is_vegetal: Boolean = true,
    val detected_element: String = "whole_plant", // leaf|flower|fruit|bark|seed|stem|root|whole_plant|none
    val image_quality: String = "good",           // good|blurry|dark|far
    val gate_reason: String = "",
    // Identification (#1)
    val plant_name: String = "Inconnu",
    val scientific_name: String = "Inconnu",
    val family: String = "Inconnu",
    val confidence: Double = 0.0,                  // 0-100
    val identification_certainty: String = "medium", // high|medium|low
    val candidates: List<GeminiSpeciesCandidate> = emptyList(),
    // Vitality rubric (#2)
    val vitality: GeminiVitality? = null,
    // Findings
    val common_diseases: List<String> = emptyList(),
    val detected_problems: List<GeminiDetectedProblem> = emptyList(),
    val recommendations: List<GeminiRecommendation> = emptyList(),
    val fun_fact: String = ""
)

@JsonClass(generateAdapter = true)
data class GeminiSpeciesCandidate(
    val plant_name: String = "",
    val scientific_name: String = "",
    val confidence: Double = 0.0 // 0-100
)

@JsonClass(generateAdapter = true)
data class GeminiVitality(
    val criteria: List<GeminiVitalityCriterion> = emptyList(),
    val summary: String = ""
)

@JsonClass(generateAdapter = true)
data class GeminiVitalityCriterion(
    val key: String = "",
    val label: String = "",
    val applicable: Boolean = true,
    val score: Int = 100,   // 0-100 health contribution (100 = perfect for this aspect)
    val note: String = ""
)

// ---------------------------------------------------------------------------
// Second-pass reconciliation response. Sent to Gemini when the initial
// comprehensive call and Pl@ntNet disagree, or when the combined confidence
// is too low. Gemini is asked to make a final call between the candidates
// while looking again at the photo(s).
// ---------------------------------------------------------------------------
@JsonClass(generateAdapter = true)
data class GeminiReconciliationResponse(
    val plant_name: String = "Inconnu",
    val scientific_name: String = "Inconnu",
    val family: String = "Inconnu",
    val confidence: Double = 0.0,             // 0-100 (final call confidence)
    val chosen_source: String = "gemini",     // "gemini" | "plantnet" | "other"
    val agreement: String = "disagreement",   // "agreement" | "partial" | "disagreement"
    val reasoning: String = ""                // Short French explanation
)
