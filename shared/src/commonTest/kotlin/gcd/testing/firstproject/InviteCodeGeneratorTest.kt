package gcd.testing.firstproject

import gcd.testing.firstproject.core.domain.InviteCodeGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InviteCodeGeneratorTest {

    @Test
    fun generateProducesRequestedLengthAndValidCharacters() {
        val code = InviteCodeGenerator.generate(length = 6)
        assertEquals(6, code.length)
        assertTrue(InviteCodeGenerator.isValid(code, expectedLength = 6))
    }

    @Test
    fun normalizeStripsInvalidSymbolsAndEnforcesUpperCase() {
        val normalized = InviteCodeGenerator.normalize(" ab-c123! ", maxLength = 6)
        assertEquals("ABC123", normalized)
        assertFalse(InviteCodeGenerator.isValid("AB12", expectedLength = 6))
    }
}
