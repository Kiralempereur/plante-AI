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
    val ecosystemImagesJson: String = "[]"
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
