package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

// --- Pl@ntNet API Models ---
@JsonClass(generateAdapter = true)
data class PlantNetIdentifyResponse(
    val results: List<PlantNetResult>? = null
)

@JsonClass(generateAdapter = true)
data class PlantNetResult(
    val score: Double? = null,
    val species: PlantNetSpecies? = null
)

@JsonClass(generateAdapter = true)
data class PlantNetSpecies(
    val scientificNameWithoutAuthor: String? = null,
    val scientificName: String? = null,
    val genus: PlantNetGenus? = null,
    val family: PlantNetFamily? = null,
    val commonNames: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class PlantNetGenus(
    val scientificNameWithoutAuthor: String? = null
)

@JsonClass(generateAdapter = true)
data class PlantNetFamily(
    val scientificNameWithoutAuthor: String? = null
)

// --- Perenual API Models ---
@JsonClass(generateAdapter = true)
data class PerenualListResponse(
    val data: List<PerenualPlant>? = null
)

@JsonClass(generateAdapter = true)
data class PerenualPlant(
    val id: Int? = null,
    val common_name: String? = null,
    val scientific_name: List<String>? = null,
    val cycle: String? = null,
    val watering: String? = null,
    val sunlight: List<Any>? = null // Can contain strings or other models
)

@JsonClass(generateAdapter = true)
data class PerenualDetail(
    val id: Int? = null,
    val common_name: String? = null,
    val scientific_name: List<String>? = null,
    val description: String? = null,
    val watering: String? = null,
    val sunlight: List<Any>? = null,
    val family: String? = null,
    val origin: List<String>? = null,
    val toxicity: Int? = null,
    val poisonous_to_pets: Int? = null,
    val poisonous_to_humans: Int? = null
)

// --- Trefle API Models ---
@JsonClass(generateAdapter = true)
data class TrefleSearchResponse(
    val data: List<TreflePlant>? = null
)

@JsonClass(generateAdapter = true)
data class TreflePlant(
    val id: Int? = null,
    val common_name: String? = null,
    val scientific_name: String? = null,
    val family: String? = null,
    val family_common_name: String? = null,
    val image_url: String? = null
)

// --- iNaturalist API Models (species-specific reference photos, #4) ---
@JsonClass(generateAdapter = true)
data class INatTaxaResponse(
    val results: List<INatTaxon>? = null
)

@JsonClass(generateAdapter = true)
data class INatTaxon(
    val id: Int? = null,
    val name: String? = null,
    val matched_term: String? = null,
    val default_photo: INatPhoto? = null,
    val taxon_photos: List<INatTaxonPhoto>? = null
)

@JsonClass(generateAdapter = true)
data class INatTaxonPhoto(
    val photo: INatPhoto? = null
)

@JsonClass(generateAdapter = true)
data class INatPhoto(
    val url: String? = null,           // square thumbnail; derive larger sizes from it
    val medium_url: String? = null,
    val license_code: String? = null
)

// --- Unified API Match Result ---
data class ApiIdentifiedPlant(
    val plantName: String,
    val scientificName: String,
    val family: String,
    val confidence: Double,
    val origin: String,
    val habitat: String,
    val waterNeeds: String,
    val lightNeeds: String,
    val growthRate: String,
    val toxicity: String,
    val toxicityDetails: String,
    val description: String,
    val careWatering: String,
    val carePruning: String,
    val careRepotting: String,
    val careFertilizing: String
)

object PlantApisService {
    private const val TAG = "PlantApisService"

    /** Toxicity value used whenever no reliable source documents it. */
    const val UNKNOWN_TOXICITY = "unknown"
    const val UNKNOWN_TOXICITY_DETAILS =
        "Aucune source fiable. Par précaution, tenez la plante hors de portée des enfants et des animaux."

    // Pl@ntNet, Perenual and Trefle are reached through the Plantia relay, which
    // adds the provider keys server-side: none of them ships in the app.
    private val relayClient get() = RelayClient.httpClient

    /** Direct client for keyless public APIs (iNaturalist). */
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    /**
     * 1. CALL PLANTNET API (https://my.plantnet.org/)
     * Upload image to find corresponding species matches.
     */
    fun identifyWithPlantNet(bitmaps: List<Bitmap>, organ: String = "leaf"): PlantNetIdentifyResponse? {
        try {
            Log.d(TAG, "Starting Pl@ntNet identification with ${bitmaps.size} images...")
            if (bitmaps.isEmpty()) return null

            val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
            for ((index, bitmap) in bitmaps.withIndex()) {
                val outputStream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                val bytes = outputStream.toByteArray()
                builder.addFormDataPart(
                    "images", 
                    "image_$index.jpg", 
                    RequestBody.create("image/jpeg".toMediaType(), bytes)
                )
                builder.addFormDataPart("organs", organ)
            }
            val requestBody = builder.build()

            val url = RelayClient.url("plantnet/identify/all").newBuilder()
                .addQueryParameter("include-common-names", "true")
                .build()

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            relayClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e(TAG, "Pl@ntNet request failed with code ${response.code}: $errBody")
                    return null
                }

                val bodyString = response.body?.string() ?: return null
                Log.d(TAG, "Pl@ntNet response succeeded: $bodyString")
                val adapter = moshi.adapter(PlantNetIdentifyResponse::class.java)
                return adapter.fromJson(bodyString)
            }
        } catch (e: RelayRefusedException) {
            // Out of Pl@ntNet quota: the analysis continues without its grounding.
            // Suspension / maintenance must reach the user instead.
            if (e.reason == "quota_exceeded") return null
            throw e
        } catch (e: RelayNotConfiguredException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Pl@ntNet query exception", e)
            return null
        }
    }

    fun identifyWithPlantNet(bitmap: Bitmap, organ: String = "leaf"): PlantNetIdentifyResponse? {
        return identifyWithPlantNet(listOf(bitmap), organ)
    }

    /**
     * 2. SEARCH SPECIES IN PERENUAL (https://perenual.com/)
     * Search by scientific name to fetch basic details and a species ID.
     */
    fun searchPerenualSpeciesList(query: String): PerenualListResponse? {
        try {
            Log.d(TAG, "Searching Perenual list for: $query")
            val url = RelayClient.url("perenual/species-list").newBuilder()
                .addQueryParameter("q", query)
                .build()

            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            relayClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Perenual list failed code: ${response.code}")
                    return null
                }
                val bodyString = response.body?.string() ?: return null
                val adapter = moshi.adapter(PerenualListResponse::class.java)
                return adapter.fromJson(bodyString)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Perenual list exception", e)
            return null
        }
    }

    /**
     * 3. GET SPECIES DETAILED INFO IN PERENUAL (https://perenual.com/)
     * Use species ID to get rich descriptions, origins, toxicity, and care requirements.
     */
    fun getPerenualDetails(speciesId: Int): PerenualDetail? {
        try {
            Log.d(TAG, "Fetching Perenual details for ID: $speciesId")
            val url = RelayClient.url("perenual/species/details/$speciesId")

            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            relayClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Perenual details failed code: ${response.code}")
                    return null
                }
                val bodyString = response.body?.string() ?: return null
                val adapter = moshi.adapter(PerenualDetail::class.java)
                return adapter.fromJson(bodyString)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Perenual details exception", e)
            return null
        }
    }

    /**
     * 4. FALLBACK: SEARCH IN TREFLE (https://trefle.io/)
     * Secondary source if Perenual fails to return descriptive metadata.
     */
    fun searchTrefle(query: String): TrefleSearchResponse? {
        try {
            Log.d(TAG, "Searching Trefle for: $query")
            val url = RelayClient.url("trefle/plants/search").newBuilder()
                .addQueryParameter("q", query)
                .build()

            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            relayClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Trefle failed with code: ${response.code}")
                    return null
                }
                val bodyString = response.body?.string() ?: return null
                val adapter = moshi.adapter(TrefleSearchResponse::class.java)
                return adapter.fromJson(bodyString)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Trefle list query exception", e)
            return null
        }
    }

    /**
     * Helper to map raw Perenual/Trefle details into a clean, complete system structure.
     */
    fun buildMetadataMatch(
        scientificName: String,
        commonName: String,
        scoreConfidence: Double,
        perenualData: PerenualPlant? = null,
        perenualDetails: PerenualDetail? = null,
        treflePlant: TreflePlant? = null
    ): ApiIdentifiedPlant {
        // Resolve Family
        val family = perenualDetails?.family 
            ?: treflePlant?.family 
            ?: "Famille des angiospermes"

        // Resolve Description
        val description = perenualDetails?.description 
            ?: "Une merveilleuse plante d'ornement ou sauvage de type $scientificName ($family), appréciée pour son allure distinctive."

        // Resolve Origin
        val originList = perenualDetails?.origin
        val origin = if (!originList.isNullOrEmpty()) originList.joinToString(", ") else "Régions tropicales et tempérées"

        // Resolve Sunlight
        val sunlightList = perenualDetails?.sunlight ?: perenualData?.sunlight
        val lightNeeds = if (!sunlightList.isNullOrEmpty()) {
            val combined = sunlightList.joinToString(", ") { it.toString() }
            translateSunlight(combined)
        } else {
            "indirect"
        }

        // Resolve Watering Needs
        val wateringRaw = perenualDetails?.watering ?: perenualData?.watering ?: "Average"
        val waterNeeds = translateWaterNeeds(wateringRaw)

        // Resolve Toxicity
        // Without a Perenual detail sheet we know nothing about toxicity: say so
        // instead of defaulting to "non toxique".
        val toxicityKnown = perenualDetails != null &&
            (perenualDetails.poisonous_to_pets != null || perenualDetails.poisonous_to_humans != null || perenualDetails.toxicity != null)
        val hasToxicity = (perenualDetails?.poisonous_to_pets == 1 || perenualDetails?.poisonous_to_humans == 1 || perenualDetails?.toxicity == 1)
        val toxicity = when {
            hasToxicity -> "moderate"
            toxicityKnown -> "none"
            else -> UNKNOWN_TOXICITY
        }
        val toxicityDetails = if (!toxicityKnown && !hasToxicity) {
            UNKNOWN_TOXICITY_DETAILS
        } else if (perenualDetails?.poisonous_to_pets == 1 && perenualDetails.poisonous_to_humans == 1) {
            "Peut s'avérer toxique à l'ingestion tant pour les humains que pour les animaux domestiques"
        } else if (perenualDetails?.poisonous_to_pets == 1) {
            "Toxique pour les animaux domestiques (chiens ou chats)"
        } else if (hasToxicity) {
            "Légère sève irritante ou toxique si ingérée en grande quantité"
        } else {
            "Généralement considérée non toxique pour l'usage domestique et les animaux"
        }

        // Translate Cycle (growthRate)
        val cycleRaw = perenualData?.cycle ?: "Perennial"
        val growthRate = if (cycleRaw.contains("annual", ignoreCase = true)) "fast" else "moderate"

        // Care instructions
        val careWatering = when (waterNeeds) {
            "very_high" -> "Arrosage quotidien fréquent pour maintenir le substrat toujours frais."
            "high" -> "Arrosez de façon régulière dès que le sol sèche sur le premier centimètre."
            "moderate" -> "Laissez sécher le terreau sur les 2-3 premiers centimètres avant d'arroser généreusement."
            else -> "Arrosez de façon très parcimonieuse, laissez le pot sécher intégralement entre deux apports."
        }
        val carePruning = "Coupez les feuilles séchées, jaunies ou endommagées pour stimuler une nouvelle végétation vigoureuse."
        val careRepotting = "Rempotez tous les 1 à 2 ans au printemps, dans un pot d'environ 3 centimètres plus grand doté de trous de drainage."
        val careFertilizing = "Fertilisez avec un engrais liquide équilibré dilué à moitié une fois par mois du printemps jusqu'à la fin de l'été."

        return ApiIdentifiedPlant(
            plantName = commonName,
            scientificName = scientificName,
            family = family,
            confidence = scoreConfidence,
            origin = origin,
            habitat = "Milieu domestique d'intérieur / Jardin exposé",
            waterNeeds = waterNeeds,
            lightNeeds = lightNeeds,
            growthRate = growthRate,
            toxicity = toxicity,
            toxicityDetails = toxicityDetails,
            description = description,
            careWatering = careWatering,
            carePruning = carePruning,
            careRepotting = careRepotting,
            careFertilizing = careFertilizing
        )
    }

    /**
     * Fetches real, species-specific reference photos from iNaturalist (#4).
     * Resolves the taxon by scientific (then common) name, then returns up to
     * [limit] varied medium-resolution photos of that exact species. Returns an
     * empty list on any failure so the caller can fall back gracefully.
     */
    fun fetchReferenceImages(scientificName: String, commonName: String, limit: Int = 5): List<String> {
        val queries = listOf(scientificName, commonName).filter { it.isNotBlank() }.distinct()
        for (q in queries) {
            try {
                val taxonId = searchINatTaxonId(q) ?: continue
                val photos = fetchINatTaxonPhotos(taxonId, limit)
                if (photos.isNotEmpty()) {
                    Log.d(TAG, "iNaturalist returned ${photos.size} reference photos for '$q' (taxon $taxonId)")
                    return photos
                }
            } catch (e: Exception) {
                Log.e(TAG, "iNaturalist reference lookup failed for '$q'", e)
            }
        }
        return emptyList()
    }

    private fun searchINatTaxonId(query: String): Int? {
        val url = HttpUrl.Builder()
            .scheme("https")
            .host("api.inaturalist.org")
            .addPathSegment("v1")
            .addPathSegment("taxa")
            .addQueryParameter("q", query)
            .addQueryParameter("rank", "species,genus")
            .addQueryParameter("per_page", "1")
            .build()
        val request = Request.Builder().url(url).get()
            .header("User-Agent", "PlantiaAI/1.0 (botanical care app)")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            val parsed = moshi.adapter(INatTaxaResponse::class.java).fromJson(body)
            return parsed?.results?.firstOrNull()?.id
        }
    }

    private fun fetchINatTaxonPhotos(taxonId: Int, limit: Int): List<String> {
        val url = HttpUrl.Builder()
            .scheme("https")
            .host("api.inaturalist.org")
            .addPathSegment("v1")
            .addPathSegment("taxa")
            .addPathSegment(taxonId.toString())
            .build()
        val request = Request.Builder().url(url).get()
            .header("User-Agent", "PlantiaAI/1.0 (botanical care app)")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string() ?: return emptyList()
            val parsed = moshi.adapter(INatTaxaResponse::class.java).fromJson(body)
            val taxon = parsed?.results?.firstOrNull() ?: return emptyList()
            val urls = taxon.taxon_photos
                ?.mapNotNull { it.photo }
                ?.mapNotNull { toMediumUrl(it) }
                ?.distinct()
                ?.take(limit)
                ?: emptyList()
            return urls
        }
    }

    /** iNaturalist exposes a square thumbnail URL; the larger sizes share the path
     *  with the size token swapped (square -> medium). */
    private fun toMediumUrl(photo: INatPhoto): String? {
        photo.medium_url?.takeIf { it.isNotBlank() }?.let { return it }
        val square = photo.url?.takeIf { it.isNotBlank() } ?: return null
        return square.replace("/square.", "/medium.")
            .replace("square.jpg", "medium.jpg")
            .replace("square.jpeg", "medium.jpeg")
            .replace("square.png", "medium.png")
    }

    private fun translateSunlight(raw: String): String {
        return when {
            raw.contains("full sun", ignoreCase = true) && raw.contains("part", ignoreCase = true) -> "bright_indirect"
            raw.contains("full sun", ignoreCase = true) -> "direct"
            raw.contains("part shad", ignoreCase = true) || raw.contains("part sun", ignoreCase = true) -> "indirect"
            raw.contains("shad", ignoreCase = true) -> "low"
            else -> "bright_indirect"
        }
    }

    private fun translateWaterNeeds(raw: String): String {
        return when (raw.lowercase()) {
            "frequent" -> "high"
            "average", "regular" -> "moderate"
            "minimum", "low" -> "low"
            "none" -> "low"
            else -> "moderate"
        }
    }
}
