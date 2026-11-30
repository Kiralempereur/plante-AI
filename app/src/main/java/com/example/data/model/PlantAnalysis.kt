package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Entity(tableName = "plant_analyses")
data class PlantAnalysis(
    @PrimaryKey val id: String,
    val plantName: String,
    val scientificName: String,
    val family: String,
    val confidence: Double,
    val healthScore: Int,
    val healthStatus: String, // excellent, good, fair, poor, critical
    val origin: String,
    val habitat: String,
    val waterNeeds: String, // low, moderate, high, very_high
    val lightNeeds: String, // low, indirect, bright_indirect, direct
    val growthRate: String, // slow, moderate, fast
    val toxicity: String, // none, mild, moderate, severe
    val toxicityDetails: String,
    val commonDiseasesString: String, // Comma separated or serialized
    val problemsJson: String, // Serialized list of DetectedProblem
    val recommendationsJson: String, // Serialized list of Recommendation
    val careWatering: String,
    val careFertilizing: String,
    val careRepotting: String,
    val carePruning: String,
    val description: String,
    val funFact: String,
    val analyzedAt: Long = System.currentTimeMillis(),
    val imageUrl: String? = null,
    val isFavorite: Boolean = false,
    val ecosystemImagesJson: String = "[]",
    // Learning / feedback fields
    val isUserCorrected: Boolean = false,
    val correctionNote: String = "",
    val verificationStatus: String = "none", // none, pending, confirmed, unconfirmed
    // --- Reliability & explainability fields (v4) ---
    // Ranked alternative species with confidence %, serialized List<PlantCandidate>.
    // Lets the UI show "plusieurs espèces plausibles" instead of a single guess.
    val candidatesJson: String = "[]",
    // How sure we are of the identification: "high", "medium", "low".
    val identificationCertainty: String = "high",
    // Per-criterion vitality breakdown, serialized List<VitalityCriterion>. This is
    // what makes the health score explainable and justified point by point.
    val vitalityBreakdownJson: String = "[]",
    // One-paragraph justification of the overall vitality score.
    val vitalitySummary: String = "",
    // Which organ pipeline produced this analysis (leaf, flower, fruit, bark, seed, stem, root).
    val analyzedOrgan: String = "leaf",
    // --- Cross-verification fields (v5) ---
    // Combined confidence 0-100 blending Gemini + Pl@ntNet + reconciliation.
    val crossVerifiedScore: Double = 0.0,
    // Verdict of the double check:
    //   "verified"       -> both sources agree, high confidence
    //   "reconciled"     -> disagreement resolved by a second Gemini pass
    //   "single_source"  -> only one source available or usable
    //   "uncertain"      -> confidence too low, user should retake
    //   "none"           -> not evaluated (e.g. preset samples)
    val verificationVerdict: String = "none",
    // Serialized List<VerificationSource> listing which sources contributed and their weight.
    val verificationSourcesJson: String = "[]",
    // Whether a second-pass reconciliation call was actually needed. Useful for
    // analytics and to tell the user "we double-checked because sources disagreed".
    val reconciliationTriggered: Boolean = false,
    // --- Honesty fields (v6) ---
    // False when no photo-based health diagnosis was made (Pl@ntNet-only fallback,
    // manual entry by name). The UI then shows "Santé non évaluée", never a score.
    val healthAssessed: Boolean = true,
    // True for the built-in sample plants, flagged in the UI as a demonstration.
    val isDemo: Boolean = false
)

/**
 * A plausible identification hypothesis with its confidence (0-100). The first
 * element is the retained species; the rest are alternatives shown to the user.
 */
data class PlantCandidate(
    val plantName: String,
    val scientificName: String,
    val confidence: Double
)

/**
 * One observable health criterion (leaf color, spots, yellowing, drying, disease,
 * pests, flowers, fruits, bark, foliage density, general vigor…). [score] is the
 * health contribution for that aspect on a 0-100 scale (100 = perfect, 0 = severely
 * compromised). [applicable] is false when the criterion cannot be observed (e.g. no
 * fruit present) and is then excluded from the weighted average.
 */
data class VitalityCriterion(
    val key: String,
    val label: String,
    val score: Int,
    val weight: Double,
    val applicable: Boolean,
    val note: String
)

/**
 * One source that contributed to the cross-verification. Kept as a serialized list
 * on the PlantAnalysis so the UI can show "verified by Gemini + Pl@ntNet" with
 * per-source confidences.
 */
data class VerificationSource(
    val source: String,          // "gemini", "plantnet", "reconciliation"
    val scientificName: String,
    val confidence: Double,      // 0-100
    val agreed: Boolean          // whether this source agreed with the retained species
)

/**
 * A user-submitted correction, kept so the app "remembers": the next time a scan
 * yields the same (wrong) [originalKey] species, the correction is applied
 * automatically. [verified] records whether a background botanical lookup later
 * confirmed the user's name.
 */
@Entity(tableName = "plant_corrections")
data class PlantCorrection(
    @PrimaryKey val id: String,
    val originalKey: String,              // lowercased scientific name that was wrong
    val correctedName: String,
    val correctedScientificName: String,
    val note: String = "",
    val verified: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class DetectedProblem(
    val type: String,
    val severity: String, // low, medium, high
    val description: String
)

data class Recommendation(
    val priority: String, // urgent, high, medium, low
    val action: String,
    val timing: String
)

class Converters {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    
    @TypeConverter
    fun fromProblemsList(value: List<DetectedProblem>?): String {
        if (value == null) return "[]"
        val type = Types.newParameterizedType(List::class.java, DetectedProblem::class.java)
        return moshi.adapter<List<DetectedProblem>>(type).toJson(value)
    }

    @TypeConverter
    fun toProblemsList(value: String?): List<DetectedProblem> {
        if (value.isNullOrEmpty()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, DetectedProblem::class.java)
        return moshi.adapter<List<DetectedProblem>>(type).fromJson(value) ?: emptyList()
    }

    @TypeConverter
    fun fromRecommendationsList(value: List<Recommendation>?): String {
        if (value == null) return "[]"
        val type = Types.newParameterizedType(List::class.java, Recommendation::class.java)
        return moshi.adapter<List<Recommendation>>(type).toJson(value)
    }

    @TypeConverter
    fun toRecommendationsList(value: String?): List<Recommendation> {
        if (value.isNullOrEmpty()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, Recommendation::class.java)
        return moshi.adapter<List<Recommendation>>(type).fromJson(value) ?: emptyList()
    }
}
