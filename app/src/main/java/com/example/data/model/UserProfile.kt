package com.example.data.model

/**
 * Mirror of a Firestore `users/{uid}` document. Not a Room entity — user data
 * lives only in Firestore; the local app never stores plain-text credentials.
 *
 * [suspended] gates sign-in : a suspended user can still authenticate against
 * Firebase Auth (Firebase does not expose an "is disabled" flag to the client
 * SDK on read), but our app-level check reads this field right after sign-in
 * and signs them straight back out.
 */
data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val createdAt: Long = 0L,          // millis since epoch
    val scanCount: Int = 0,
    val suspended: Boolean = false,
    val isAdmin: Boolean = false
)
