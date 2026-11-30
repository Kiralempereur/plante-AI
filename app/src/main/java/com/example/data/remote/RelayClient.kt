package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Thrown when this build has no relay to talk to (empty `RELAY_URL`, or Firebase
 * not configured). Extends [IOException] so OkHttp can raise it from an interceptor.
 */
class RelayNotConfiguredException :
    IOException("Analyse indisponible : le service d'analyse n'est pas configuré sur cette version de l'application.")

/** Thrown when a guest session cannot be opened to obtain a relay token. */
class RelayAuthException(cause: Throwable?) :
    IOException("Impossible d'ouvrir une session pour l'analyse. Vérifiez votre connexion, puis réessayez.", cause)

/**
 * The relay refused the call for a known reason.
 * [reason] is `quota_exceeded`, `suspended` or `disabled`; [scope] is `user` or
 * `global` for quotas.
 */
class RelayRefusedException(val reason: String, val scope: String?) :
    IOException("Relay refused the request: $reason${scope?.let { " ($it)" } ?: ""}")

/**
 * Single entry point to the Plantia relay (see `relay/` at the repository root).
 * The app holds no provider key: every Gemini / Pl@ntNet / Perenual / Trefle call
 * goes through the relay with the user's Firebase ID token, and the relay adds
 * the key server-side.
 */
object RelayClient {

    /** Base URL of the relay, always ending with '/'. Empty when not configured. */
    val baseUrl: String = BuildConfig.RELAY_URL.trim().let {
        when {
            // `.env` must hold a value for the secrets plugin, so "not-configured"
            // (or anything that is not an http(s) URL) means "no relay".
            !it.startsWith("http://") && !it.startsWith("https://") -> ""
            it.endsWith("/") -> it
            else -> "$it/"
        }
    }

    /** True when both a relay URL and Firebase (for the token) are available. */
    val isConfigured: Boolean get() = baseUrl.isNotEmpty() && RelayAuth.isAvailable

    fun requireConfigured() {
        if (!isConfigured) throw RelayNotConfiguredException()
    }

    /** Absolute relay URL for [path] (no leading slash), e.g. `perenual/species-list`. */
    fun url(path: String): HttpUrl {
        requireConfigured()
        return (baseUrl + path.trimStart('/')).toHttpUrl()
    }

    /**
     * Shared client for every relay call. Timeouts fit a multimodal Gemini call with
     * up to four photos (~16 s on a good link, more on mobile data).
     */
    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .callTimeout(120, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(RelayAuthInterceptor())
            .build()
    }
}

/**
 * Supplies Firebase ID tokens for the relay. A visitor who never created an account
 * is signed in anonymously the first time, so guests keep using the AI features
 * (with a smaller daily quota enforced by the relay).
 */
object RelayAuth {
    private const val TAG = "RelayAuth"

    private fun auth(): FirebaseAuth? = try {
        FirebaseAuth.getInstance()
    } catch (e: IllegalStateException) {
        null // FirebaseApp not initialised: no google-services.json on this build.
    }

    val isAvailable: Boolean get() = auth() != null

    /** Blocking; call from a background thread only (OkHttp interceptors are). */
    @Synchronized
    fun idToken(forceRefresh: Boolean): String {
        val auth = auth() ?: throw RelayNotConfiguredException()
        try {
            val user = auth.currentUser
                ?: Tasks.await(auth.signInAnonymously(), 20, TimeUnit.SECONDS).user
                ?: throw IOException("Anonymous sign-in returned no user")
            return Tasks.await(user.getIdToken(forceRefresh), 20, TimeUnit.SECONDS).token
                ?: throw IOException("Firebase returned an empty ID token")
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not obtain a Firebase ID token", e)
            throw RelayAuthException(e)
        }
    }
}

/**
 * Adds `Authorization: Bearer <Firebase ID token>`, retries once with a fresh token
 * on 401, and turns the relay's own refusals into a typed [RelayRefusedException]
 * so the UI can explain them (daily limit, suspended account, maintenance).
 */
class RelayAuthInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        var response = chain.proceed(original.withToken(RelayAuth.idToken(forceRefresh = false)))

        if (response.code == 401) {
            response.close()
            response = chain.proceed(original.withToken(RelayAuth.idToken(forceRefresh = true)))
        }

        if (response.code == 403 || response.code == 429 || response.code == 503) {
            val body = response.peekBody(4096).string()
            val reason = ERROR_CODE.find(body)?.groupValues?.get(1)
            if (reason == "quota_exceeded" || reason == "suspended" || reason == "disabled") {
                val scope = SCOPE.find(body)?.groupValues?.get(1)
                response.close()
                throw RelayRefusedException(reason, scope)
            }
        }
        return response
    }

    private fun Request.withToken(token: String): Request =
        newBuilder().header("Authorization", "Bearer $token").build()

    private companion object {
        // The relay answers {"error":"<code>","scope":"<scope>"}. Provider errors
        // relayed as-is (e.g. Google's {"error":{...}}) do not match.
        val ERROR_CODE = Regex("\"error\"\\s*:\\s*\"([a-z_]+)\"")
        val SCOPE = Regex("\"scope\"\\s*:\\s*\"([a-z_]+)\"")
    }
}
