package com.example.data.auth

/**
 * Represents the current authentication state as observed by the UI. This is
 * intentionally a small sealed hierarchy — the ViewModel converts Firebase's
 * imperative callbacks into a single StateFlow that emits these states.
 */
sealed class AuthState {
  /** Not signed in. The user is browsing as a guest — full app access allowed. */
  data object Guest : AuthState()

  /** A sign-in or sign-up request is in flight. */
  data object Loading : AuthState()

  /** Successfully signed in. */
  data class Authenticated(
    val uid: String,
    val email: String,
    val displayName: String,
    val emailVerified: Boolean,
    val isAdmin: Boolean
  ) : AuthState()

  /**
   * A recoverable error occurred (bad password, network, invalid email…).
   * Not persisted — the UI reads it once and then transitions back to Guest.
   */
  data class Error(val message: String) : AuthState()
}

/** Convenience: is the user currently signed in with an authenticated account? */
val AuthState.isSignedIn: Boolean
  get() = this is AuthState.Authenticated
