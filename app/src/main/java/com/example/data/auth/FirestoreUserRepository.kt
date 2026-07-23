package com.example.data.auth

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.UserProfile
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Firestore-backed user directory. Handles the `users/{uid}` collection that
 * powers the admin panel and the per-user scan counter.
 *
 * Every method degrades gracefully when Firebase is not configured on the
 * current build (empty google-services.json / offline dev) — the app must
 * always be usable in guest-only mode.
 */
class FirestoreUserRepository(context: Context) {

    private val adminEmail: String = try { BuildConfig.ADMIN_EMAIL } catch (e: Throwable) { "" }

    private val db: FirebaseFirestore? = try {
        if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context)
        if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseFirestore.getInstance() else null
    } catch (e: Throwable) {
        Log.w(TAG, "Firestore not configured — user directory disabled.", e)
        null
    }

    val isConfigured: Boolean get() = db != null

    /**
     * Creates the users/{uid} document if it does not exist yet. Called right
     * after signup; also called after sign-in as a self-heal in case a legacy
     * account was created before Phase 2 landed.
     */
    suspend fun ensureUserProfile(
        uid: String,
        email: String,
        displayName: String
    ): Boolean {
        val firestore = db ?: return false
        val docRef = firestore.collection(USERS).document(uid)
        return awaitOp {
            docRef.get().addOnCompleteListener { getTask ->
                if (!getTask.isSuccessful) {
                    Log.w(TAG, "ensureUserProfile: read failed", getTask.exception)
                    it.resume(false)
                    return@addOnCompleteListener
                }
                val snapshot = getTask.result
                if (snapshot != null && snapshot.exists()) {
                    it.resume(true)
                    return@addOnCompleteListener
                }
                val data = mapOf(
                    "uid" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "createdAt" to System.currentTimeMillis(),
                    "scanCount" to 0,
                    "suspended" to false,
                    "isAdmin" to (adminEmail.isNotBlank() && email.equals(adminEmail, ignoreCase = true))
                )
                docRef.set(data).addOnCompleteListener { setTask ->
                    if (!setTask.isSuccessful) {
                        Log.w(TAG, "ensureUserProfile: create failed", setTask.exception)
                    }
                    it.resume(setTask.isSuccessful)
                }
            }
        }
    }

    /**
     * Increments the [scanCount] for a user by 1, atomically. Silently no-ops
     * when the user is not signed in or Firebase is unavailable.
     */
    suspend fun incrementScanCount(uid: String?) {
        if (uid.isNullOrBlank()) return
        val firestore = db ?: return
        try {
            suspendCancellableCoroutine<Unit> { cont ->
                firestore.collection(USERS).document(uid)
                    .update("scanCount", FieldValue.increment(1))
                    .addOnCompleteListener { task ->
                        if (!task.isSuccessful) {
                            Log.w(TAG, "incrementScanCount failed", task.exception)
                        }
                        cont.resume(Unit)
                    }
            }
        } catch (e: Exception) {
            Log.w(TAG, "incrementScanCount threw", e)
        }
    }

    /** Reads the [suspended] flag for the given uid. Returns false on any failure. */
    suspend fun isSuspended(uid: String): Boolean {
        val firestore = db ?: return false
        return try {
            suspendCancellableCoroutine { cont ->
                firestore.collection(USERS).document(uid).get()
                    .addOnCompleteListener { task ->
                        val suspended = task.result?.getBoolean("suspended") ?: false
                        cont.resume(suspended)
                    }
            }
        } catch (e: Exception) {
            Log.w(TAG, "isSuspended failed", e)
            false
        }
    }

    /**
     * Returns all users, most-recent-first, for the admin panel. Callers are
     * expected to have already checked that the current user is admin (server
     * rules do the same check as a second line of defence).
     */
    suspend fun listAllUsers(): List<UserProfile> {
        val firestore = db ?: return emptyList()
        return try {
            suspendCancellableCoroutine { cont ->
                firestore.collection(USERS)
                    .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(500L)
                    .get()
                    .addOnCompleteListener { task ->
                        if (!task.isSuccessful) {
                            Log.w(TAG, "listAllUsers failed", task.exception)
                            cont.resume(emptyList())
                            return@addOnCompleteListener
                        }
                        val users = task.result?.documents?.mapNotNull { snap ->
                            UserProfile(
                                uid = snap.getString("uid") ?: snap.id,
                                email = snap.getString("email") ?: "",
                                displayName = snap.getString("displayName") ?: "",
                                createdAt = snap.getLong("createdAt") ?: 0L,
                                scanCount = (snap.getLong("scanCount") ?: 0L).toInt(),
                                suspended = snap.getBoolean("suspended") ?: false,
                                isAdmin = snap.getBoolean("isAdmin") ?: false
                            )
                        } ?: emptyList()
                        cont.resume(users)
                    }
            }
        } catch (e: Exception) {
            Log.w(TAG, "listAllUsers threw", e)
            emptyList()
        }
    }

    /** Flips the suspended flag on a user's doc. Returns true on success. */
    suspend fun setSuspended(uid: String, suspended: Boolean): Boolean {
        val firestore = db ?: return false
        return awaitOp {
            firestore.collection(USERS).document(uid)
                .update("suspended", suspended)
                .addOnCompleteListener { task ->
                    if (!task.isSuccessful) {
                        Log.w(TAG, "setSuspended failed", task.exception)
                    }
                    it.resume(task.isSuccessful)
                }
        }
    }

    private suspend fun awaitOp(block: (kotlin.coroutines.Continuation<Boolean>) -> Unit): Boolean =
        try {
            suspendCancellableCoroutine { cont -> block(cont) }
        } catch (e: Exception) {
            Log.w(TAG, "awaitOp threw", e)
            false
        }

    companion object {
        private const val TAG = "FirestoreUserRepo"
        private const val USERS = "users"
    }
}
