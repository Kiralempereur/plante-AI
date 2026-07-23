package com.example.data.auth

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Thin wrapper around Firebase Authentication. Two guarantees:
 *
 * 1) **Defensive initialisation.** If `google-services.json` is missing (contributor
 *    building the APK without configuring Firebase), FirebaseApp will not be initialised;
 *    every call here degrades gracefully to a "guest-only" behaviour instead of crashing.
 *
 * 2) **Coroutine surface.** Firebase's Java-style `addOnCompleteListener` is bridged to
 *    `suspend`/`Flow` so the ViewModel does not have to juggle callbacks.
 *
 * The [ADMIN_EMAIL] constant reads from `BuildConfig.ADMIN_EMAIL` (injected from `.env`).
 * The comparison to that email is what marks a signed-in user as admin.
 */
class FirebaseAuthManager(context: Context) {

  private val adminEmail: String = try { BuildConfig.ADMIN_EMAIL } catch (e: Throwable) { "" }

  /** Firebase auth handle, null when Firebase is not configured on this build. */
  private val auth: FirebaseAuth? = try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      // Try to initialise from google-services.json. Returns null if the file is
      // missing / malformed — we swallow that and stay in guest-only mode.
      FirebaseApp.initializeApp(context)
    }
    if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAuth.getInstance() else null
  } catch (e: Throwable) {
    Log.w(TAG, "Firebase not configured — running in guest-only mode.", e)
    null
  }

  /** True when Firebase is initialised and auth calls will work. */
  val isConfigured: Boolean get() = auth != null

  /** Returns the currently signed-in user, or null. Never throws. */
  fun currentUser(): FirebaseUser? = auth?.currentUser

  /**
   * Emits the current auth state and every subsequent update. Automatically
   * unregisters the underlying AuthStateListener when the collector cancels.
   * On unconfigured builds this immediately emits [AuthState.Guest] and never fires again.
   */
  fun authStateFlow(): Flow<AuthState> = callbackFlow {
    val a = auth
    if (a == null) {
      trySend(AuthState.Guest)
      awaitClose { }
      return@callbackFlow
    }
    val listener = FirebaseAuth.AuthStateListener { fa ->
      val user = fa.currentUser
      trySend(if (user == null) AuthState.Guest else user.toAuthenticated())
    }
    a.addAuthStateListener(listener)
    awaitClose { a.removeAuthStateListener(listener) }
  }

  suspend fun signIn(email: String, password: String): AuthResult {
    val a = auth ?: return AuthResult.Failure("Firebase n'est pas configuré sur cette build.")
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank() || password.isBlank()) {
      return AuthResult.Failure("Renseignez votre email et votre mot de passe.")
    }
    return awaitAuth { a.signInWithEmailAndPassword(cleanEmail, password) }
  }

  suspend fun signUp(email: String, password: String, displayName: String): AuthResult {
    val a = auth ?: return AuthResult.Failure("Firebase n'est pas configuré sur cette build.")
    val cleanEmail = email.trim()
    val cleanName = displayName.trim()
    if (cleanEmail.isBlank() || password.length < 6) {
      return AuthResult.Failure("Email invalide ou mot de passe trop court (6 caractères minimum).")
    }
    val creation = awaitAuth { a.createUserWithEmailAndPassword(cleanEmail, password) }
    if (creation is AuthResult.Success && cleanName.isNotBlank()) {
      // Best-effort profile update. Even if the display-name write fails, sign-up succeeded.
      try {
        val request = com.google.firebase.auth.UserProfileChangeRequest.Builder()
          .setDisplayName(cleanName)
          .build()
        suspendCancellableCoroutine<Unit> { cont ->
          a.currentUser?.updateProfile(request)
            ?.addOnCompleteListener { cont.resume(Unit) }
            ?: cont.resume(Unit)
        }
      } catch (e: Exception) {
        Log.w(TAG, "Could not persist display name after sign-up", e)
      }
    }
    return creation
  }

  suspend fun sendPasswordReset(email: String): AuthResult {
    val a = auth ?: return AuthResult.Failure("Firebase n'est pas configuré sur cette build.")
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank()) return AuthResult.Failure("Renseignez votre email.")
    return try {
      suspendCancellableCoroutine { cont ->
        a.sendPasswordResetEmail(cleanEmail)
          .addOnCompleteListener { task ->
            if (task.isSuccessful) {
              cont.resume(AuthResult.Success)
            } else {
              cont.resume(AuthResult.Failure(humanize(task.exception)))
            }
          }
      }
    } catch (e: Exception) {
      AuthResult.Failure(humanize(e))
    }
  }

  fun signOut() {
    try { auth?.signOut() } catch (e: Exception) { Log.w(TAG, "signOut failed", e) }
  }

  /** Bridges a Firebase Task<AuthResult> into a suspend function. */
  private suspend fun awaitAuth(
    call: () -> com.google.android.gms.tasks.Task<com.google.firebase.auth.AuthResult>
  ): AuthResult = try {
    suspendCancellableCoroutine { cont ->
      call().addOnCompleteListener { task ->
        if (task.isSuccessful) {
          cont.resume(AuthResult.Success)
        } else {
          cont.resume(AuthResult.Failure(humanize(task.exception)))
        }
      }
    }
  } catch (e: Exception) {
    AuthResult.Failure(humanize(e))
  }

  private fun FirebaseUser.toAuthenticated(): AuthState.Authenticated {
    val emailStr = email ?: ""
    return AuthState.Authenticated(
      uid = uid,
      email = emailStr,
      displayName = displayName?.ifBlank { emailStr.substringBefore('@') } ?: emailStr.substringBefore('@'),
      emailVerified = isEmailVerified,
      isAdmin = adminEmail.isNotBlank() && emailStr.equals(adminEmail, ignoreCase = true)
    )
  }

  /** Converts Firebase's opaque exceptions into human-readable French messages. */
  private fun humanize(t: Throwable?): String {
    val raw = t?.localizedMessage ?: t?.message ?: "Erreur inconnue."
    val lower = raw.lowercase()
    return when {
      "password is invalid" in lower || "wrong-password" in lower || "invalid-credential" in lower ->
        "Mot de passe incorrect."
      "no user record" in lower || "user-not-found" in lower ->
        "Aucun compte associé à cet email."
      "email address is already" in lower || "email-already-in-use" in lower ->
        "Un compte existe déjà avec cet email."
      "badly formatted" in lower || "invalid-email" in lower ->
        "Format d'email invalide."
      "weak-password" in lower || "at least 6 characters" in lower ->
        "Mot de passe trop faible (6 caractères minimum)."
      "network" in lower || "timeout" in lower ->
        "Problème réseau — vérifiez votre connexion."
      else -> raw
    }
  }

  companion object {
    private const val TAG = "FirebaseAuthManager"
  }
}

/** Result of a one-shot auth operation. */
sealed class AuthResult {
  data object Success : AuthResult()
  data class Failure(val message: String) : AuthResult()
}
