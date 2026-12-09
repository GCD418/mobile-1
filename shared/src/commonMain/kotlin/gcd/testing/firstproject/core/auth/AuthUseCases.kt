package gcd.testing.firstproject.core.auth

import gcd.testing.firstproject.core.domain.InvalidInputException
import gcd.testing.firstproject.core.domain.ValidationReason

class EnsureSignedInUseCase(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(): UserProfile = authRepository.ensureSignedIn()
}

class UpdateDisplayNameUseCase(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(rawName: String): UserProfile {
        val cleaned = rawName.trim()
        if (cleaned.isEmpty()) {
            throw InvalidInputException(ValidationReason.EMPTY_DISPLAY_NAME)
        }
        return authRepository.updateDisplayName(cleaned)
    }
}
