package gcd.testing.firstproject.core.auth

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import gcd.testing.firstproject.core.util.awaitResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class FirebaseAuthRepository(
    context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : AuthRepository {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val signInMutex = Mutex()
    private val _currentUser = MutableStateFlow(loadCachedOrFirebaseUser())
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    override suspend fun ensureSignedIn(): UserProfile = signInMutex.withLock {
        val firebaseUser = auth.currentUser ?: auth.signInAnonymously().awaitResult().user
        val uid = firebaseUser?.uid ?: error("Unable to sign in anonymously with FirebaseAuth")

        val cachedName = prefs.getString(KEY_DISPLAY_NAME, null)?.takeIf { it.isNotBlank() }
        val remoteName = runCatching {
            firestore.collection(USERS_COLLECTION).document(uid).get().awaitResult()
                .getString("displayName")
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()

        val displayName = remoteName ?: cachedName ?: DEFAULT_DISPLAY_NAME
        if (remoteName == null) {
            runCatching {
                firestore.collection(USERS_COLLECTION).document(uid)
                    .set(mapOf("displayName" to displayName), SetOptions.merge())
                    .awaitResult()
            }
        }

        prefs.edit().putString(KEY_DISPLAY_NAME, displayName).apply()
        val profile = UserProfile(uid = uid, displayName = displayName)
        _currentUser.value = profile
        profile
    }

    override suspend fun updateDisplayName(name: String): UserProfile {
        val current = ensureSignedIn()
        val cleaned = name.trim()
        prefs.edit().putString(KEY_DISPLAY_NAME, cleaned).apply()
        runCatching {
            firestore.collection(USERS_COLLECTION).document(current.uid)
                .set(mapOf("displayName" to cleaned), SetOptions.merge())
                .awaitResult()
        }
        val updated = current.copy(displayName = cleaned)
        _currentUser.value = updated
        return updated
    }

    private fun loadCachedOrFirebaseUser(): UserProfile? {
        val uid = auth.currentUser?.uid ?: return null
        val cachedName = prefs.getString(KEY_DISPLAY_NAME, null)?.takeIf { it.isNotBlank() }
            ?: DEFAULT_DISPLAY_NAME
        return UserProfile(uid = uid, displayName = cachedName)
    }

    private companion object {
        const val PREFS_NAME = "plansync_auth_prefs"
        const val KEY_DISPLAY_NAME = "display_name"
        const val USERS_COLLECTION = "users"
        const val DEFAULT_DISPLAY_NAME = "Alex Rivera"
    }
}
