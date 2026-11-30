package com.example.data.remote

import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Thrown by the vegetal gate (#7) when the submitted image does not depict a
 * plant or a plant part. Its [message] is already user-facing French and is
 * surfaced verbatim — the analysis is never run in this case.
 */
class NonVegetalException(message: String) : Exception(message)

/** Neither Gemini nor Pl@ntNet could name the plant: nothing is invented in that case. */
class PlantNotIdentifiedException : Exception(
    "Impossible d'identifier cette plante. Essayez une photo plus nette, ou de la feuille ou de la fleur seule."
)

/** Thrown when Gemini blocks a request or response (safety filter, recitation, etc.). Its [message] is already user-facing French. */
class AiBlockedException(message: String) : Exception(message)

/** Thrown when Gemini returns no usable candidate or empty text. Its [message] is already user-facing French. */
class AiUnavailableException(message: String) : Exception(message)

/** Thrown when Gemini's response is cut off by the token budget (finishReason MAX_TOKENS). Its [message] is already user-facing French. */
class AiTruncatedException(message: String) : Exception(message)

/**
 * Turns the low-level exceptions from the network stack into clear, actionable
 * French messages, and tells connectivity failures apart from everything else.
 * Centralizing this keeps the ViewModel and repository from re-deriving the same
 * "what went wrong and what should the user do" logic in a dozen catch blocks.
 */
object AnalysisErrors {

    fun isConnectivityError(e: Throwable?): Boolean =
        e is UnknownHostException || e is SocketTimeoutException || e is IOException ||
            (e?.localizedMessage?.contains("connect", ignoreCase = true) == true)

    fun humanize(e: Throwable?): String = when {
        e == null -> "Une erreur inattendue est survenue durant l'analyse."
        e is NonVegetalException -> e.message ?: "L'image sélectionnée ne semble pas représenter une plante ou un élément végétal compatible avec l'analyse."
        e is PlantNotIdentifiedException -> e.message!!
        e is RelayRefusedException -> when (e.reason) {
            "quota_exceeded" -> if (e.scope == "global")
                "Le service d'analyse est très sollicité aujourd'hui. Réessayez demain."
            else
                "Limite quotidienne d'analyses atteinte. Réessayez demain, ou connectez-vous pour en avoir davantage."
            "suspended" -> "Ce compte a été suspendu. Contactez l'administrateur."
            else -> "Le service d'analyse est temporairement indisponible. Réessayez un peu plus tard."
        }
        e is RelayNotConfiguredException || e is RelayAuthException -> e.message!!
        isConnectivityError(e) ->
            "Pas de connexion internet. Vérifiez votre réseau, puis relancez l'analyse."
        e is HttpException && e.code() == 429 ->
            "Les services d'analyse ont atteint leur quota pour le moment. Réessayez un peu plus tard."
        e is HttpException && (e.code() == 401 || e.code() == 403 || e.code() == 400) ->
            "Le service d'analyse a refusé la requête. Réessayez plus tard."
        e is HttpException && e.code() >= 500 ->
            "Le service d'analyse est momentanément indisponible (erreur serveur). Réessayez bientôt."
        else -> e.localizedMessage ?: "Une erreur inattendue est survenue durant l'analyse."
    }
}
