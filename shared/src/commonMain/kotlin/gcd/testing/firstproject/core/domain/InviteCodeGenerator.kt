package gcd.testing.firstproject.core.domain

import kotlin.random.Random

object InviteCodeGenerator {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generate(length: Int = 6, random: Random = Random.Default): String {
        val safeLength = length.coerceIn(4, 10)
        return buildString(safeLength) {
            repeat(safeLength) {
                append(ALPHABET[random.nextInt(ALPHABET.length)])
            }
        }
    }

    fun normalize(raw: String, maxLength: Int = 10): String =
        raw.uppercase()
            .filter { it in 'A'..'Z' || it in '0'..'9' }
            .take(maxLength.coerceAtLeast(1))

    fun isValid(code: String, expectedLength: Int): Boolean {
        val normalized = normalize(code, expectedLength + 1)
        return normalized.length == expectedLength && code.uppercase().trim() == normalized
    }
}
