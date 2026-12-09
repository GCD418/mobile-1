package gcd.testing.firstproject.core.auth

import kotlinx.coroutines.flow.StateFlow

data class UserProfile(
    val uid: String,
    val displayName: String,
) {
    val initials: String
        get() {
            val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.isEmpty() -> "PS"
                parts.size == 1 -> parts.first().take(2).uppercase()
                else -> "${parts.first().first()}${parts.last().first()}".uppercase()
            }
        }
}

interface AuthRepository {
    val currentUser: StateFlow<UserProfile?>
    suspend fun ensureSignedIn(): UserProfile
    suspend fun updateDisplayName(name: String): UserProfile
}
