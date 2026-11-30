package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null,
    val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String? = null,
    val inlineData: GeminiInlineData? = null
)

@JsonClass(generateAdapter = true)
data class GeminiInlineData(
    val mimeType: String,
    val data: String // Base64 image
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val responseMimeType: String? = "application/json",
    val temperature: Float? = 0.1f,
    // gemini-2.5-flash is a THINKING model: its reasoning tokens are billed
    // against maxOutputTokens. The old 2048 default was entirely consumed by
    // thinking (~1964 tokens measured), leaving ~70 tokens for the answer, so
    // every structured analysis came back truncated with finishReason
    // MAX_TOKENS and failed to parse. The budget must cover thinking AND the
    // full JSON payload — see GeminiBudgets below.
    val maxOutputTokens: Int? = GeminiBudgets.DEFAULT_MAX_OUTPUT_TOKENS,
    val thinkingConfig: GeminiThinkingConfig? = null
)

/**
 * Bounds gemini-2.5-flash's internal reasoning. [thinkingBudget] is expressed in
 * tokens and is deducted from `maxOutputTokens`; 0 disables thinking entirely.
 */
@JsonClass(generateAdapter = true)
data class GeminiThinkingConfig(
    val thinkingBudget: Int
)

/**
 * Token budgets, sized from measurements against the live API with the real
 * prompts (see the analysis pipeline). The comprehensive analysis JSON weighs
 * ~1500 output tokens; bounded thinking measurably improves identification
 * confidence, so we pay for it and leave a wide margin for the payload.
 */
object GeminiBudgets {
    /** Thinking budget for the accuracy-critical vision calls. */
    const val ANALYSIS_THINKING = 2048
    /** Total output budget for the comprehensive analysis (thinking + JSON). */
    const val ANALYSIS_MAX_OUTPUT = 12288
    /** Reconciliation returns a small JSON but still reasons about the photos. */
    const val RECONCILIATION_MAX_OUTPUT = 6144
    /** Text-only fiche generation: no vision, a shorter reasoning path suffices. */
    const val TEXT_THINKING = 1024
    const val TEXT_MAX_OUTPUT = 8192
    /** Conservative default for any call that does not set its own budget. */
    const val DEFAULT_MAX_OUTPUT_TOKENS = 8192
}

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>?,
    val promptFeedback: GeminiPromptFeedback? = null,
    val usageMetadata: GeminiUsageMetadata? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent?,
    // "STOP" is the only healthy value. "MAX_TOKENS" means the JSON is
    // truncated, "SAFETY"/"RECITATION" mean it was blocked. Without this field
    // a truncated answer was indistinguishable from a malformed one.
    val finishReason: String? = null
)

/** Present when the *request* was blocked before any candidate was produced. */
@JsonClass(generateAdapter = true)
data class GeminiPromptFeedback(
    val blockReason: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiUsageMetadata(
    val promptTokenCount: Int? = null,
    val candidatesTokenCount: Int? = null,
    val thoughtsTokenCount: Int? = null,
    val totalTokenCount: Int? = null
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-2.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

/**
 * Turns a raw [GeminiResponse] into the text payload, or throws a typed error.
 *
 * This is deliberately strict: a truncated (`MAX_TOKENS`) or blocked (`SAFETY`)
 * answer used to be swallowed and replaced by invented plant data. A diagnosis
 * the app cannot actually produce must surface as an error, never as content.
 */
object GeminiResponses {

    fun requireText(response: GeminiResponse): String {
        response.promptFeedback?.blockReason?.takeIf { it.isNotBlank() }?.let {
            throw AiBlockedException("Requête bloquée par le filtre de sécurité de l'IA ($it).")
        }

        val candidate = response.candidates?.firstOrNull()
            ?: throw AiUnavailableException("L'IA n'a renvoyé aucune réponse exploitable.")

        val text = candidate.content?.parts
            ?.mapNotNull { it.text }
            ?.joinToString("")
            .orEmpty()

        when (candidate.finishReason) {
            // Reasoning ate the whole output budget: the JSON is cut mid-string.
            "MAX_TOKENS" -> throw AiTruncatedException(
                "La réponse de l'IA a été tronquée (budget de tokens dépassé)."
            )
            "SAFETY", "RECITATION", "BLOCKLIST", "PROHIBITED_CONTENT", "SPII" ->
                throw AiBlockedException("Réponse bloquée par l'IA (${candidate.finishReason}).")
        }

        if (text.isBlank()) {
            throw AiUnavailableException("L'IA a renvoyé une réponse vide.")
        }
        return text
    }
}

object GeminiRetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    // A multimodal call with up to 4 photos has to upload a few hundred KB and
    // then wait on the model's reasoning: measured ~16 s on a good link, more on
    // mobile data. The previous 30 s read timeout cut healthy responses off.
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }
}
